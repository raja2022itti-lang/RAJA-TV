package com.raja.tv.data

import java.io.BufferedReader
import java.io.Writer

/**
 * The catalogue and the guide written to the TV's storage as plain lines, so the app opens at once
 * with what it had, and refreshes in the background.
 */
object Cache {
    private const val VERSION = "raja-cache-1"

    private fun clean(s: String?): String = s?.replace('\t', ' ')?.replace('\n', ' ')?.replace('\r', ' ') ?: ""
    private fun opt(s: String): String? = s.ifEmpty { null }

    fun writeCatalog(c: Catalog, w: Writer) {
        w.write("$VERSION\t${c.loadedAt}\t${clean(c.guideUrl)}\n")
        c.liveCats.forEach { w.write("LC\t${clean(it.id)}\t${clean(it.name)}\n") }
        c.movieCats.forEach { w.write("MC\t${clean(it.id)}\t${clean(it.name)}\n") }
        c.showCats.forEach { w.write("SC\t${clean(it.id)}\t${clean(it.name)}\n") }
        c.channels.forEach {
            w.write("CH\t${clean(it.id)}\t${clean(it.name)}\t${clean(it.logo)}\t${clean(it.categoryId)}\t${clean(it.url)}\t${clean(it.epgId)}\t${it.num}\n")
        }
        c.movies.forEach {
            w.write("MV\t${clean(it.id)}\t${clean(it.name)}\t${clean(it.poster)}\t${clean(it.categoryId)}\t${clean(it.url)}\t${clean(it.rating)}\t${it.added}\n")
        }
        c.shows.forEach {
            w.write("SH\t${clean(it.id)}\t${clean(it.name)}\t${clean(it.poster)}\t${clean(it.categoryId)}\t${clean(it.rating)}\t${it.added}\t${clean(it.plot)}\n")
        }
        c.m3uEpisodes.forEach { (show, list) ->
            list.forEach {
                w.write("EP\t${clean(show)}\t${clean(it.id)}\t${clean(it.title)}\t${it.season}\t${it.number}\t${clean(it.url)}\t${clean(it.image)}\n")
            }
        }
    }

    fun readCatalog(r: BufferedReader): Catalog? {
        val head = r.readLine()?.split('\t') ?: return null
        if (head.firstOrNull() != VERSION) return null
        val loadedAt = head.getOrNull(1)?.toLongOrNull() ?: 0L
        val guide = head.getOrNull(2)?.let { opt(it) }
        val lc = ArrayList<Category>()
        val mc = ArrayList<Category>()
        val sc = ArrayList<Category>()
        val ch = ArrayList<Channel>()
        val mv = ArrayList<Movie>()
        val sh = ArrayList<Show>()
        val ep = HashMap<String, MutableList<Episode>>()
        while (true) {
            val line = r.readLine() ?: break
            val f = line.split('\t')
            fun at(i: Int) = f.getOrElse(i) { "" }
            when (f[0]) {
                "LC" -> lc.add(Category(at(1), at(2)))
                "MC" -> mc.add(Category(at(1), at(2)))
                "SC" -> sc.add(Category(at(1), at(2)))
                "CH" -> ch.add(Channel(at(1), at(2), opt(at(3)), at(4), at(5), opt(at(6)), at(7).toIntOrNull() ?: 0))
                "MV" -> mv.add(Movie(at(1), at(2), opt(at(3)), at(4), at(5), opt(at(6)), at(7).toLongOrNull() ?: 0L))
                "SH" -> sh.add(Show(at(1), at(2), opt(at(3)), at(4), opt(at(5)), at(6).toLongOrNull() ?: 0L, opt(at(7))))
                "EP" -> ep.getOrPut(at(1)) { ArrayList() }
                    .add(Episode(at(2), at(3), at(4).toIntOrNull() ?: 1, at(5).toIntOrNull() ?: 0, at(6), null, opt(at(7))))
            }
        }
        return Catalog(lc, ch, mc, mv, sc, sh, ep, guide, loadedAt)
    }

    fun writeGuide(g: Map<String, List<Programme>>, w: Writer) {
        w.write("$VERSION\n")
        g.forEach { (ch, list) ->
            list.forEach { w.write("${clean(ch)}\t${it.start}\t${it.end}\t${clean(it.title)}\t${clean(it.desc)}\n") }
        }
    }

    fun readGuide(r: BufferedReader): Map<String, List<Programme>> {
        if (r.readLine() != VERSION) return emptyMap()
        val out = HashMap<String, MutableList<Programme>>()
        while (true) {
            val f = (r.readLine() ?: break).split('\t')
            if (f.size < 4) continue
            val p = Programme(f[0], f[1].toLongOrNull() ?: continue, f[2].toLongOrNull() ?: continue, f[3], f.getOrNull(4)?.let { opt(it) })
            out.getOrPut(p.channel) { ArrayList() }.add(p)
        }
        return out
    }
}
