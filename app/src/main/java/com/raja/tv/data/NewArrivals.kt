package com.raja.tv.data

/**
 * «جديد الأفلام والمسلسلات»: the newest titles of the customer's own server, from the list the app already has
 * (each customer sees their own server). Films are ordered by the date the server added them ("added");
 * series by the server's last change ("last_modified"), which moves when an episode is added, so a series
 * is shown as «حلقة جديدة», not as a new series. Titles the server gives no date are left out; a server
 * that gives none (an M3U list) makes [Result.dated] false, and no order is guessed.
 */
object NewArrivals {
    class Item(val movie: Movie?, val show: Show?, val added: Long) {
        val id get() = movie?.let { "m:${it.id}" } ?: "s:${show!!.id}"
        val title get() = movie?.name ?: show!!.name
        val poster get() = movie?.poster ?: show?.poster
        val isShow get() = show != null
    }

    class Result(val items: List<Item>, val dated: Boolean)

    /** Server dates are in seconds; a few send milliseconds. Dates in the future or before 2000 are not trusted. */
    fun millis(v: Long, now: Long): Long {
        val ms = if (v in 1..99_999_999_999L) v * 1000 else v
        return if (ms < 946_684_800_000L || ms > now + 86_400_000L) 0L else ms
    }

    fun latest(c: Catalog, hiddenMovieCats: Set<String>, hiddenShowCats: Set<String>, now: Long, limit: Int = 60): Result {
        val films = c.movies.asSequence().filter { it.categoryId !in hiddenMovieCats }
            .map { Item(it, null, millis(it.added, now)) }
        val series = c.shows.asSequence().filter { it.categoryId !in hiddenShowCats }
            .map { Item(null, it, millis(it.added, now)) }
        val all = (films + series).filter { it.added > 0L }.toList()
        // The same title listed twice (two categories): once.
        val seen = HashSet<String>()
        val items = all.sortedByDescending { it.added }.filter { seen.add((if (it.isShow) "s:" else "m:") + it.title.trim().lowercase()) }.take(limit)
        return Result(items, all.isNotEmpty() || (c.movies.isEmpty() && c.shows.isEmpty()))
    }

    /** Twelve hours after the list was loaded, it is loaded again (when the channel opens, if the app was closed). */
    fun due(loadedAt: Long, now: Long) = now - loadedAt >= Repo.CATALOG_MAX_AGE
}
