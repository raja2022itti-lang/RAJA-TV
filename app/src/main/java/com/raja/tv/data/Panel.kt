package com.raja.tv.data

import com.raja.tv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** The panel refused the customer (wrong details, stopped, expired): the message is for the viewer. */
class PanelDenied(message: String, val code: String) : IOException(message)

/** The panel asked to wait (too many tries): not a refusal, the customer stays signed in. */
class PanelTemporary(message: String, val code: String) : IOException(message)

/**
 * RAJA Panel: the customer signs in with only a username and password, and the panel answers with
 * the server their line is on. Asked again on every start, so a customer moved to another server
 * (or stopped) follows the panel.
 */
object Panel {
    val url: String get() = BuildConfig.PANEL_URL.trimEnd('/')

    /** For trying a new customer's details on each server: a quicker answer than the content loads. */
    private val quick by lazy {
        Repo.http.newBuilder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(12, TimeUnit.SECONDS).build()
    }

    /**
     * [again]: asked a second time when there is no answer (a sign-in; a start opens with what the TV has).
     * The customer's Xtream account from the panel; throws [PanelDenied] or a network error.
     * A customer the panel does not know yet: their details are tried on the panel's servers, and the
     * server that takes them is reported, so the panel adds the customer by itself.
     */
    suspend fun login(user: String, pass: String, again: Boolean = true): Account = withContext(Dispatchers.IO) {
        val u = user.trim()
        val p = pass.trim()
        val (code, o) = if (again) Names.twice(Repo.secureHttp, url, isPanel = true) {
            post("/api/login", JSONObject().put("username", u).put("password", p)).also { if (it.first >= 500) throw IOException("HTTP ${it.first}") }
        } else post("/api/login", JSONObject().put("username", u).put("password", p))
        if (code == 404 && o.optString("error") == "unknown") {
            val list = o.optJSONArray("servers")
            val servers = (0 until (list?.length() ?: 0)).map { list!!.getString(it) }
            val found = findServer(servers, u, p) ?: throw PanelDenied("اسم المستخدم أو كلمة المرور غير صحيحة.", "wrong")
            val (code2, o2) = post("/api/found", JSONObject().put("username", u).put("password", p).put("server", found))
            return@withContext account(code2, o2)
        }
        account(code, o)
    }

    /** The first server (in the panel's order) that takes these details, or null. */
    private suspend fun findServer(servers: List<String>, user: String, pass: String): String? = coroutineScope {
        servers.map { s ->
            async {
                try {
                    Xtream(quick, Account(Account.XTREAM, s.trimEnd('/'), user, pass)).info()
                    s
                } catch (e: Exception) {
                    null
                }
            }
        }.awaitAll().firstOrNull { it != null }
    }

    /** A film or series the customer asked for, and where it stands (new, sent, available, rejected). */
    class Ask(
        val id: Int, val title: String, val kind: String, val status: String, val found: String, val seen: Boolean,
        val poster: String = "",
        /** Why it was turned down (for "rejected"). */
        val reason: String = "",
    )

    /** How playback went on this device (see PlayStats), for the connection quality in the panel. */
    suspend fun heartbeat(device: String, model: String, app: String, stats: JSONObject) = withContext(Dispatchers.IO) {
        if (Repo.store.account?.panel != true) return@withContext
        val body = creds().put("device", device).put("model", model).put("app", app).put("kind", Updater.kind())
        stats.keys().forEach { k -> body.put(k, stats.get(k)) }
        post("/api/heartbeat", body)
    }

    /** One match of the day for the «جدول المباريات» channel. Empty texts: not known (shown as «غير متوفر»). */
    data class Fixture(
        val id: String, val competition: String, val time: Long,
        val home: Side, val away: Side,
        /** "pre", "in" or "post". */
        val state: String, val detail: String, val venue: String, val channels: List<String>,
        /** The stadium in Arabic when the panel has learnt it ("" otherwise: [venue] is shown as the source spells it). */
        val venueAr: String = "",
        /** The stadium's city (Arabic when learnt, else as the source spells it; "" when the source gives none). */
        val city: String = "",
        /** The competition's code ("ksa.1", "uefa.champions"): the score clock's colours. */
        val code: String = "",
        /** The goals so far, as the source lists them (for the score clock). */
        val goals: List<Goal> = emptyList(),
        /** The match's commentator on the Arabic channel, from the panel (the TV guide or typed in); "" when unknown. */
        val commentator: String = "",
    )

    /**
     * One goal: [key] stays the same for the same goal; [home]: the home side scored; [shown]: the minute as the
     * source writes it ("67'", "45'+2'"); [sec]: the match time in seconds (0 when not given).
     */
    data class Goal(val key: String, val home: Boolean, val shown: String, val sec: Int)

    /** The stadium as shown: Arabic when known, with its city. "" when the source gives no stadium. */
    fun venueLine(f: Fixture): String {
        val v = f.venueAr.ifBlank { f.venue }
        return if (v.isBlank()) "" else if (f.city.isBlank() || v.contains(f.city)) v else "$v · ${f.city}"
    }

    /**
     * A sports channel's name in Arabic for the well-known families ("AR| beIN SPORTS 1 HD" → "بي إن سبورتس 1");
     * any other name is left exactly as it is (nothing invented).
     */
    fun channelArabic(name: String): String {
        val n = name.lowercase()
        val num = Regex("(?:sports?|ssc|thmanyah|kass|max|xtra|premium)\\s*(\\d{1,2})\\b").find(n)?.groupValues?.get(1)
            ?: Regex("\\b(\\d{1,2})\\b(?!\\s*k)").findAll(n).lastOrNull()?.groupValues?.get(1)
        val tail = if (num != null) " $num" else ""
        val base = when {
            Regex("\\bbe\\s*in").containsMatchIn(n) -> "بي إن سبورتس" + when {
                "max" in n -> " ماكس"
                "xtra" in n || "extra" in n -> " إكسترا"
                "premium" in n -> " بريميوم"
                "english" in n || Regex("\\ben\\b").containsMatchIn(n) -> " الإنجليزية"
                "french" in n || Regex("\\bfr\\b").containsMatchIn(n) -> " الفرنسية"
                else -> ""
            }
            Regex("\\bssc\\b").containsMatchIn(n) -> "إس إس سي"
            "ksa sport" in n || "saudi sport" in n -> "السعودية الرياضية"
            "thmanyah" in n -> "ثمانية"
            Regex("\\bad\\s*sport|abu\\s*dhabi\\s*sport").containsMatchIn(n) -> "أبوظبي الرياضية"
            "dubai sport" in n -> "دبي الرياضية"
            Regex("al\\s*kass|alkass").containsMatchIn(n) -> "الكأس"
            Regex("\\bon\\s*sport").containsMatchIn(n) -> "أون سبورت"
            "mbc action" in n -> return "إم بي سي أكشن"
            else -> return name
        }
        return base + tail
    }

    /** A team: Arabic name (or as the source gives it), short code and colour for its badge, score once played. */
    class Side(val name: String, val code: String, val color: String, val score: String, val en: String = "", val logo: String = "")

    private val SKIP = setOf("club", "united", "city", "real", "sporting", "athletic", "atletico", "fc", "cf", "ac", "as", "sc",
        "afc", "saudi", "the", "and", "de", "al", "ال", "نادي", "يونايتد", "سيتي", "ريال")

    /** Lowercase, no accents, one spelling of the Arabic letters (as plain() in the panel). */
    private fun plain(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFKD)
        .replace(Regex("[\\u0300-\\u036f]"), "").lowercase()
        .replace(Regex("[\\u064B-\\u0670\\u065F\\u0640]"), "")
        .replace(Regex("[أإآٱ]"), "ا").replace('ى', 'ي').replace('ة', 'ه')

    /** Other names the TV guides use for teams the schedule names in English (as ALIASES in the panel). */
    private val ALIASES = mapOf(
        "ivory coast" to "cote d'ivoire", "congo dr" to "rd congo", "dr congo" to "rd congo", "turkiye" to "turkey",
        "south korea" to "korea republic", "usa" to "united states", "czechia" to "czech republic",
    )

    private fun words(t: Side) = listOf(t.name, t.en, t.code, ALIASES[plain(t.en)].orEmpty()).flatMap { plain(it).split(Regex("[^\\p{L}\\p{N}]+")) }
        .filter { it.length >= 3 && it !in SKIP }.toSet()

    /**
     * The customer's own channels showing [f], from the TV guide the app already has: a programme starting
     * near kick-off whose title names both teams. [nameOf] gives the customer's channel for a guide key
     * (null: not in the subscription, left out). Replays hours later do not count.
     */
    fun channelsFromGuide(f: Fixture, guide: Map<String, List<Programme>>, nameOf: (String) -> String?, max: Int = 3): List<String> {
        val hw = words(f.home)
        val aw = words(f.away)
        if (hw.isEmpty() || aw.isEmpty()) return emptyList()
        val out = LinkedHashSet<String>()
        for ((key, list) in guide) {
            val hit = list.any { p ->
                p.start >= f.time - 75 * 60_000L && p.start <= f.time + 150 * 60_000L && plain(p.title).let { t ->
                    hw.any { t.contains(it) } && aw.any { t.contains(it) }
                }
            }
            if (hit) nameOf(key)?.let { out += it }
        }
        return out.sortedBy { if (it.contains("bein", true)) 0 else if (Regex("ssc|ksa|saudi|thmanyah|ثمانية", RegexOption.IGNORE_CASE).containsMatchIn(it)) 1 else 2 }.take(max)
    }

    /**
     * The day's matches (Riyadh time) from RAJA Panel's schedule: every competition the source covers,
     * Arabic names, venues, and the channels found in the TV guide. Public data: no login sent.
     */
    /** [recent]: also matches that kicked off in the last 4 hours on the day before (the score clock after midnight). */
    suspend fun fixtures(now: Long = System.currentTimeMillis(), recent: Boolean = false): List<Fixture> = withContext(Dispatchers.IO) {
        // Only the days around today (a small answer), and no longer than 20 seconds.
        val quick = Repo.secureHttp.newBuilder().callTimeout(20, TimeUnit.SECONDS).build()
        val list = quick.newCall(Request.Builder().url("$url/api/schedule?days=2").build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val text = r.body?.string().orEmpty()
            if (recent) return@use parseFixtures(JSONObject(text), now, 4 * 3600_000L)
            parseFixtures(JSONObject(text), now).also { if (it.isNotEmpty()) Repo.writePrivate(FIXTURES_FILE, text) }
        }
        if (!recent) {
            lastFixtures = list
            lastFixturesAt = now
        }
        list
    }

    private const val FIXTURES_FILE = "fixtures.json"

    /**
     * The match as ESPN has it this minute, asked from the device itself (the panel's own reading can lag or
     * fail): its state, minute, score and goals. Null when ESPN does not answer; never throws.
     */
    suspend fun espnLive(f: Fixture): Fixture? = withContext(Dispatchers.IO) {
        if (f.code.isBlank() || f.id.isBlank()) return@withContext null
        runCatching {
            val day = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(f.time))
            val quick = Repo.secureHttp.newBuilder().callTimeout(15, TimeUnit.SECONDS).build()
            val req = Request.Builder().url("https://site.api.espn.com/apis/site/v2/sports/soccer/${f.code}/scoreboard?dates=$day").build()
            quick.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return@use null
                val events = JSONObject(r.body?.string().orEmpty()).optJSONArray("events") ?: return@use null
                val ev = (0 until events.length()).map { events.getJSONObject(it) }.firstOrNull { it.optString("id") == f.id } ?: return@use null
                val comp = ev.optJSONArray("competitions")?.optJSONObject(0) ?: return@use null
                val st = (comp.optJSONObject("status") ?: ev.optJSONObject("status"))?.optJSONObject("type")
                val teams = comp.optJSONArray("competitors") ?: return@use null
                val list = (0 until teams.length()).map { teams.getJSONObject(it) }
                val h = list.firstOrNull { it.optString("homeAway") == "home" } ?: return@use null
                val a = list.firstOrNull { it.optString("homeAway") == "away" } ?: return@use null
                val det = comp.optJSONArray("details")
                val goals = (0 until (det?.length() ?: 0)).mapNotNull { det!!.optJSONObject(it) }.filter { it.optBoolean("scoringPlay") }.mapNotNull { g ->
                    val team = g.optJSONObject("team")?.optString("id").orEmpty()
                    val home = when (team) { h.optString("id") -> true; a.optString("id") -> false; else -> return@mapNotNull null }
                    val clock = g.optJSONObject("clock")
                    Goal(g.optString("id").ifBlank { team + ":" + clock?.optDouble("value") }, home, clock?.optString("displayValue").orEmpty(), (clock?.optDouble("value") ?: 0.0).toInt())
                }
                fun side(s: Side, o: JSONObject) = Side(s.name, s.code, s.color, o.optString("score"), s.en, s.logo)
                f.copy(state = st?.optString("state")?.ifBlank { null } ?: f.state, detail = st?.optString("shortDetail").orEmpty(),
                    home = side(f.home, h), away = side(f.away, a), goals = goals)
            }
        }.getOrNull()
    }

    /** The day's matches as last loaded: shown at once while they are loaded again. */
    @Volatile var lastFixtures: List<Fixture>? = null
        private set
    @Volatile var lastFixturesAt = 0L
        private set

    /** The matches kept from the last time (for when the panel does not answer), for the day of [now] only. */
    fun keptFixtures(now: Long = System.currentTimeMillis()): List<Fixture>? = lastFixtures?.takeIf { sameRiyadhDay(lastFixturesAt, now) }
        ?: runCatching { parseFixtures(JSONObject(Repo.readPrivate(FIXTURES_FILE) ?: return null), now) }.getOrNull()?.takeIf { it.isNotEmpty() }

    private fun sameRiyadhDay(a: Long, b: Long) = (a + 3 * 3600_000L) / 86_400_000L == (b + 3 * 3600_000L) / 86_400_000L

    private val BLOCKED = Regex("isra[eë]l|maccabi|hapoel|beitar|bnei[ -]?(yehuda|sakhnin|reineh)|ironi|ashdod|netanya|sakhnin|kiryat|tel[- ]?aviv|haifa|be'?er[- ]?sheva|petah[- ]?tikva|إسرائيل|اسرائيل|مكابي|هبوعيل|بيتار|تل أبيب|حيفا", RegexOption.IGNORE_CASE)

    /** A match left out everywhere (the same rule as the panel's). */
    fun blocked(m: JSONObject): Boolean {
        if (m.optString("c").startsWith("isr.", true) || m.optString("l").startsWith("isr.", true)) return true
        fun side(s: JSONObject?) = if (s == null) "" else listOf("n", "en", "a").joinToString(" ") { s.optString(it) }
        return BLOCKED.containsMatchIn(side(m.optJSONObject("h")) + " " + side(m.optJSONObject("a")) + " " + m.optString("v") + " " + m.optString("vc"))
    }

    /** The day of [now] in Riyadh, from the schedule's JSON (kept apart to be tested). */
    fun parseFixtures(o: JSONObject, now: Long, recentMs: Long = 0L): List<Fixture> {
        val riyadh = 3 * 3600_000L
        val day = (now + riyadh) / 86_400_000L
        val comps = HashMap<String, String>()
        o.optJSONArray("comps")?.let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.let { comps[it.optString("id")] = it.optString("name") } }
        val out = ArrayList<Fixture>()
        val list = o.optJSONArray("m") ?: return out
        for (i in 0 until list.length()) {
            val m = list.optJSONObject(i) ?: continue
            val ko = m.optLong("ko")
            if ((ko + riyadh) / 86_400_000L != day && !(recentMs > 0 && now - ko in 0..recentMs)) continue
            // Small clubs' friendlies fill the list without anyone watching them.
            if (m.optString("c") == "club.friendly") continue
            // Never shown: matches with Israeli teams, Israeli competitions, or played in Israel.
            if (blocked(m)) continue
            fun side(s: JSONObject?, score: String) = Side(
                s?.optString("n").orEmpty(), s?.optString("a").orEmpty(), s?.optString("c").orEmpty(), score, s?.optString("en").orEmpty(),
                // The team's logo as ESPN serves it (https, ESPN's image host only).
                s?.optString("lg").orEmpty().takeIf { it.startsWith("https://a.espncdn.com/") }.orEmpty()
            )
            val ch = m.optJSONArray("ch")
            out += Fixture(
                m.optString("id"), comps[m.optString("c")] ?: "", ko,
                side(m.optJSONObject("h"), m.optString("hs")), side(m.optJSONObject("a"), m.optString("as")),
                m.optString("st"), m.optString("d"), m.optString("v"),
                (0 until (ch?.length() ?: 0)).map { ch!!.optString(it) }.filter { it.isNotBlank() },
                m.optString("va"), m.optString("ca").ifBlank { m.optString("vc") },
                m.optString("c"),
                m.optJSONArray("g")?.let { g ->
                    (0 until g.length()).mapNotNull { k -> g.optJSONObject(k) }.filter { it.optString("t") == "h" || it.optString("t") == "a" }
                        .map { Goal(it.optString("k"), it.optString("t") == "h", it.optString("m"), it.optInt("s")) }
                }.orEmpty(),
                m.optString("cm").trim().take(60)
            )
        }
        return out.sortedBy { it.time }
    }

    /** A title from IMDb, suggested while the customer types. */
    class Found(val id: String, val title: String, val year: String, val kind: String, val poster: String)

    /** IMDb suggestions for [q] (through RAJA Panel). */
    suspend fun lookup(q: String): List<Found> = withContext(Dispatchers.IO) {
        val u = "$url/api/lookup?q=" + java.net.URLEncoder.encode(q.trim(), "UTF-8")
        Repo.secureHttp.newCall(Request.Builder().url(u).build()).execute().use { r ->
            if (!r.isSuccessful) return@withContext emptyList()
            val list = JSONObject(r.body?.string().orEmpty()).optJSONArray("results") ?: return@withContext emptyList()
            (0 until list.length()).map { i ->
                val o = list.getJSONObject(i)
                Found(o.optString("id"), o.optString("title"), o.optString("year"), o.optString("kind"), o.optString("poster"))
            }
        }
    }

    suspend fun fourMatches(): JSONObject = withContext(Dispatchers.IO) {
        val (code, result) = post("/api/four", creds())
        answer(code, result)
    }

    /** The panel gives only manually approved timestamps scoped to this customer's server.
     *  Missing, offline, alternate versions and any malformed maps are deliberately unsupported. */
    suspend fun safeTimeline(key: String, videoUrl: String): com.raja.tv.player.SafeTimeline? = withContext(Dispatchers.IO) {
        val account = Repo.store.account ?: return@withContext null
        if (!account.panel || !account.isXtream) return@withContext null
        val server = runCatching { java.net.URI(account.server) }.getOrNull() ?: return@withContext null
        val media = runCatching { java.net.URI(videoUrl) }.getOrNull() ?: return@withContext null
        fun port(uri: java.net.URI) = if (uri.port != -1) uri.port else if (uri.scheme == "https") 443 else 80
        if (media.scheme !in listOf("http", "https") || !media.host.equals(server.host, true) || port(media) != port(server)) return@withContext null
        // Do not apply movie/episode maps to another stream, local file or edited download.
        val prefix = if (key.startsWith("ep:")) "series" else if (key.startsWith("movie:")) "movie" else return@withContext null
        val parts = media.path.orEmpty().trim('/').split('/')
        if (parts.size < 4 || parts[parts.size - 4] != prefix || parts.last().substringBeforeLast('.') != key.substringAfter(':')) return@withContext null
        val (code, o) = post("/api/safe", creds().put("key", key))
        if (code !in 200..299 || !o.optBoolean("ok") || !o.optBoolean("supported")) return@withContext null
        val ranges = o.getJSONArray("ranges")
        if (ranges.length() > 500) return@withContext null
        com.raja.tv.player.SafeTimeline(o.getLong("duration_ms"), o.getString("version"), (0 until ranges.length()).map { i ->
            val r = ranges.getJSONObject(i)
            com.raja.tv.player.SafeRange(r.getLong("start_ms"), r.getLong("end_ms"))
        })
    }

    private fun creds(): JSONObject {
        val a = Repo.store.account ?: throw PanelDenied("سجّل الدخول.", "auth")
        return JSONObject().put("username", a.user).put("password", a.pass)
    }

    private fun requestOf(o: JSONObject) = Ask(
        o.optInt("id"), o.optString("title"), o.optString("kind"), o.optString("status"), o.optString("found"), o.optBoolean("seen"),
        o.optString("poster"), o.optString("reason")
    )

    private fun answer(code: Int, o: JSONObject): JSONObject {
        if (code in 200..299 && o.optBoolean("ok")) return o
        throw PanelDenied(o.optString("message").ifBlank { "HTTP $code" }, o.optString("error"))
    }

    /** Sends a request; the second value is true when the customer had already asked for it. */
    suspend fun request(
        title: String, kind: String, year: String = "", seasons: String = "", lang: String = "", poster: String = "",
    ): Pair<Ask, Boolean> = withContext(Dispatchers.IO) {
        val body = creds().put("title", title.trim()).put("kind", kind).put("year", year.trim()).put("seasons", seasons.trim())
            .put("lang", lang).put("poster", poster)
        val (code, o) = post("/api/request", body)
        val ok = answer(code, o)
        requestOf(ok.getJSONObject("request")) to ok.optBoolean("again")
    }

    /**
     * Tells the panel the newest titles of the customer's server, as the server gave them here. The panel uses
     * them only for a server it cannot reach itself (one that refuses Cloudflare). Never throws.
     */
    suspend fun reportFresh(entries: List<NewFeed.Entry>, details: Map<String, MovieInfo?>) = withContext(Dispatchers.IO) {
        runCatching {
            val items = org.json.JSONArray()
            entries.take(12).forEach { e ->
                val d = details[e.key]
                val o = JSONObject().put("k", if (e.kind == "movie") "movie" else "series").put("id", e.movieId ?: e.showId ?: "")
                    .put("n", e.title).put("p", e.poster.orEmpty()).put("c", e.category).put("at", e.added)
                if (e.season != null && e.episode != null) o.put("se", e.season).put("ep", e.episode)
                d?.backdrop?.let { o.put("b", it) }
                d?.genre?.let { o.put("g", it) }
                d?.year?.let { o.put("y", it.take(4)) }
                d?.rating?.let { o.put("r", it) }
                items.put(o)
            }
            post("/api/fresh-report", creds().put("items", items))
        }
    }

    /**
     * The country of a work (and a poster for it) when the server does not give them: the panel looks them up
     * (Wikidata, IMDb), only for the one work of exactly this name. Null when not known. Never throws.
     */
    /** What the panel knows of a work: found country and poster, the picture chosen, the country and year set by hand. */
    data class Work(val country: String?, val poster: String?, val chosen: String?, val setCountry: String?, val setYear: String?)

    suspend fun work(title: String, year: String?, series: Boolean): Work? = withContext(Dispatchers.IO) {
        runCatching {
            val q = "t=" + java.net.URLEncoder.encode(title, "UTF-8") + "&y=" + (year ?: "").take(4) + "&k=" + (if (series) "series" else "movie")
            Repo.secureHttp.newCall(Request.Builder().url("$url/api/country?$q").build()).execute().use { r ->
                if (!r.isSuccessful) return@use null
                val o = JSONObject(r.body?.string().orEmpty())
                fun get(k: String) = if (o.isNull(k)) null else o.optString(k).ifBlank { null }
                val set = o.optJSONObject("set")
                fun setOf(k: String) = set?.takeIf { !it.isNull(k) }?.optString(k)?.ifBlank { null }
                Work(get("country"), get("poster")?.takeIf { it.startsWith("https://") }, get("chosen")?.takeIf { it.startsWith("https://") },
                    setOf("country"), setOf("year"))
            }
        }.getOrNull()
    }

    /** Why the app stopped last time, told to the panel once (then forgotten). Never throws. */
    suspend fun reportCrash(context: android.content.Context) = withContext(Dispatchers.IO) {
        val f = java.io.File(context.filesDir, "last_crash.txt")
        if (!f.exists()) return@withContext
        runCatching {
            val device = android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + " · Android " + android.os.Build.VERSION.RELEASE + " · " + android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
            val (code, _) = post("/api/crash", JSONObject().put("text", f.readText().take(4000)).put("device", device))
            if (code in 200..299) f.delete()
        }
    }

    /** The customer's requests, newest first; [seen]: the ones just shown as available. */
    suspend fun requests(seen: List<Int> = emptyList()): List<Ask> = withContext(Dispatchers.IO) {
        val body = creds().put("seen", org.json.JSONArray(seen))
        val (code, o) = post("/api/requests", body)
        val list = answer(code, o).optJSONArray("requests") ?: return@withContext emptyList()
        (0 until list.length()).map { requestOf(list.getJSONObject(it)) }
    }

    private fun post(path: String, json: JSONObject): Pair<Int, JSONObject> {
        val body = json.put("app", "RAJA TV ${BuildConfig.VERSION_NAME}").toString().toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url("$url$path").post(body).build()
        // Logins go to the panel over HTTPS only (see Repo.secureHttp).
        Repo.secureHttp.newCall(req).execute().use { r ->
            val text = r.body?.string().orEmpty()
            val o = try {
                JSONObject(text)
            } catch (e: Exception) {
                throw IOException("RAJA panel: HTTP ${r.code}")
            }
            return r.code to o
        }
    }

    private fun account(code: Int, o: JSONObject): Account {
        if (code !in 200..299 || !o.optBoolean("ok")) {
            val msg = o.optString("message").ifBlank { "RAJA panel: HTTP $code" }
            // 429 and server errors are temporary: only a clear refusal signs the customer out.
            if (code == 401 || code == 403) throw PanelDenied(msg, o.optString("error"))
            if (code == 429) throw PanelTemporary(msg, o.optString("error"))
            throw IOException(msg)
        }
        // The customer's second line (commentary from another channel), and whether two streams at once are fine.
        val l = o.optJSONObject("link")
        Repo.store.mixLink = l?.let {
            Account(Account.XTREAM, it.optString("server").trimEnd('/'), it.optString("username"), it.optString("password"), panel = true)
        }
        Repo.store.mixAllowed = o.optBoolean("mix")
        return Account(
            kind = Account.XTREAM,
            server = o.getString("server").trimEnd('/'),
            user = o.getString("username"),
            pass = o.getString("password"),
            panel = true
        )
    }
}
