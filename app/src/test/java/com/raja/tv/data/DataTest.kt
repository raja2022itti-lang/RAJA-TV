package com.raja.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringWriter

class DataTest {

    private val playlist = """
        #EXTM3U url-tvg="http://guide.example/epg.xml.gz"
        #EXTINF:-1 tvg-id="news.sa" tvg-logo="http://logo/news.png" group-title="أخبار",قناة الأخبار, الرياض
        http://srv.example:8080/live/u/p/101.ts
        #EXTINF:-1 tvg-id="sport1" group-title="رياضة",Sport 1 HD
        http://srv.example:8080/u/p/102
        #EXTINF:-1 tvg-logo="http://img/film.jpg" group-title="أفلام عربية",فيلم جميل
        http://srv.example:8080/movie/u/p/5001.mp4
        #EXTINF:-1 group-title="مسلسلات",My Show S01 E02
        http://srv.example:8080/series/u/p/7002.mkv
        #EXTINF:-1 group-title="مسلسلات",My Show S01 E01
        http://srv.example:8080/series/u/p/7001.mkv
        #EXTINF:-1,Plain film
        http://cdn.example/files/plain.mkv
    """.trimIndent()

    @Test
    fun readsAnM3uList() {
        val c = M3u.parse(playlist.reader().buffered())
        assertEquals("http://guide.example/epg.xml.gz", c.guideUrl)
        assertEquals(2, c.channels.size)
        val news = c.channels[0]
        assertEquals("قناة الأخبار, الرياض", news.name)
        assertEquals("news.sa", news.epgId)
        assertEquals("http://logo/news.png", news.logo)
        assertEquals("أخبار", c.liveCats.first { it.id == news.categoryId }.name)
        assertEquals(2, c.movies.size)
        assertEquals("بدون فئة", c.movieCats.first { it.id == c.movies[1].categoryId }.name)
        assertEquals(1, c.shows.size)
        val show = c.shows[0]
        assertEquals("My Show", show.name)
        val eps = c.m3uEpisodes[show.id]!!
        assertEquals(listOf(1, 2), eps.map { it.number })
        assertTrue(eps[0].url.endsWith("7001.mkv"))
    }

    @Test
    fun tellsKindsApart() {
        assertEquals(M3u.Kind.LIVE, M3u.kindOf("http://a/live/u/p/1.ts"))
        assertEquals(M3u.Kind.LIVE, M3u.kindOf("http://a/live/u/p/1.m3u8"))
        assertEquals(M3u.Kind.MOVIE, M3u.kindOf("http://a/movie/u/p/1.mkv"))
        assertEquals(M3u.Kind.EPISODE, M3u.kindOf("http://a/series/u/p/1.mp4?token=x"))
        assertEquals(M3u.Kind.MOVIE, M3u.kindOf("http://a/vod/film.MP4"))
    }

    @Test
    fun takesUserAndPasswordFromAPastedLink() {
        val a = Account.xtream("http://srv.example:8080/get.php?username=ali&password=s%40cret&type=m3u_plus", "", "")
        assertEquals("http://srv.example:8080", a.server)
        assertEquals("ali", a.user)
        assertEquals("s@cret", a.pass)
        val b = Account.xtream("srv.example:8080/", " me ", " pw ")
        assertEquals("http://srv.example:8080", b.server)
        assertEquals("me", b.user)
        assertEquals("pw", b.pass)
    }

    @Test
    fun readsGuideTimes() {
        // 2024-11-07 18:00:00 +0300 = 15:00:00 UTC
        assertEquals(1730991600000L, Guide.time("20241107180000 +0300"))
        assertEquals(1731002400000L, Guide.time("20241107180000 +0000"))
        assertEquals(1731002400000L, Guide.time("20241107180000"))
        assertEquals(0L, Guide.time("junk"))
        assertEquals(0L, Guide.time(null))
    }

    @Test
    fun findsNowAndNext() {
        val list = listOf(
            Programme("c", 0, 100, "A", null),
            Programme("c", 100, 200, "B", null),
            Programme("c", 200, 300, "C", null)
        )
        val (now, next) = Guide.nowAndNext(list, 150)
        assertEquals("B", now?.title)
        assertEquals("C", next?.title)
        val (none, first) = Guide.nowAndNext(list, -5)
        assertNull(none)
        assertEquals("A", first?.title)
    }

    @Test
    fun catalogSurvivesTheCache() {
        val c = M3u.parse(playlist.reader().buffered())
        val w = StringWriter()
        Cache.writeCatalog(c, w)
        val back = Cache.readCatalog(w.toString().reader().buffered())
        assertNotNull(back)
        assertEquals(c.channels, back!!.channels)
        assertEquals(c.movies, back.movies)
        assertEquals(c.shows.map { it.name }, back.shows.map { it.name })
        assertEquals(c.m3uEpisodes.values.flatten().map { it.url }, back.m3uEpisodes.values.flatten().map { it.url })
        assertEquals(c.guideUrl, back.guideUrl)
        assertNull(Cache.readCatalog("old-format\n".reader().buffered()))
    }

    @Test
    fun guideSurvivesTheCache() {
        val g = mapOf("ch" to listOf(Programme("ch", 1, 2, "News\tat one", "Line\nbreak")))
        val w = StringWriter()
        Cache.writeGuide(g, w)
        val back = Cache.readGuide(w.toString().reader().buffered())
        assertEquals("News at one", back["ch"]!![0].title)
        assertEquals("Line break", back["ch"]!![0].desc)
    }

    @Test
    fun spotsAdultCategories() {
        assertTrue(isAdult("XXX Adults"))
        assertTrue(isAdult("قنوات للكبار"))
        assertFalse(isAdult("أطفال"))
    }
}
