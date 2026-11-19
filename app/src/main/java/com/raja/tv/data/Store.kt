package com.raja.tv.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Something being watched, to go back to it («تابع المشاهدة»). */
data class Resume(
    /** "movie:<id>" or "ep:<id>". */
    val key: String,
    val title: String,
    val poster: String?,
    val url: String,
    val positionMs: Long,
    val durationMs: Long,
    val at: Long,
    /** For an episode: its series, to open it. */
    val showId: String? = null
)

/**
 * What the app keeps on the TV: the account, favourites, where each film stopped, settings.
 * Accounts (passwords), the commentary line and watch links (they carry the login) are kept encrypted
 * ([SecretStore]: AES-256-GCM, key in the Android Keystore); settings stay as they were.
 */
class Store(context: Context) {
    val sp = context.applicationContext.getSharedPreferences("raja", Context.MODE_PRIVATE)
    private val kv = PrefsKv(sp)

    /** Seals the secrets, and the cached catalogue (every channel link carries the login). */
    val box = SecureBox(kv, KeystoreWrap())
    private val secrets = SecretStore(kv, box, SECRETS)

    /** A saved account could not be opened (lost key, damaged data): the login screen asks to sign in again. */
    val signInAgain: Boolean get() = secrets.signInAgain
    fun clearSignInAgain() = secrets.clearSignInAgain()

    var account: Account?
        get() = secrets.get("account")?.let { accountFrom(it) }
        set(a) = secrets.set("account", a?.let { accountJson(it).toString() })

    /** Every user signed in on this TV (newest first), to sign in again with one press. */
    var accounts: List<Account>
        get() {
            val s = secrets.get("accounts") ?: return emptyList()
            return try {
                val a = JSONArray(s)
                (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { accountFrom(it.toString()) } }
            } catch (e: Exception) {
                emptyList()
            }
        }
        set(list) {
            val a = JSONArray()
            list.take(MAX_ACCOUNTS).forEach { a.put(accountJson(it)) }
            secrets.set("accounts", a.toString())
        }

    /** Keeps [a] at the top of the saved users (a panel user moved to another server stays one entry). */
    fun rememberAccount(a: Account) {
        accounts = listOf(a) + accounts.filterNot { sameUser(it, a) }
    }

    fun forgetAccount(a: Account) {
        accounts = accounts.filterNot { sameUser(it, a) }
    }

    /** The customer's second line from RAJA Panel (commentary from its channels), or null. */
    var mixLink: Account?
        get() = secrets.get("mix_link")?.let { accountFrom(it) }
        set(a) = secrets.set("mix_link", a?.let { accountJson(it).toString() })

    /** «مباراة اليوم»: the channel whose picture is shown (its id) and the one whose commentary is heard (kept
     * sealed: its link carries the line), and whether the score clock shows over it. */
    var matchPicture: String?
        get() = sp.getString("match_pic", null)
        set(v) = sp.edit().putString("match_pic", v).apply()

    var matchSound: Channel?
        get() = secrets.get("match_sound")?.let { t ->
            runCatching { JSONObject(t).let { o -> Channel(o.getString("id"), o.getString("name"), o.optString("logo").ifBlank { null }, "", o.getString("url"), null, 0) } }.getOrNull()
        }
        set(c) = secrets.set("match_sound", c?.let { JSONObject().put("id", it.id).put("name", it.name).put("logo", it.logo ?: "").put("url", it.url).toString() })

    var matchClock: Boolean
        get() = sp.getBoolean("match_clock", true)
        set(v) = sp.edit().putBoolean("match_clock", v).apply()

    /** Whether this customer may play two streams at once (a linked line, or a line for two devices). */
    var mixAllowed: Boolean
        get() = sp.getBoolean("mix_ok", false)
        set(v) = sp.edit().putBoolean("mix_ok", v).apply()

    /** How much later (ms) the commentary plays than the picture, for a pair of channels; negative: earlier. */
    fun mixOffset(pair: String): Long = sp.getLong("mix_off_$pair", 0L)
    fun setMixOffset(pair: String, ms: Long) = sp.edit().putLong("mix_off_$pair", ms).apply()

    private fun accountJson(a: Account) = JSONObject().put("kind", a.kind).put("server", a.server).put("user", a.user)
        .put("pass", a.pass).put("m3u", a.m3uUrl).put("panel", a.panel)

    private fun accountFrom(s: String): Account? = try {
        val o = JSONObject(s)
        Account(o.getString("kind"), o.optString("server"), o.optString("user"), o.optString("pass"), o.optString("m3u"), o.optBoolean("panel"))
    } catch (e: Exception) {
        null
    }

    /** "live:<id>", "movie:<id>", "show:<id>". */
    var favorites: Set<String>
        get() = sp.getStringSet("favorites", null)?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("favorites", HashSet(v)).apply()

    fun toggleFavorite(key: String): Set<String> {
        val now = favorites
        val next = if (key in now) now - key else now + key
        favorites = next
        return next
    }

    var lastChannel: String?
        get() = sp.getString("last_channel", null)
        set(v) = sp.edit().putString("last_channel", v).apply()

    var openLastChannel: Boolean
        get() = sp.getBoolean("open_last", false)
        set(v) = sp.edit().putBoolean("open_last", v).apply()

    /** RAJA TV's score clock over a live match (on by default), its goal animation, and the delay used when the
     * channel's own clock cannot be read (seconds). */
    /** Films, episodes and channels played in another app (RAJA Player, VLC, MX…) instead of this one. */
    var externalPlayer: Boolean
        get() = sp.getBoolean("external_player", false)
        set(v) = sp.edit().putBoolean("external_player", v).apply()

    var scoreClock: Boolean
        get() = sp.getBoolean("score_clock", true)
        set(v) = sp.edit().putBoolean("score_clock", v).apply()

    var goalAnim: Boolean
        get() = sp.getBoolean("goal_anim", true)
        set(v) = sp.edit().putBoolean("goal_anim", v).apply()

    /** «قناة اختبار ساعة المباراة» listed under RAJA TV (off: customers never see it unless they turn it on). */
    var clockTest: Boolean
        get() = sp.getBoolean("clock_test", false)
        set(v) = sp.edit().putBoolean("clock_test", v).apply()

    var clockDelay: Int
        get() = sp.getInt("clock_delay", 60)
        set(v) = sp.edit().putInt("clock_delay", v).apply()

    var showAdult: Boolean
        get() = sp.getBoolean("show_adult", false)
        set(v) = sp.edit().putBoolean("show_adult", v).apply()

    /** The player's picture size (fit, zoom, stretch, box), kept for every channel and film. */
    var pictureSize: Int
        get() = sp.getInt("picture_size", 0)
        set(v) = sp.edit().putInt("picture_size", v).apply()

    /** Pixel cleaner (experimental): 0 off (default), 1 light, 2 medium, 3 strong. */
    var cleanLevel: Int
        get() = sp.getInt("clean_level", 0)
        set(v) = sp.edit().putInt("clean_level", v).apply()

    /** «رفع دقة الصورة»: off by default, independent of the pixel cleaner. */
    var upscale: Boolean
        get() = sp.getBoolean("upscale", false)
        set(v) = sp.edit().putBoolean("upscale", v).apply()

    /** "ar" or "en"; null until the viewer picks one. */
    var language: String?
        get() = sp.getString("language", null)
        set(v) = sp.edit().putString("language", v).apply()

    /** How much the screen moves when an item is selected: "full", "reduced" or "off". */
    var motion: String
        get() = sp.getString("motion", "full") ?: "full"
        set(v) = sp.edit().putString("motion", v).apply()

    var guideLoadedAt: Long
        get() = sp.getLong("guide_at", 0L)
        set(v) = sp.edit().putLong("guide_at", v).apply()

    /** Most recent first. */
    var resumes: List<Resume>
        get() {
            val s = secrets.get("resume") ?: return emptyList()
            return try {
                val a = JSONArray(s)
                (0 until a.length()).mapNotNull { i ->
                    val o = a.optJSONObject(i) ?: return@mapNotNull null
                    Resume(
                        o.getString("key"), o.optString("title"), o.optString("poster").ifBlank { null },
                        o.optString("url"), o.optLong("pos"), o.optLong("dur"), o.optLong("at"),
                        o.optString("show").ifBlank { null }
                    )
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
        set(list) {
            val a = JSONArray()
            list.take(MAX_RESUMES).forEach { r ->
                a.put(
                    JSONObject().put("key", r.key).put("title", r.title).put("poster", r.poster ?: "")
                        .put("url", r.url).put("pos", r.positionMs).put("dur", r.durationMs).put("at", r.at)
                        .put("show", r.showId ?: "")
                )
            }
            secrets.set("resume", a.toString())
        }

    fun resumeOf(key: String): Resume? = resumes.firstOrNull { it.key == key }

    fun saveResume(r: Resume) {
        resumes = listOf(r) + resumes.filter { it.key != r.key }
    }

    fun clearResume(key: String) {
        resumes = resumes.filter { it.key != key }
    }

    companion object {
        private const val MAX_RESUMES = 40
        private const val MAX_ACCOUNTS = 20

        /** The values that carry logins: kept sealed. */
        val SECRETS = listOf("account", "accounts", "mix_link", "resume", "match_sound")

        /** The same user: by name for panel users (the panel picks the server), else by server and name. */
        fun sameUser(a: Account, b: Account): Boolean =
            if (a.panel && b.panel) a.user == b.user
            else a.kind == b.kind && a.server == b.server && a.user == b.user && a.m3uUrl == b.m3uUrl
    }
}
