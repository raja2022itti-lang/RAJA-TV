package com.raja.tv.data

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.TimeUnit

/** Downloading for watching without internet: whole files, going on after a cut, refusing what is not a file. */
class DownloadsTest {
    private lateinit var server: HttpServer
    private val video = ByteArray(3_000_000) { (it % 251).toByte() }
    private var cutAt = -1
    private val http = OkHttpClient.Builder().readTimeout(5, TimeUnit.SECONDS).build()
    private lateinit var base: String
    private val tmp = File(System.getProperty("java.io.tmpdir"), "dl-test-" + System.nanoTime()).apply { mkdirs() }

    @Before fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/movie/u/p/1.mp4") { x ->
            val range = x.requestHeaders.getFirst("Range")
            val from = range?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0
            x.responseHeaders.add("Content-Type", "video/mp4")
            if (from > 0) x.responseHeaders.add("Content-Range", "bytes $from-${video.size - 1}/${video.size}")
            x.sendResponseHeaders(if (from > 0) 206 else 200, (video.size - from).toLong())
            x.responseBody.use { out ->
                val end = if (cutAt in (from + 1) until video.size) cutAt else video.size
                out.write(video, from, end - from)
                out.flush()
                if (end < video.size) { cutAt = -1; x.close(); return@use }
            }
        }
        server.createContext("/movie/u/p/page.mp4") { x ->
            x.responseHeaders.add("Content-Type", "text/html")
            val b = "<html>blocked</html>".toByteArray()
            x.sendResponseHeaders(200, b.size.toLong()); x.responseBody.use { it.write(b) }
        }
        server.createContext("/movie/u/p/denied.mp4") { x -> x.sendResponseHeaders(403, -1); x.close() }
        server.start()
        base = "http://127.0.0.1:${server.address.port}"
    }

    @After fun stop() {
        server.stop(0)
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
