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

/** What the app keeps on the TV: the account, favourites, where each film stopped, settings. */
class Store(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("raja", Context.MODE_PRIVATE)

    var account: Account?
        get() = sp.getString("account", null)?.let { accountFrom(it) }
        set(a) {
            val e = sp.edit()
            if (a == null) e.remove("account") else e.putString("account", accountJson(a).toString())
            e.apply()
        }

    /** Every user signed in on this TV (newest first), to sign in again with one press. */
    var accounts: List<Account>
        get() {
            val s = sp.getString("accounts", null) ?: return emptyList()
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
            sp.edit().putString("accounts", a.toString()).apply()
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
        get() = sp.getString("mix_link", null)?.let { accountFrom(it) }
        set(a) {
            val e = sp.edit()
            if (a == null) e.remove("mix_link") else e.putString("mix_link", accountJson(a).toString())
            e.apply()
        }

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

    var showAdult: Boolean
        get() = sp.getBoolean("show_adult", false)
        set(v) = sp.edit().putBoolean("show_adult", v).apply()

    /** The player's picture size (fit, zoom, stretch, box), kept for every channel and film. */
    var pictureSize: Int
        get() = sp.getInt("picture_size", 0)
        set(v) = sp.edit().putInt("picture_size", v).apply()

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
            val s = sp.getString("resume", null) ?: return emptyList()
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
            sp.edit().putString("resume", a.toString()).apply()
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

        /** The same user: by name for panel users (the panel picks the server), else by server and name. */
        fun sameUser(a: Account, b: Account): Boolean =
            if (a.panel && b.panel) a.user == b.user
            else a.kind == b.kind && a.server == b.server && a.user == b.user && a.m3uUrl == b.m3uUrl
    }
}
