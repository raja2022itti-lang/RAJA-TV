package com.raja.tv.data

import android.content.SharedPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** Neither RAJA Panel nor the subscription's server gave a usable answer, after a second try. */
class Unreached(val panel: Boolean, message: String) : IOException(message)

/**
 * The addresses behind names. The device's own DNS (the router's) is asked first; when it does not know a name,
 * or a sign-in failed at the address it gave, a public DNS is asked over HTTPS. Some routers and boxes answer
 * for the well-known apps and fail for the rest.
 */
object Names : Dns {
    private const val KEY = "public_dns_hosts"
    private var sp: SharedPreferences? = null

    /** Hosts whose address from the device's DNS did not work: the public one goes first (kept between runs). */
    private val direct: MutableSet<String> = Collections.newSetFromMap(ConcurrentHashMap())
    private val known = ConcurrentHashMap<String, Pair<Long, List<InetAddress>>>()

    // Replaced in tests.
    internal var system: Dns = Dns.SYSTEM
    internal var remote: (String) -> List<InetAddress> = ::askPublic
    internal var pause = 1500L

    fun init(prefs: SharedPreferences) {
        sp = prefs
        direct.addAll(prefs.getStringSet(KEY, null).orEmpty())
    }

    override fun lookup(hostname: String): List<InetAddress> {
        if (hostname in direct) fromPublic(hostname)?.let { return it }
        return try {
            system.lookup(hostname)
        } catch (e: UnknownHostException) {
            fromPublic(hostname) ?: throw e
        }
    }

    private fun fromPublic(host: String): List<InetAddress>? {
        if ('.' !in host || host.all { it == '.' || it.isDigit() }) return null
        val now = System.currentTimeMillis()
        known[host]?.let { (at, list) -> if (now - at in 0 until 10 * 60_000L) return list }
        val list = try {
            remote(host)
        } catch (e: Exception) {
            emptyList()
        }
        if (list.isEmpty()) return null
        known[host] = now to list
        return list
    }

    /** Whether the public DNS gives this host quite another address: it is then used from here on. */
    private fun switch(host: String): Boolean {
        if (host in direct) return false
        val other = fromPublic(host) ?: return false
        val own = try {
            system.lookup(host)
        } catch (e: UnknownHostException) {
            return false // already asked of the public one
        }
        if (own.any { it in other }) return false
        direct.add(host)
        return true
    }

    private fun keep() {
        sp?.edit()?.putStringSet(KEY, HashSet(direct))?.apply()
    }

    /**
     * Runs [block] (it talks to [url]), and once more when it fails: at the public DNS's address if that is another
     * one, else after a short wait. A clear refusal (wrong details, stopped) is final at once.
     */
    suspend fun <T> twice(http: OkHttpClient, url: String, isPanel: Boolean, block: suspend () -> T): T {
        fun final(e: Exception) = e is CancellationException || e is PanelDenied || e is PanelTemporary
        try {
            return block()
        } catch (e: Exception) {
            if (final(e)) throw e
        }
        val host = url.toHttpUrlOrNull()?.host.orEmpty()
        val switched = switch(host)
        // A connection kept open would go to the old address again.
        http.connectionPool.evictAll()
        if (!switched) delay(pause)
        try {
            return block().also { if (switched) keep() }
        } catch (e: Exception) {
            if (switched && !(e is PanelDenied || e is PanelTemporary)) direct.remove(host)
            if (final(e)) throw e
            throw Unreached(isPanel, e.message.orEmpty())
        }
    }

    private val plain by lazy {
        OkHttpClient.Builder().connectTimeout(4, TimeUnit.SECONDS).readTimeout(4, TimeUnit.SECONDS).callTimeout(6, TimeUnit.SECONDS).build()
    }

    /** Cloudflare's, then Google's, both by number: no name is needed to reach them. */
    internal fun askPublic(host: String): List<InetAddress> {
        for (service in listOf("https://1.1.1.1/dns-query", "https://8.8.8.8/resolve")) {
            try {
                val req = Request.Builder().url("$service?name=$host&type=A").header("Accept", "application/dns-json").build()
                val text = plain.newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.string().orEmpty() else "" }
                val list = addresses(host, text)
                if (list.isNotEmpty()) return list
            } catch (e: Exception) {
                // The next one.
            }
        }
        return emptyList()
    }

    /** The IPv4 addresses in a DNS answer (JSON); other records (aliases) are left out. */
    internal fun addresses(host: String, json: String): List<InetAddress> {
        val a = runCatching { JSONObject(json).optJSONArray("Answer") }.getOrNull() ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i)?.takeIf { it.optInt("type") == 1 } ?: return@mapNotNull null
            val p = o.optString("data").split('.').mapNotNull { it.toIntOrNull()?.takeIf { n -> n in 0..255 } }
            if (p.size != 4) null else InetAddress.getByAddress(host, ByteArray(4) { p[it].toByte() })
        }
    }

    internal fun forget() {
        direct.clear()
        known.clear()
    }
}
