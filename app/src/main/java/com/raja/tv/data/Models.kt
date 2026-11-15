package com.raja.tv.data

import java.net.URI
import java.net.URLDecoder

/** A subscription: an Xtream Codes server with its user, or an M3U playlist link. */
data class Account(
    val kind: String,
    val server: String = "",
    val user: String = "",
    val pass: String = "",
    val m3uUrl: String = "",
    /** Signed in through RAJA Panel (username and password only): the panel is asked again on each start. */
    val panel: Boolean = false
) {
    val isXtream: Boolean get() = kind == XTREAM

    companion object {
        const val XTREAM = "xtream"
        const val M3U = "m3u"

        /**
         * An Xtream account from what was typed. A whole get.php or player_api.php link pasted in the
         * server box brings its own user and password.
         */
        fun xtream(serverInput: String, user: String, pass: String): Account {
            var server = serverInput.trim()
            if (!server.startsWith("http://") && !server.startsWith("https://")) server = "http://$server"
            var u = user.trim()
            var p = pass.trim()
            try {
                val uri = URI(server)
                val query = uri.rawQuery
                if (query != null) {
                    val params = query.split('&').mapNotNull {
                        val i = it.indexOf('=')
                        if (i <= 0) null else it.substring(0, i) to URLDecoder.decode(it.substring(i + 1), "UTF-8")
                    }.toMap()
                    params["username"]?.let { if (u.isEmpty()) u = it }
                    params["password"]?.let { if (p.isEmpty()) p = it }
                }
                if (query != null || (uri.path ?: "").endsWith(".php")) {
                    server = uri.scheme + "://" + uri.rawAuthority
                }
            } catch (e: Exception) {
                // Not a link: kept as typed.
            }
            return Account(XTREAM, server.trimEnd('/'), u, p)
        }
    }
}

data class Category(val id: String, val name: String)

data class Channel(
    val id: String,
    val name: String,
    val logo: String?,
    val categoryId: String,
    val url: String,
    val epgId: String?,
    val num: Int
)

data class Movie(
    val id: String,
    val name: String,
    val poster: String?,
    val categoryId: String,
    val url: String,
    val rating: String?,
    val added: Long
)

data class Show(
    val id: String,
    val name: String,
    val poster: String?,
    val categoryId: String,
    val rating: String?,
    val added: Long,
    val plot: String?
)

data class Episode(
    val id: String,
    val title: String,
    val season: Int,
    val number: Int,
    val url: String,
    val plot: String?,
    val image: String?,
    /** When the server added it (its "added", seconds); 0: not given. */
    val added: Long = 0L,
    /** The server gave the episode's number itself (not counted from its place in the list). */
    val numbered: Boolean = true
)

/** More about a film (Xtream only). */
data class MovieInfo(
    val plot: String?,
    val cast: String?,
    val director: String?,
    val genre: String?,
    val duration: String?,
    val rating: String?,
    val trailer: String?,
    val backdrop: String?,
    val year: String?,
    /** The server's own poster in its details (when the list's picture is missing or broken). */
    val poster: String? = null,
    /** The country of production as the server writes it ("Turkey", "Saudi Arabia"); null when it gives none. */
    val country: String? = null,
    /** Another poster of the same work found by the panel (IMDb, Wikipedia), tried when the server's fail. */
    val alt: String? = null,
    /** The picture the reseller chose for this work in the panel: shown before any other. */
    val chosen: String? = null,
)

data class Programme(val channel: String, val start: Long, val end: Long, val title: String, val desc: String?)

data class AccountInfo(val status: String?, val expires: Long?, val activeCons: Int?, val maxCons: Int?)

/** Everything the subscription offers. */
data class Catalog(
    val liveCats: List<Category>,
    val channels: List<Channel>,
    val movieCats: List<Category>,
    val movies: List<Movie>,
    val showCats: List<Category>,
    val shows: List<Show>,
    /** Episodes of the series of an M3U list (an Xtream server gives them per series). */
    val m3uEpisodes: Map<String, List<Episode>> = emptyMap(),
    /** The programme guide link the list names (M3U), if any. */
    val guideUrl: String? = null,
    val loadedAt: Long = System.currentTimeMillis()
) {
    companion object {
        val EMPTY = Catalog(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
    }
}

/** Adult categories, hidden unless the viewer shows them. */
fun isAdult(name: String): Boolean {
    val n = name.lowercase()
    return listOf("adult", "xxx", "18+", "+18", "porn", "للكبار", "كبار فقط").any { it in n }
}

/**
 * The first [n] items newest first, when the source gives dates (true); otherwise the source's own
 * order (false), so a screen never calls an undated list "the latest".
 */
fun <T> newestFirst(list: List<T>, date: (T) -> Long, n: Int): Pair<List<T>, Boolean> {
    val dated = list.any { date(it) > 0L }
    return (if (dated) list.sortedByDescending(date) else list).take(n) to dated
}
