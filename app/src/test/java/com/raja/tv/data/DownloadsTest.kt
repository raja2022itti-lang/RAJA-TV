package com.raja.tv.data

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.concurrent.TimeUnit

/** Downloading for watching without internet: whole files, going on after a cut, refusing what is not a file. */
class DownloadsTest {
    private val server = MockWebServer()
    private val video = ByteArray(3_000_000) { (it % 251).toByte() }
    private var cutAt = -1
    private val http = OkHttpClient.Builder().readTimeout(5, TimeUnit.SECONDS).build()
    private lateinit var base: String
    private val tmp = File(System.getProperty("java.io.tmpdir"), "dl-test-" + System.nanoTime()).apply { mkdirs() }

    @Before fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/movie/u/p/1.mp4" -> {
                    val from = request.getHeader("Range")?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0
                    val end = if (cutAt in (from + 1) until video.size) cutAt.also { cutAt = -1 } else video.size
                    MockResponse().setResponseCode(if (from > 0) 206 else 200)
                        .setHeader("Content-Type", "video/mp4")
                        .setBody(Buffer().write(video, from, end - from))
                        // Cut: the length promised is the whole rest, the bytes sent stop early.
                        .setHeader("Content-Length", video.size - from)
                        .apply { if (end < video.size) socketPolicy = SocketPolicy.DISCONNECT_AT_END }
                }
                "/movie/u/p/page.mp4" -> MockResponse().setHeader("Content-Type", "text/html").setBody("<html>blocked</html>")
                "/movie/u/p/denied.mp4" -> MockResponse().setResponseCode(403)
                else -> MockResponse().setResponseCode(404)
            }
        }
        server.start()
        base = server.url("/").toString().trimEnd('/')
    }

    @After fun stop() {
        server.shutdown()
        tmp.deleteRecursively()
    }

    private fun get(path: String, file: File, free: Long = Long.MAX_VALUE / 2) =
        runBlocking { Downloads.fetch(http, base + path, file, { free }) { _, _ -> } }

    @Test fun aWholeFilm() {
        val f = File(tmp, "film.video")
        assertEquals(Downloads.Why.NONE, get("/movie/u/p/1.mp4", f))
        assertArrayEquals(video, f.readBytes())
    }

    @Test fun goesOnAfterTheConnectionIsCut() {
        val f = File(tmp, "cut.video")
        cutAt = 1_200_000
        val first = get("/movie/u/p/1.mp4", f)
        assertEquals(Downloads.Why.NETWORK, first)
        assertTrue(f.length() in 1..2_999_999)
        // Again: only the rest is asked for (Range), and the file comes out whole.
        assertEquals(Downloads.Why.NONE, get("/movie/u/p/1.mp4", f))
        assertArrayEquals(video, f.readBytes())
    }

    @Test fun notAFileOrRefusedOrStreamOrNoRoom() {
        assertEquals(Downloads.Why.NOT_A_FILE, get("/movie/u/p/page.mp4", File(tmp, "a")))
        assertEquals(Downloads.Why.REFUSED, get("/movie/u/p/denied.mp4", File(tmp, "b")))
        assertEquals(Downloads.Why.STREAM_ONLY, runBlocking { Downloads.fetch(http, "$base/x/index.m3u8", File(tmp, "c"), { Long.MAX_VALUE }) { _, _ -> } })
        assertEquals(Downloads.Why.STREAM_ONLY, runBlocking { Downloads.fetch(http, "$base/live/u/p/5.ts", File(tmp, "d"), { Long.MAX_VALUE }) { _, _ -> } })
        assertEquals(Downloads.Why.NO_SPACE, get("/movie/u/p/1.mp4", File(tmp, "e"), free = 1_000_000))
    }

    @Test fun keptAndOrdered() {
        val list = listOf(
            Downloads.Item("ep:3", "", null, "u3", "s1", "Zed", 2, 1, Downloads.State.DONE, 10, 10),
            Downloads.Item("movie:1", "Film", null, "u1", added = 5),
            Downloads.Item("ep:2", "", null, "u2", "s1", "Zed", 1, 2, Downloads.State.PAUSED, 4, 10),
            Downloads.Item("ep:1", "", null, "u0", "s1", "Zed", 1, 1, Downloads.State.FAILED, why = Downloads.Why.REFUSED),
        )
        val back = Downloads.fromJson(Downloads.toJson(list))
        assertEquals(list, back)
        assertEquals(listOf("movie:1", "ep:1", "ep:2", "ep:3"), Downloads.ordered(back).map { it.key })
    }
}
