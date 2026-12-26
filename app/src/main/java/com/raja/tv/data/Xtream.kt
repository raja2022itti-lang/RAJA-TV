package com.raja.tv.data

import android.util.JsonReader
import android.util.JsonToken
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InputStreamReader
import java.net.URLEncoder

/** The server itself says the user or the password is wrong. */
class WrongDetails : IOException("Wrong user or password")

/** Talks to an Xtream Codes server (player_api.php). */
class Xtream(private val http: OkHttpClient, private val account: Account) {

    private val base = account.server.trimEnd('/')
    private val u = account.user
    private val p = account.pass

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun api(action: String? = null, extra: String = ""): String =
        "$base/player_api.php?username=${enc(u)}&password=${enc(p)}" + (action?.let { "&action=$it" } ?: "") + extra

    val guideUrl: String get() = "$base/xmltv.php?username=${enc(u)}&password=${enc(p)}"

    fun liveUrl(id: String) = "$base/live/$u/$p/$id.ts"
    fun movieUrl(id: String, ext: String) = "$base/movie/$u/$p/$id.${ext.ifBlank { "mp4" }}"
    fun episodeUrl(id: String, ext: String) = "$base/series/$u/$p/$id.${ext.ifBlank { "mp4" }}"

    private fun text(url: String): String {
        http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            return r.body?.string() ?: ""
        }
    }

    /** Reads a JSON list of objects one by one (the lists can hold tens of thousands). */
    private fun eachObject(url: String, onItem: (Map<String, String?>) -> Unit) {
        http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val body = r.body ?: return
            JsonReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { j ->
                if (j.peek() != JsonToken.BEGIN_ARRAY) {
                    j.skipValue() // {} or an error object: nothing in it
                    return
                }
                j.beginArray()
                while (j.hasNext()) {
                    if (j.peek() != JsonToken.BEGIN_OBJECT) {
                        j.skipValue()
                        continue
                    }
                    onItem(readFlat(j))
                }
                j.endArray()
            }
        }
    }

    /** One object's plain values as text; lists and objects inside are left out. */
    private fun readFlat(j: JsonReader): Map<String, String?> {
        val m = HashMap<String, String?>()
        j.beginObject()
        while (j.hasNext()) {
            val name = j.nextName()
            when (j.peek()) {
                JsonToken.STRING, JsonToken.NUMBER -> m[name] = j.nextString()
                JsonToken.BOOLEAN -> m[name] = j.nextBoolean().toString()
                JsonToken.NULL -> {
                    j.nextNull()
                    m[name] = null
                }
                else -> j.skipValue()
            }
        }
        j.endObject()
        return m
    }

    fun info(): AccountInfo {
        val o = JSONObject(text(api())).optJSONObject("user_info") ?: throw IOException("Not an Xtream server")
        if (o.optString("auth") == "0") throw WrongDetails()
        return AccountInfo(
            status = o.optString("status").ifBlank { null },
            expires = o.optString("exp_date").toLongOrNull()?.times(1000L),
            activeCons = o.optString("active_cons").toIntOrNull(),
            maxCons = o.optString("max_connections").toIntOrNull()
        )
    }

    private fun categories(action: String): List<Category> {
        val out = ArrayList<Category>()
        eachObject(api(action)) { o ->
            val id = o["category_id"] ?: return@eachObject
            out.add(Category(id, o["category_name"]?.trim().orEmpty().ifEmpty { id }))
        }
        return out
    }

    fun liveCategories() = categories("get_live_categories")
    fun movieCategories() = categories("get_vod_categories")
    fun showCategories() = categories("get_series_categories")

    fun channels(): List<Channel> {
        val out = ArrayList<Channel>()
        eachObject(api("get_live_streams")) { o ->
            val id = o["stream_id"] ?: return@eachObject
            out.add(
                Channel(
                    id = id,
                    name = o["name"]?.trim().orEmpty(),
                    logo = o["stream_icon"]?.takeIf { it.isNotBlank() },
                    categoryId = o["category_id"].orEmpty(),
                    url = liveUrl(id),
                    epgId = o["epg_channel_id"]?.takeIf { it.isNotBlank() },
                    num = o["num"]?.toDoubleOrNull()?.toInt() ?: 0
                )
            )
        }
        return out
    }

    fun movies(): List<Movie> {
        val out = ArrayList<Movie>()
        eachObject(api("get_vod_streams")) { o ->
            val id = o["stream_id"] ?: return@eachObject
            out.add(
                Movie(
                    id = id,
                    name = o["name"]?.trim().orEmpty(),
                    poster = o["stream_icon"]?.takeIf { it.isNotBlank() },
                    categoryId = o["category_id"].orEmpty(),
                    url = movieUrl(id, o["container_extension"].orEmpty()),
                    rating = o["rating"]?.takeIf { it.isNotBlank() && it != "0" },
                    added = o["added"]?.toLongOrNull() ?: 0L
                )
            )
        }
        return out
    }

    fun shows(): List<Show> {
        val out = ArrayList<Show>()
        eachObject(api("get_series")) { o ->
            val id = o["series_id"] ?: return@eachObject
            out.add(
                Show(
                    id = id,
                    name = o["name"]?.trim().orEmpty(),
                    poster = o["cover"]?.takeIf { it.isNotBlank() },
                    categoryId = o["category_id"].orEmpty(),
                    rating = o["rating"]?.takeIf { it.isNotBlank() && it != "0" },
                    added = o["last_modified"]?.toLongOrNull() ?: 0L,
                    plot = o["plot"]?.takeIf { it.isNotBlank() }
                )
            )
        }
        return out
    }

    fun episodes(showId: String): List<Episode> {
        val root = JSONObject(text(api("get_series_info", "&series_id=${enc(showId)}")))
        val out = ArrayList<Episode>()
        val seasons: List<Pair<Int, JSONArray>> = when (val e = root.opt("episodes")) {
            is JSONObject -> e.keys().asSequence().mapNotNull { k -> e.optJSONArray(k)?.let { (k.toIntOrNull() ?: 0) to it } }.toList()
            is JSONArray -> (0 until e.length()).mapNotNull { i -> e.optJSONArray(i)?.let { (i + 1) to it } }
            else -> emptyList()
        }
        for ((seasonKey, list) in seasons) {
            for (i in 0 until list.length()) {
                val ep = list.optJSONObject(i) ?: continue
                val id = ep.optString("id")
                if (id.isBlank()) continue
                val info = ep.optJSONObject("info")
                val season = ep.optString("season").toIntOrNull() ?: seasonKey
                val given = ep.optString("episode_num").toIntOrNull()
                val number = given ?: (i + 1)
                out.add(
                    Episode(
                        id = id,
                        title = ep.optString("title"), // blank: the screen names it by its number
                        season = season,
                        number = number,
                        url = episodeUrl(id, ep.optString("container_extension")),
                        plot = info?.optString("plot")?.ifBlank { null },
                        image = info?.optString("movie_image")?.ifBlank { null },
                        added = ep.optString("added").toLongOrNull() ?: 0L,
                        numbered = given != null
                    )
                )
            }
        }
        return out.sortedWith(compareBy({ it.season }, { it.number }))
    }

    /** What the server says about a series itself (its wide picture, story, genre, year), from the same answer as its episodes. */
    fun showInfo(id: String): MovieInfo? {
        val root = JSONObject(text(api("get_series_info", "&series_id=${enc(id)}")))
        val i = root.optJSONObject("info") ?: return null
        val backdrop = i.optJSONArray("backdrop_path")?.optString(0)?.ifBlank { null } ?: i.optString("backdrop_path").takeIf { it.startsWith("http") }
        return MovieInfo(
            plot = i.optString("plot").ifBlank { null },
            cast = i.optString("cast").ifBlank { null },
            director = i.optString("director").ifBlank { null },
            genre = i.optString("genre").ifBlank { null },
            duration = null,
            rating = i.optString("rating").ifBlank { null }?.takeIf { it != "0" },
            trailer = i.optString("youtube_trailer").ifBlank { null },
            backdrop = backdrop,
            year = i.optString("releaseDate").ifBlank { i.optString("release_date") }.take(4).ifBlank { null }?.takeIf { it.all(Char::isDigit) },
            poster = listOf("cover", "cover_big", "movie_image").map { i.optString(it) }.firstOrNull { it.startsWith("http") },
            country = i.optString("country").trim().ifBlank { null },
        )
    }

    fun movieInfo(id: String): MovieInfo? {
        val root = JSONObject(text(api("get_vod_info", "&vod_id=${enc(id)}")))
        val i = root.optJSONObject("info") ?: return null
        val backdrop = i.optJSONArray("backdrop_path")?.optString(0)?.ifBlank { null }
        return MovieInfo(
            plot = i.optString("plot").ifBlank { i.optString("description") }.ifBlank { null },
            cast = i.optString("cast").ifBlank { i.optString("actors") }.ifBlank { null },
            director = i.optString("director").ifBlank { null },
            genre = i.optString("genre").ifBlank { null },
            duration = i.optString("duration").ifBlank { null },
            rating = i.optString("rating").ifBlank { null }?.takeIf { it != "0" },
            trailer = i.optString("youtube_trailer").ifBlank { null },
            backdrop = backdrop,
            year = i.optString("releasedate").ifBlank { i.optString("release_date") }.take(4).ifBlank { null },
            poster = listOf("movie_image", "cover_big", "cover").map { i.optString(it) }.firstOrNull { it.startsWith("http") },
            country = i.optString("country").trim().ifBlank { null },
        )
    }
}
