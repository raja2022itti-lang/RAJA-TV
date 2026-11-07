package com.raja.tv.data

import java.io.BufferedReader

/**
 * Reads an M3U playlist line by line into channels, films and series. A link with /movie/ (or a
 * film file) is a film, a link with /series/ an episode, everything else a live channel. Episodes
 * are gathered into series by their name ("Name S01 E02").
 */
object M3u {
    private val attr = Regex("""([\w-]+)="([^"]*)"""")
    private val episodeName = Regex("""^(.*?)[\s._-]*[Ss](\d{1,3})[\s._-]*[Ee](\d{1,4})""")
    private val filmExt = setOf("mp4", "mkv", "avi", "mov", "m4v", "wmv", "flv", "webm")

    fun parse(reader: BufferedReader): Catalog {
        val liveCats = LinkedHashMap<String, Category>()
        val movieCats = LinkedHashMap<String, Category>()
        val showCats = LinkedHashMap<String, Category>()
        val channels = ArrayList<Channel>()
        val movies = ArrayList<Movie>()
        val shows = LinkedHashMap<String, Show>()
        val episodes = HashMap<String, MutableList<Episode>>()
        var guide: String? = null

        var name: String? = null
        var attrs: Map<String, String> = emptyMap()
        var count = 0
        while (true) {
            val raw = reader.readLine() ?: break
            val line = raw.trim()
            when {
                line.isEmpty() -> {}
                line.startsWith("#EXTM3U") -> {
                    val a = attributes(line)
                    guide = (a["url-tvg"] ?: a["x-tvg-url"])?.split(',')?.firstOrNull()?.trim()?.ifBlank { null }
                }
                line.startsWith("#EXTINF") -> {
                    attrs = attributes(line)
                    name = titleOf(line).ifBlank { attrs["tvg-name"].orEmpty() }
                }
                line.startsWith("#EXTGRP:") -> {
                    if (attrs["group-title"].isNullOrBlank()) attrs = attrs + ("group-title" to line.substringAfter(':').trim())
                }
                line.startsWith("#") -> {}
                else -> {
                    val title = name ?: line.substringAfterLast('/')
                    val group = attrs["group-title"]?.trim().orEmpty().ifEmpty { "بدون فئة" }
                    val logo = attrs["tvg-logo"]?.takeIf { it.isNotBlank() }
                    val id = (count++).toString()
                    when (kindOf(line)) {
                        Kind.MOVIE -> {
                            val cat = movieCats.getOrPut(group) { Category("m${movieCats.size}", group) }
                            movies.add(Movie(id, title, logo, cat.id, line, null, 0L))
                        }
                        Kind.EPISODE -> {
                            val cat = showCats.getOrPut(group) { Category("s${showCats.size}", group) }
                            val m = episodeName.find(title)
                            val showName = m?.groupValues?.get(1)?.trim()?.ifBlank { null } ?: title
                            val season = m?.groupValues?.get(2)?.toIntOrNull() ?: 1
                            val number = m?.groupValues?.get(3)?.toIntOrNull() ?: ((episodes[showKey(showName)]?.size ?: 0) + 1)
                            val key = showKey(showName)
                            shows.getOrPut(key) { Show(key, showName, logo, cat.id, null, 0L, null) }
                            episodes.getOrPut(key) { ArrayList() }
                                .add(Episode(id, title, season, number, line, null, logo))
                        }
                        Kind.LIVE -> {
                            val cat = liveCats.getOrPut(group) { Category("l${liveCats.size}", group) }
                            channels.add(
                                Channel(
                                    id, title, logo, cat.id, line,
                                    attrs["tvg-id"]?.takeIf { it.isNotBlank() },
                                    attrs["tvg-chno"]?.toIntOrNull() ?: (channels.size + 1)
                                )
                            )
                        }
                    }
                    name = null
                    attrs = emptyMap()
                }
            }
        }
        return Catalog(
            liveCats.values.toList(), channels,
            movieCats.values.toList(), movies,
            showCats.values.toList(), shows.values.toList(),
            episodes.mapValues { (_, list) -> list.sortedWith(compareBy({ it.season }, { it.number })) },
            guide
        )
    }

    enum class Kind { LIVE, MOVIE, EPISODE }

    fun kindOf(url: String): Kind {
        val path = url.substringBefore('?').lowercase()
        return when {
            "/series/" in path -> Kind.EPISODE
            "/movie/" in path -> Kind.MOVIE
            path.substringAfterLast('.', "") in filmExt && "/live/" !in path -> Kind.MOVIE
            else -> Kind.LIVE
        }
    }

    private fun showKey(name: String) = "m3u:" + name.lowercase()

    fun attributes(line: String): Map<String, String> =
        attr.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }

    /** The title after the comma that ends the attributes (commas inside quotes do not count). */
    fun titleOf(line: String): String {
        var quoted = false
        for (i in line.indices) {
            val c = line[i]
            if (c == '"') quoted = !quoted
            else if (c == ',' && !quoted) return line.substring(i + 1).trim()
        }
        return ""
    }
}
