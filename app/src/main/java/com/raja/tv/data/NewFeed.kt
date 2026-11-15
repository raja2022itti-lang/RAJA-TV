package com.raja.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * What «جديد الأفلام والمسلسلات» shows: the newest titles of the customer's own server, newest first by the
 * time the server added them. A film: its "added". A series: its newest episode by that episode's "added",
 * with the season and number the server gives. Nothing is guessed: a title with no date is left out, an
 * episode without its own number or date is shown as the series (with [Entry.season]/[Entry.episode] null).
 *
 * Xtream servers have no way to tell an app that something was added, so the lists are checked again every
 * [POLL_MS] while the channel is on screen (films and series only, not the channels), and the show is built
 * again when something changed, and in any case every [REBUILD_MS].
 */
object NewFeed {
    const val POLL_MS = 15 * 60_000L
    const val RETRY_MS = 60_000L
    const val REBUILD_MS = 12 * 3_600_000L
    /** One kept show per subscription (a customer with several servers never sees one in another's). */
    private fun fileOf(acc: String?) = "newfeed-" + (acc ?: "none") + ".json"

    data class Entry(
        val key: String,
        /** "movie", "episode" (a new episode of a series) or "show" (a series whose newest episode is not known). */
        val kind: String,
        val title: String,
        val poster: String?,
        /** The server's category it was put in; "" when the server does not say. */
        val category: String,
        val added: Long,
        val season: Int? = null,
        val episode: Int? = null,
        val movieId: String? = null,
        val showId: String? = null,
    )

    val entries = MutableStateFlow<List<Entry>>(emptyList())
    /** Whether the server gives dates at all (an M3U list does not). */
    val dated = MutableStateFlow(true)
    val builtAt = MutableStateFlow(0L)
    val checkedAt = MutableStateFlow(0L)
    val error = MutableStateFlow<String?>(null)
    /** Keys found by the last check (shown first, marked «وصل الآن»). */
    val arrived = MutableStateFlow<Set<String>>(emptySet())
    private val lock = Mutex()
    private var account: String? = null
    private val episodeCache = HashMap<String, Pair<Long, List<Episode>?>>()

    /** Which subscription a show belongs to: a digest, so no username or link is written down. */
    private fun accountKey(): String? = Repo.store.account?.let { a ->
        java.security.MessageDigest.getInstance("SHA-256").digest((a.server + "|" + a.user + "|" + a.m3uUrl).toByteArray())
            .take(12).joinToString("") { "%02x".format(it) }
    }

    /** What the server says about a title beyond the lists (its wide picture, story, genre, year): asked once, kept while the app runs. */
    private val details = java.util.concurrent.ConcurrentHashMap<String, MovieInfo>()
    private val detailsAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val NONE = MovieInfo(null, null, null, null, null, null, null, null, null)

    /** The details of [e], or null when the server gives none (an M3U list, or no answer). Nothing is made up. */
    private var detailsFor: String? = null

    suspend fun detailsOf(e: Entry): MovieInfo? {
        val acc = accountKey()
        if (acc != detailsFor) { details.clear(); detailsFor = acc }
        // Kept 30 minutes: a picture chosen in the panel meanwhile shows without restarting the app.
        if (System.currentTimeMillis() - (detailsAt[e.key] ?: 0L) < 30 * 60_000L) details[e.key]?.let { return it.takeIf { d -> d !== NONE } }
        val asked = withContext(Dispatchers.IO) {
            runCatching {
                val x = Repo.xtream() ?: return@runCatching null
                if (e.movieId != null) x.movieInfo(e.movieId) else e.showId?.let { x.showInfo(it) }
            }
        }
        var got = asked.getOrNull()
        // No country or no poster from the server: first what the server itself shows elsewhere. Its category
        // when it names a country («مسلسلات تركية»); for a dubbed or subtitled copy, the original's poster and
        // category (the same name without «مدبلج»).
        if (asked.isSuccess && (got?.country == null || got.poster == null)) {
            val sib = original(e)
            val c = com.raja.tv.ui.countryKnown(e.category) ?: sib?.second?.let { com.raja.tv.ui.countryKnown(it) }
            val p = sib?.first
            if (c != null || p != null) {
                val base = got ?: NONE
                got = base.copy(country = base.country ?: c, poster = base.poster ?: p)
            }
        }
        // The panel too (by the exact name; nothing guessed): the country when still missing, and a poster of
        // its own to try when the server's pictures do not load.
        if (asked.isSuccess) {
            Panel.work(e.title, got?.year, e.kind != "movie")?.let { w ->
                val base = got ?: NONE
                // Set by hand in the panel («غير معروف»): before anything else.
                got = base.copy(country = w.setCountry ?: base.country ?: w.country, year = w.setYear ?: base.year, alt = w.poster, chosen = w.chosen)
            }
        }
        // An answer (even an empty one) is kept; a failed request is asked again next time round.
        if (asked.isSuccess && accountKey() == acc) {
            if (details.size > 200) details.clear()
            details[e.key] = got ?: NONE
            detailsAt[e.key] = System.currentTimeMillis()
        }
        return got
    }

    private val COPY = Regex("\\s*[-–|(]?\\s*(مدبلج|مترجم|dubbed|subbed|arabic dub)\\s*\\)?", RegexOption.IGNORE_CASE)

    /** A name without its copy's mark: «احتمال حب! - مدبلج» → «احتمال حب!». */
    fun baseName(t: String) = t.replace(COPY, " ").replace(Regex("\\s+"), " ").trim().lowercase()

    /**
     * The original of a dubbed or subtitled copy on the same server (same name without the mark, same kind):
     * its poster and its category's name. Null when this is not a copy or there is no such original.
     */
    private fun original(e: Entry): Pair<String?, String>? {
        if (!COPY.containsMatchIn(e.title)) return null
        val b = baseName(e.title)
        val c = Repo.catalog.value
        return if (e.kind == "movie") {
            val cats = c.movieCats.associate { it.id to it.name }
            c.movies.filter { "m:${it.id}" != e.key && baseName(it.name) == b }
                .sortedByDescending { !it.poster.isNullOrBlank() }.firstOrNull()?.let { it.poster to cats[it.categoryId].orEmpty() }
        } else {
            val cats = c.showCats.associate { it.id to it.name }
            c.shows.filter { it.id != e.showId && baseName(it.name) == b }
                .sortedByDescending { !it.poster.isNullOrBlank() }.firstOrNull()?.let { it.poster to cats[it.categoryId].orEmpty() }
        }
    }

    /** Server dates are seconds (a few send milliseconds); before 2000 or in the future: not trusted. */
    fun millis(v: Long, now: Long): Long {
        val ms = if (v in 1..99_999_999_999L) v * 1000 else v
        return if (ms < 946_684_800_000L || ms > now + 86_400_000L) 0L else ms
    }

    /**
     * The show from the lists ([episodesOf] gives a series' episodes, null when they could not be had).
     * Kept apart from the network to be tested.
     */
    fun assemble(
        c: Catalog, hiddenMovieCats: Set<String>, hiddenShowCats: Set<String>, now: Long,
        episodesOf: (Show) -> List<Episode>?, movies: Int = 30, series: Int = 15, total: Int = 40,
    ): List<Entry> {
        val movieCat = c.movieCats.associate { it.id to it.name }
        val showCat = c.showCats.associate { it.id to it.name }
        val seen = HashSet<String>()
        val films = c.movies.asSequence()
            .filter { it.categoryId !in hiddenMovieCats }
            .map { it to millis(it.added, now) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .filter { seen.add("m:" + it.first.name.trim().lowercase()) }
            .take(movies)
            .map { (m, at) ->
                Entry("m:${m.id}", "movie", m.name, m.poster, movieCat[m.categoryId].orEmpty(), at, movieId = m.id)
            }.toList()
        val shows = c.shows.asSequence()
            .filter { it.categoryId !in hiddenShowCats }
            .map { it to millis(it.added, now) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .filter { seen.add("s:" + it.first.name.trim().lowercase()) }
            .take(series)
            .map { (s, changed) ->
                val cat = showCat[s.categoryId].orEmpty()
                val newest = episodesOf(s)
                    ?.map { it to millis(it.added, now) }
                    ?.filter { it.second > 0 && it.first.numbered }
                    ?.maxWithOrNull(compareBy({ it.second }, { it.first.season }, { it.first.number }))
                if (newest != null) {
                    val (e, at) = newest
                    Entry("e:${s.id}:${e.id}", "episode", s.name, s.poster, cat, at, e.season, e.number, showId = s.id)
                } else {
                    Entry("s:${s.id}", "show", s.name, s.poster, cat, changed, showId = s.id)
                }
            }.toList()
        return (films + shows).sortedByDescending { it.added }.take(total)
    }

    /** Builds the show for the current subscription (its episodes asked for the newest series only). */
    suspend fun build() = lock.withLock {
        withContext(Dispatchers.IO) {
            val id = accountKey()
            if (id != account) {
                // Another subscription: nothing of the one before is shown.
                account = id
                episodeCache.clear()
                entries.value = emptyList()
                arrived.value = emptySet()
            }
            val c = Repo.catalog.value
            // Lists not loaded yet (just after signing in or switching): nothing is built from them.
            if (c.movies.isEmpty() && c.shows.isEmpty()) return@withContext
            val now = System.currentTimeMillis()
            val x = Repo.xtream()
            val hiddenS = Repo.hiddenCategoryIds(c.showCats)
            // The newest series' episodes, a few at a time (each is one small request).
            val wanted = c.shows.filter { it.categoryId !in hiddenS && millis(it.added, now) > 0 }
                .sortedByDescending { it.added }.take(15)
            // Nothing to show yet (the first time): the films and series at once, each series as itself; its
            // newest episode is put in a moment later, once the episodes are in.
            val before = entries.value.map { it.key }.toSet()
            if (entries.value.isEmpty()) {
                val quick = assemble(c, Repo.hiddenCategoryIds(c.movieCats), hiddenS, now, { episodeCache[it.id]?.second })
                if (quick.isNotEmpty()) entries.value = quick
            }
            val fetched = HashMap<String, List<Episode>?>()
            coroutineScope {
                wanted.chunked(4).forEach { group ->
                    group.map { s ->
                        async {
                            val cached = episodeCache[s.id]
                            s.id to if (cached != null && cached.first == s.added && cached.second != null) cached.second
                            else if (x == null) c.m3uEpisodes[s.id]
                            else runCatching { x.episodes(s.id) }.getOrNull().also { episodeCache[s.id] = s.added to it }
                        }
                    }.awaitAll().forEach { (k, v) -> fetched[k] = v }
                }
            }
            val list = assemble(c, Repo.hiddenCategoryIds(c.movieCats), hiddenS, now, { fetched[it.id] })
            // The customer switched to another subscription meanwhile: this show is not theirs any more.
            if (accountKey() != id) return@withContext
            dated.value = c.movies.any { it.added > 0 } || c.shows.any { it.added > 0 } || (c.movies.isEmpty() && c.shows.isEmpty())
            if (before.isNotEmpty()) arrived.value = list.map { it.key }.filter { it !in before }.toSet()
            entries.value = list
            builtAt.value = now
            save(list, now)
        }
        report()
    }

    private var reportedAt = 0L

    /**
     * At start: once the lists are in, a little later, the show is built (or the one kept is used) so the panel
     * hears about the newest titles even when the customer never opens the channel.
     */
    fun startReporting() {
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                Repo.catalog.first { it.movies.isNotEmpty() || it.shows.isNotEmpty() }
                kotlinx.coroutines.delay(90_000)
                load()
                if (entries.value.isEmpty() || System.currentTimeMillis() - builtAt.value > REBUILD_MS / 2) build() else report()
            }
        }
    }

    /**
     * Every 6 hours at most: the newest titles go to the panel, which shows them in its «الجديد» tab for a
     * server it cannot reach itself. Their details (wide picture, genre, year) are those already asked for here.
     */
    private fun report() {
        val now = System.currentTimeMillis()
        val list = entries.value
        if (list.isEmpty() || now - reportedAt < 6 * 3_600_000L) return
        reportedAt = now
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            val details = list.take(5).associate { it.key to runCatching { detailsOf(it) }.getOrNull() }
            Panel.reportFresh(list, details)
        }
    }

    /**
     * The light check: the films and series lists again; when something was added the show is built again
     * at once (the screen changes without stopping). Returns how many new entries came.
     */
    suspend fun check(): Int {
        val changed = Repo.refreshVod()
        checkedAt.value = System.currentTimeMillis()
        error.value = null
        if (!changed && entries.value.isNotEmpty() && System.currentTimeMillis() - builtAt.value < REBUILD_MS) return 0
        build()
        return arrived.value.size
    }

    /** The last show built, kept for when the server cannot be reached (and the app was closed). */
    fun load() {
        // Another subscription than the show in memory: that show goes, this one's kept show comes.
        if (account != null && account != accountKey()) { entries.value = emptyList(); arrived.value = emptySet(); builtAt.value = 0L; episodeCache.clear() }
        if (entries.value.isNotEmpty()) return
        val acc = accountKey()
        val o = runCatching { JSONObject(Repo.readPrivate(fileOf(acc)) ?: return) }.getOrNull() ?: return
        if (o.optString("account") != acc) return
        val a = o.optJSONArray("e") ?: return
        entries.value = (0 until a.length()).mapNotNull { i ->
            val e = a.optJSONObject(i) ?: return@mapNotNull null
            Entry(
                e.optString("k"), e.optString("t"), e.optString("n"), e.optString("p").ifBlank { null }, e.optString("c"),
                e.optLong("a"), e.optInt("s", -1).takeIf { it >= 0 }, e.optInt("x", -1).takeIf { it >= 0 },
                e.optString("m").ifBlank { null }, e.optString("h").ifBlank { null }
            )
        }
        builtAt.value = o.optLong("at")
        account = acc
    }

    private fun save(list: List<Entry>, at: Long) {
        val a = JSONArray()
        list.forEach { e ->
            a.put(JSONObject().put("k", e.key).put("t", e.kind).put("n", e.title).put("p", e.poster.orEmpty())
                .put("c", e.category).put("a", e.added).put("s", e.season ?: -1).put("x", e.episode ?: -1)
                .put("m", e.movieId.orEmpty()).put("h", e.showId.orEmpty()))
        }
        val acc = accountKey()
        Repo.writePrivate(fileOf(acc), JSONObject().put("account", acc).put("at", at).put("e", a).toString())
    }
}
