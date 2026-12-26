package com.raja.tv.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** The subscription's content for the screens: loaded from the server, kept on the TV between runs. */
object Repo {
    lateinit var store: Store
        private set
    private lateinit var dir: File

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .dns(Names)
        .addInterceptor { chain ->
            // Some IPTV servers refuse requests that do not look like a player's.
            chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
        }
        .build()

    const val USER_AGENT = "RAJA TV/1.0 (Linux; Android)"

    /**
     * For RAJA Panel and app updates (logins, the APK): HTTPS only, certificates checked by the system,
     * and never sent on over plain HTTP by a redirect. The IPTV servers keep [http]: most only speak HTTP.
     */
    val secureHttp: OkHttpClient by lazy {
        http.newBuilder()
            .followSslRedirects(false)
            // Every hop, redirects included, must be HTTPS.
            .addNetworkInterceptor { chain ->
                if (!chain.request().isHttps && !com.raja.tv.BuildConfig.UITEST) throw IOException("Refused: not HTTPS")
                chain.proceed(chain.request())
            }
            .build()
    }

    /** Work that outlives a screen (refreshing in the background). */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val catalog = MutableStateFlow(Catalog.EMPTY)
    val guide = MutableStateFlow<Map<String, List<Programme>>>(emptyMap())
    val favorites = MutableStateFlow<Set<String>>(emptySet())
    val resumes = MutableStateFlow<List<Resume>>(emptyList())
    val refreshing = MutableStateFlow(false)

    @Volatile
    private var started = false

    fun init(context: Context) {
        if (started) return
        started = true
        store = Store(context)
        Names.init(store.sp)
        // A TV signed in before saved users existed: keep its user in the list.
        store.account?.let { if (store.accounts.isEmpty()) store.rememberAccount(it) }
        dir = context.filesDir
        favorites.value = store.favorites
        resumes.value = store.resumes
    }

    private val catalogFile get() = File(dir, "catalog.tsv")

    /**
     * The kept catalogue, sealed (every channel and film link carries the customer's login). A file written
     * in clear by an earlier version is read, then written again sealed (checked before the clear one goes).
     */
    private fun readCatalogFile(): Catalog? {
        val f = catalogFile.takeIf { it.exists() } ?: return null
        val sealed = f.inputStream().use { i -> ByteArray(SecureBox.MAGIC.size).also { i.read(it) } }.contentEquals(SecureBox.MAGIC)
        if (sealed) {
            return store.box.openStream(f.inputStream().buffered(), "catalog").bufferedReader().use { Cache.readCatalog(it) }
        }
        val c = f.bufferedReader().use { Cache.readCatalog(it) } ?: return null
        if (store.box.ready) runCatching { writeCatalogFile(c) }
        return c
    }

    /** Written to a side file, read back whole, and only then put in place of the old one. */
    private fun writeCatalogFile(c: Catalog) {
        val tmp = File(dir, "catalog.tmp")
        if (store.box.ready) {
            store.box.sealStream(tmp.outputStream().buffered(), "catalog").bufferedWriter().use { Cache.writeCatalog(c, it) }
            val back = store.box.openStream(tmp.inputStream().buffered(), "catalog").bufferedReader().use { Cache.readCatalog(it) }
            if (back == null || back.channels.size != c.channels.size || back.movies.size != c.movies.size) {
                tmp.delete()
                throw IOException("Catalogue not kept")
            }
        } else {
            // No working Keystore on this TV: kept as before rather than not at all.
            tmp.bufferedWriter().use { Cache.writeCatalog(c, it) }
        }
        if (!tmp.renameTo(catalogFile)) {
            catalogFile.delete()
            tmp.renameTo(catalogFile)
        }
    }
    private val guideFile get() = File(dir, "guide.tsv")

    fun xtream(): Xtream? = store.account?.takeIf { it.isXtream }?.let { Xtream(http, it) }

    /** Checks an account before it is kept (wrong user, wrong link…); throws with the reason. */
    suspend fun verify(account: Account) = withContext(Dispatchers.IO) {
        if (account.isXtream) {
            Names.twice(http, account.server, isPanel = false) {
                try {
                    Xtream(http, account).info()
                } catch (e: WrongDetails) {
                    throw PanelDenied(e.message.orEmpty(), "wrong")
                }
            }
        } else {
            http.newCall(Request.Builder().url(account.m3uUrl).head().build()).execute().use { r ->
                // Some servers do not answer HEAD: only a clear "not found / refused" stops here.
                if (r.code == 404 || r.code == 401 || r.code == 403) throw IOException("HTTP ${r.code}")
            }
        }
    }

    /** What was kept from the last run (instant). */
    suspend fun loadCached(): Boolean = withContext(Dispatchers.IO) {
        val c = try {
            readCatalogFile()
        } catch (e: Exception) {
            // Damaged, cut, or sealed with a lost key: loaded again from the server.
            null
        }
        if (c != null) catalog.value = c
        val g = try {
            guideFile.takeIf { it.exists() }?.bufferedReader()?.use { Cache.readGuide(it) }
        } catch (e: Exception) {
            null
        }
        if (g != null) guide.value = g
        c != null
    }

    /** Everything again from the server. */
    suspend fun refresh() = withContext(Dispatchers.IO) {
        val account = store.account ?: return@withContext
        refreshing.value = true
        try {
            val c = if (account.isXtream) {
                val x = Xtream(http, account)
                Catalog(
                    x.liveCategories(), x.channels(),
                    x.movieCategories(), x.movies(),
                    x.showCategories(), x.shows(),
                    guideUrl = x.guideUrl
                )
            } else {
                http.newCall(Request.Builder().url(account.m3uUrl).build()).execute().use { r ->
                    if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                    val body = r.body ?: throw IOException("Empty playlist")
                    M3u.parse(Guide.unzipIfNeeded(body.byteStream()).bufferedReader())
                }
            }
            catalog.value = c
            try {
                writeCatalogFile(c)
            } catch (e: Exception) {
                // Not kept: loaded again next time.
            }
        } finally {
            refreshing.value = false
        }
    }

    /**
     * Only the films and series again (the light check of «جديد الأفلام والمسلسلات»): true when something
     * was added or changed. The channels are left as they are.
     */
    suspend fun refreshVod(): Boolean = withContext(Dispatchers.IO) {
        val account = store.account ?: return@withContext false
        val x = xtream() ?: return@withContext false
        val mc = x.movieCategories()
        val mv = x.movies()
        val sc = x.showCategories()
        val sh = x.shows()
        // Another subscription chosen meanwhile: this answer is not for it.
        if (store.account != account) return@withContext false
        val old = catalog.value
        fun sig(m: List<Movie>, s: List<Show>) = m.sumOf { it.added } + m.size * 7L + s.sumOf { it.added } + s.size * 13L
        if (sig(mv, sh) == sig(old.movies, old.shows) && mv.size == old.movies.size && sh.size == old.shows.size) return@withContext false
        val c = old.copy(movieCats = mc, movies = mv, showCats = sc, shows = sh)
        catalog.value = c
        runCatching { writeCatalogFile(c) }
        true
    }

    /** A small file of the app's own, sealed like the catalogue (null: none or not readable). */
    fun readPrivate(name: String): String? = runCatching {
        val f = File(dir, name).takeIf { it.exists() } ?: return null
        val t = f.readText()
        if (t.startsWith("g1:")) store.box.open(t, name) else t
    }.getOrNull()

    fun writePrivate(name: String, text: String) {
        runCatching {
            val out = if (store.box.ready) store.box.seal(text, name) else text
            val tmp = File(dir, "$name.tmp")
            tmp.writeText(out)
            if (!tmp.renameTo(File(dir, name))) {
                File(dir, name).delete()
                tmp.renameTo(File(dir, name))
            }
        }
    }

    /** The guide again, when it is older than [maxAgeMs] (or always with 0). */
    suspend fun refreshGuide(maxAgeMs: Long = GUIDE_MAX_AGE) = withContext(Dispatchers.IO) {
        if (maxAgeMs > 0 && System.currentTimeMillis() - store.guideLoadedAt < maxAgeMs && guide.value.isNotEmpty()) return@withContext
        val channels = catalog.value.channels
        if (channels.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        // First RAJA Panel's light guide (beIN, MBC, Saudi… matched by channel name); else the subscription's own.
        val g = runCatching { panelGuide(channels, now) }.getOrNull()?.takeIf { it.isNotEmpty() }
            ?: subscriptionGuide(channels, now)
            ?: return@withContext
        guide.value = g
        store.guideLoadedAt = now
        try {
            guideFile.bufferedWriter().use { Cache.writeGuide(g, it) }
        } catch (e: Exception) {
            // Not kept.
        }
    }

    /** The panel's guide (a few programmes per channel), for this subscription's channels, by [guideKey]. */
    private fun panelGuide(channels: List<Channel>, now: Long): Map<String, List<Programme>> {
        val o = secureHttp.newCall(Request.Builder().url("${Panel.url}/api/guide").build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            org.json.JSONObject(r.body?.string().orEmpty())
        }
        val keys = o.getJSONObject("keys")
        val lists = o.getJSONArray("p")
        val out = HashMap<String, List<Programme>>()
        for (ch in channels) {
            val k = guideKey(ch)
            if (k in out) continue
            // By name (every quality of a channel: 4K, UHD, HD… share one guide), then by its guide id.
            val n = GuideKey.candidates(ch.name).firstNotNullOfOrNull { c -> keys.optInt(c, -1).takeIf { it >= 0 } }
                ?: ch.epgId?.let { keys.optInt(GuideKey.of(it), -1) }?.takeIf { it >= 0 }
                ?: continue
            val a = lists.optJSONArray(n) ?: continue
            val list = (0 until a.length()).mapNotNull { i ->
                val p = a.optJSONArray(i) ?: return@mapNotNull null
                Programme(k, p.optLong(0), p.optLong(1), p.optString(2), null)
            }.filter { it.end > now }
            if (list.isNotEmpty()) out[k] = list
        }
        return out
    }

    /** The subscription's own XMLTV guide (when it gives one), for channels with a guide id. */
    private fun subscriptionGuide(channels: List<Channel>, now: Long): Map<String, List<Programme>>? {
        val url = catalog.value.guideUrl ?: return null
        val wanted = channels.mapNotNullTo(HashSet()) { it.epgId }
        if (wanted.isEmpty()) return null
        val byId = http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val body = r.body ?: throw IOException("Empty guide")
            Guide.parse(body.byteStream(), wanted, now, now + 8 * HOUR, perChannel = 4)
        }
        val out = HashMap<String, List<Programme>>()
        for (ch in channels) {
            val list = ch.epgId?.let { byId[it.lowercase()] } ?: continue
            out[guideKey(ch)] = list
        }
        return out
    }

    /** Where a channel's programmes are kept: its guide id, or its name when it has none. */
    fun guideKey(ch: Channel): String = ch.epgId?.lowercase()?.takeIf { it.isNotBlank() } ?: "n:" + GuideKey.of(ch.name)

    fun programmes(channel: Channel): List<Programme>? = guide.value[guideKey(channel)]

    suspend fun episodes(show: Show): List<Episode> = withContext(Dispatchers.IO) {
        catalog.value.m3uEpisodes[show.id] ?: xtream()?.episodes(show.id) ?: emptyList()
    }

    suspend fun movieInfo(movie: Movie): MovieInfo? = withContext(Dispatchers.IO) {
        try {
            xtream()?.movieInfo(movie.id)
        } catch (e: Exception) {
            null
        }
    }

    /** The same about a series (its wide picture, story, kind). */
    suspend fun showInfo(show: Show): MovieInfo? = withContext(Dispatchers.IO) {
        try {
            xtream()?.showInfo(show.id)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun accountInfo(): AccountInfo? = withContext(Dispatchers.IO) {
        try {
            xtream()?.info()
        } catch (e: Exception) {
            null
        }
    }

    fun toggleFavorite(key: String) {
        favorites.value = store.toggleFavorite(key)
    }

    fun saveResume(r: Resume) {
        store.saveResume(r)
        resumes.value = store.resumes
    }

    fun clearResume(key: String) {
        store.clearResume(key)
        resumes.value = store.resumes
    }

    /** «حذف سجل المشاهدة»: every film and episode's place is forgotten. */
    fun clearHistory() {
        store.resumes = emptyList()
        resumes.value = emptyList()
    }

    fun signIn(account: Account) {
        store.clearSignInAgain()
        store.account = account
        store.rememberAccount(account)
        catalog.value = Catalog.EMPTY
        guide.value = emptyMap()
        store.guideLoadedAt = 0L
        catalogFile.delete()
        guideFile.delete()
    }

    fun signOut() {
        store.account = null
        store.lastChannel = null
        catalog.value = Catalog.EMPTY
        guide.value = emptyMap()
        catalogFile.delete()
        guideFile.delete()
    }

    /** Categories to show: adult ones only when the viewer allows them. */
    fun visible(cats: List<Category>): List<Category> =
        if (store.showAdult) cats else cats.filterNot { isAdult(it.name) }

    fun hiddenCategoryIds(cats: List<Category>): Set<String> =
        if (store.showAdult) emptySet() else cats.filter { isAdult(it.name) }.mapTo(HashSet()) { it.id }

    private const val HOUR = 60L * 60L * 1000L
    private const val DAY = 24L * HOUR
    // Only the next few hours are kept, so the guide is fetched again every 2 hours (it is small).
    const val GUIDE_MAX_AGE = 2L * HOUR
    const val CATALOG_MAX_AGE = 12L * HOUR
}
