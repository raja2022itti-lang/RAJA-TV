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
        get() {
            val s = sp.getString("account", null) ?: return null
            return try {
                val o = JSONObject(s)
                Account(o.getString("kind"), o.optString("server"), o.optString("user"), o.optString("pass"), o.optString("m3u"), o.optBoolean("panel"))
            } catch (e: Exception) {
                null
            }
        }
        set(a) {
            val e = sp.edit()
            if (a == null) e.remove("account")
            else e.putString(
                "account",
                JSONObject().put("kind", a.kind).put("server", a.server).put("user", a.user).put("pass", a.pass).put("m3u", a.m3uUrl).put("panel", a.panel).toString()
            )
            e.apply()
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
    }
}
