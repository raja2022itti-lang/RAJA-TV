package com.raja.tv.data

import kotlinx.coroutines.runBlocking
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.net.InetAddress
import java.net.UnknownHostException

class NamesTest {
    private val http = OkHttpClient.Builder().dns(Names).build()
    private val good = MockWebServer()
    private val wrong = MockWebServer()
    private val ok = """{"user_info":{"auth":1,"status":"Active"}}"""
    private fun ip(s: String) = listOf(InetAddress.getByName(s))
    private fun dns(f: (String) -> List<InetAddress>) = object : Dns { override fun lookup(hostname: String) = f(hostname) }
    private fun verify(port: Int) = runBlocking {
        val a = Account(Account.XTREAM, "http://line.example.com:$port", "u", "p")
        Names.twice(http, a.server, false) { Xtream(http, a).info() }
    }

    @Before fun start() { Names.forget(); Names.pause = 10 }
    @After fun stop() {
        Names.system = Dns.SYSTEM; Names.remote = Names::askPublic; Names.pause = 1500; Names.forget()
        runCatching { good.shutdown() }; runCatching { wrong.shutdown() }
    }

    @Test fun `a name the router does not know is asked of the public DNS`() {
        good.start(InetAddress.getByName("127.0.0.1"), 0)
        good.enqueue(MockResponse().setBody(ok))
        Names.system = dns { throw UnknownHostException(it) }
        Names.remote = { ip("127.0.0.1") }
        assertEquals("Active", verify(good.port).status)
        assertEquals(1, good.requestCount)
    }

    @Test fun `a 404 at the router's address is tried at the public one, and stays there`() {
        good.start(InetAddress.getByName("127.0.0.2"), 0)
        wrong.start(InetAddress.getByName("127.0.0.1"), good.port)
        wrong.enqueue(MockResponse().setResponseCode(404).setBody("no"))
        repeat(2) { good.enqueue(MockResponse().setBody(ok)) }
        Names.system = dns { ip("127.0.0.1") }
        Names.remote = { ip("127.0.0.2") }
        assertEquals("Active", verify(good.port).status)
        assertEquals("Active", verify(good.port).status)
        assertEquals(1, wrong.requestCount)
        assertEquals(2, good.requestCount)
    }

    @Test fun `a server that stumbles once is asked again`() {
        good.start(InetAddress.getByName("127.0.0.1"), 0)
        good.enqueue(MockResponse().setResponseCode(404))
        good.enqueue(MockResponse().setBody(ok))
        Names.system = dns { ip("127.0.0.1") }
        Names.remote = { ip("127.0.0.1") }
        assertEquals("Active", verify(good.port).status)
    }

    @Test fun `a server that keeps refusing is named as the server, with its code`() {
        good.start(InetAddress.getByName("127.0.0.1"), 0)
        repeat(2) { good.enqueue(MockResponse().setResponseCode(404)) }
        Names.system = dns { ip("127.0.0.1") }
        Names.remote = { emptyList() }
        try {
            verify(good.port); fail()
        } catch (e: Unreached) {
            assertEquals("HTTP 404", e.message)
            assertTrue(!e.panel)
        }
    }

    @Test fun `a clear refusal is not asked twice`() = runBlocking {
        var n = 0
        try {
            Names.twice(http, "http://line.example.com", true) { n++; throw PanelDenied("x", "wrong") }
        } catch (e: PanelDenied) {
        }
        assertEquals(1, n)
    }

    @Test fun `only addresses are read from an answer`() {
        val j = """{"Status":0,"Answer":[{"type":5,"data":"b.example."},{"type":1,"data":"203.0.113.7"},{"type":1,"data":"999.1.1.1"}]}"""
        assertEquals(listOf("203.0.113.7"), Names.addresses("a.example", j).map { it.hostAddress })
        assertTrue(Names.addresses("a.example", "<html>").isEmpty())
    }

    /** The real services, asked only by the sign-in check's workflow. */
    @Test fun `the public DNS knows the panel`() {
        assumeTrue(System.getenv("RAJA_NET_TEST") == "1")
        assertTrue(Names.askPublic("raja-tv.ctcnvzw6kj.workers.dev").isNotEmpty())
    }
}
