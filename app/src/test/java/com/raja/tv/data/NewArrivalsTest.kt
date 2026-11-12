package com.raja.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** «جديد الأفلام والمسلسلات»: the server's dates only, newest first, the customer's own list. */
class NewArrivalsTest {
    private val now = 1_794_474_000_000L // 2026-11-12
    private val day = 86_400L
    private fun movie(id: String, name: String, added: Long, cat: String = "m1") = Movie(id, name, "p$id", cat, "u$id", null, added)
    private fun show(id: String, name: String, modified: Long, cat: String = "s1") = Show(id, name, "q$id", cat, null, modified, null)
    private fun catalog(movies: List<Movie>, shows: List<Show>) =
        Catalog(emptyList(), emptyList(), emptyList(), movies, emptyList(), shows, loadedAt = now)

    @Test fun newestFirstByTheServersDate() {
        val s = now / 1000
        val c = catalog(
            listOf(movie("1", "Old film (1999)", s - 30 * day), movie("2", "Today's film", s - 3600), movie("3", "No date", 0)),
            listOf(show("9", "Series with a new episode", s - day))
        )
        val r = NewArrivals.latest(c, emptySet(), emptySet(), now)
        assertTrue(r.dated)
        assertEquals(listOf("Today's film", "Series with a new episode", "Old film (1999)"), r.items.map { it.title })
        assertTrue(r.items[1].isShow)
        // A title the server gives no date: left out, never placed by guess.
        assertFalse(r.items.any { it.title == "No date" })
    }

    @Test fun anM3uListHasNoDatesAndNoOrderIsGuessed() {
        val r = NewArrivals.latest(catalog(listOf(movie("1", "A", 0), movie("2", "B", 0)), emptyList()), emptySet(), emptySet(), now)
        assertFalse(r.dated)
        assertTrue(r.items.isEmpty())
    }

    @Test fun hiddenCategoriesAndRepeatsLeftOut() {
        val s = now / 1000
        val c = catalog(
            listOf(movie("1", "Film", s - 10), movie("2", "film ", s - 20, cat = "m2"), movie("3", "Adult", s, cat = "x")),
            emptyList()
        )
        val r = NewArrivals.latest(c, setOf("x"), emptySet(), now)
        assertEquals(listOf("Film"), r.items.map { it.title })
    }

    @Test fun datesInMillisecondsOrNonsense() {
        assertEquals(now - 5000, NewArrivals.millis(now - 5000, now))
        assertEquals(1_700_000_000_000L, NewArrivals.millis(1_700_000_000L, now))
        assertEquals(0L, NewArrivals.millis(now / 1000 + 10 * day, now)) // in the future
        assertEquals(0L, NewArrivals.millis(12345, now))
    }

    @Test fun loadedAgainAfterTwelveHours() {
        assertFalse(NewArrivals.due(now - 11 * 3_600_000L, now))
        assertTrue(NewArrivals.due(now - 12 * 3_600_000L, now))
        assertTrue(NewArrivals.due(now - 3 * 86_400_000L, now)) // the app was closed for days
    }

    @Test fun twoSubscriptionsOnTwoServersSeeTheirOwn() {
        val s = now / 1000
        val a = NewArrivals.latest(catalog(listOf(movie("1", "Only on server A", s)), emptyList()), emptySet(), emptySet(), now)
        val b = NewArrivals.latest(catalog(emptyList(), listOf(show("1", "Only on server B", s))), emptySet(), emptySet(), now)
        assertEquals(listOf("Only on server A"), a.items.map { it.title })
        assertEquals(listOf("Only on server B"), b.items.map { it.title })
    }
}
