package com.raja.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «جديد الأفلام والمسلسلات»: a film added and an episode added appear first with their category and
 * season/episode; nothing is guessed; each server's own titles.
 */
class NewFeedTest {
    private val now = 1_794_474_000_000L // 2026-11-12
    private val s = now / 1000
    private val day = 86_400L
    private val cats = listOf(Category("m1", "أفلام عربية"), Category("m2", "أفلام أجنبية"))
    private val showCats = listOf(Category("s1", "مسلسلات تركية"))
    private fun movie(id: String, name: String, added: Long, cat: String = "m1") = Movie(id, name, "p$id", cat, "u$id", null, added)
    private fun show(id: String, name: String, modified: Long, cat: String = "s1") = Show(id, name, "q$id", cat, null, modified, null)
    private fun ep(id: String, season: Int, n: Int, added: Long, numbered: Boolean = true) =
        Episode(id, "", season, n, "e$id", null, null, added, numbered)
    private fun catalog(movies: List<Movie>, shows: List<Show>) =
        Catalog(emptyList(), emptyList(), cats, movies, showCats, shows, loadedAt = now)

    private val base = catalog(
        listOf(movie("1", "Old film", s - 20 * day), movie("2", "Film of last week", s - 7 * day, "m2")),
        listOf(show("10", "المؤسس عثمان", s - 3 * day))
    )
    private val baseEpisodes = mapOf("10" to listOf(ep("a", 6, 11, s - 10 * day), ep("b", 6, 12, s - 3 * day)))

    @Test fun aNewFilmAndANewEpisodeComeFirstWithTheirDetails() {
        // The server adds a film and an episode.
        val c = base.copy(
            movies = base.movies + movie("3", "Film added now", s - 600, "m2"),
            shows = listOf(show("10", "المؤسس عثمان", s - 120))
        )
        val eps = mapOf("10" to baseEpisodes["10"]!! + ep("c", 6, 13, s - 120))
        val list = NewFeed.assemble(c, emptySet(), emptySet(), now, { eps[it.id] })
        assertEquals(listOf("e:10:c", "m:3", "m:2", "m:1"), list.map { it.key })
        val e = list[0]
        assertEquals("episode", e.kind)
        assertEquals(6, e.season)
        assertEquals(13, e.episode)
        assertEquals("مسلسلات تركية", e.category)
        assertEquals((s - 120) * 1000, e.added)
        assertEquals("أفلام أجنبية", list[1].category)
        assertEquals("movie", list[1].kind)
    }

    @Test fun nothingGuessed() {
        val c = catalog(
            listOf(movie("1", "No date", 0), movie("2", "Unknown category", s - 100, "zz")),
            listOf(show("10", "Episodes not numbered", s - 50), show("11", "Episodes not reachable", s - 60))
        )
        val eps = mapOf("10" to listOf(ep("x", 1, 1, s - 50, numbered = false)))
        val list = NewFeed.assemble(c, emptySet(), emptySet(), now, { eps[it.id] })
        assertFalse(list.any { it.title == "No date" })
        val notNumbered = list.first { it.showId == "10" }
        assertEquals("show", notNumbered.kind)
        assertNull(notNumbered.season)
        assertNull(notNumbered.episode)
        val unreachable = list.first { it.showId == "11" }
        assertEquals("show", unreachable.kind)
        // Its time is the series' last change, as the server gives it.
        assertEquals((s - 60) * 1000, unreachable.added)
        assertEquals("", list.first { it.movieId == "2" }.category)
    }

    @Test fun eachServerItsOwn() {
        val a = NewFeed.assemble(catalog(listOf(movie("1", "Only on A", s)), emptyList()), emptySet(), emptySet(), now, { null })
        val b = NewFeed.assemble(catalog(emptyList(), listOf(show("9", "Only on B", s))), emptySet(), emptySet(), now, { null })
        assertEquals(listOf("Only on A"), a.map { it.title })
        assertEquals(listOf("Only on B"), b.map { it.title })
    }

    @Test fun hiddenCategoriesAndRepeats() {
        val c = catalog(listOf(movie("1", "Film", s - 1), movie("2", "film", s - 2, "m2"), movie("3", "Adult", s, "x")), emptyList())
        assertEquals(listOf("m:1"), NewFeed.assemble(c, setOf("x"), emptySet(), now, { null }).map { it.key })
    }

    @Test fun serverTimes() {
        assertEquals(1_700_000_000_000L, NewFeed.millis(1_700_000_000L, now))
        assertEquals(now - 5, NewFeed.millis(now - 5, now))
        assertEquals(0L, NewFeed.millis(s + 10 * day, now))
        assertEquals(0L, NewFeed.millis(42, now))
        assertTrue(NewFeed.POLL_MS <= 15 * 60_000L)
        assertEquals(12 * 3_600_000L, NewFeed.REBUILD_MS)
    }
}
