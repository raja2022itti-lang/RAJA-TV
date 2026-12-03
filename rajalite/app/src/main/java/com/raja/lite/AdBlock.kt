package com.raja.lite

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.Executors

/**
 * Ad blocker for the whole TV: a local VPN that carries only the TV's name lookups (DNS) and asks AdGuard DNS, which
 * answers nothing for ad and tracking servers. Pictures and video never pass through it, so it costs almost nothing.
 * Ads served from the same servers as the video (YouTube's) can't be told apart by any DNS blocker.
 */
class AdBlockService : VpnService() {
    private var tun: ParcelFileDescriptor? = null
    @Volatile private var on = false
    private var reader: Thread? = null
    private val pool = Executors.newFixedThreadPool(24)
    // answers kept for 5 minutes: most lookups are repeats (the same image and video servers), served instantly
    private val cache = object : java.util.LinkedHashMap<String, Pair<Long, ByteArray>>(512, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Pair<Long, ByteArray>>?) = size > 1500
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) { shutdown(); stopSelf(); return START_NOT_STICKY }
        if (on) return START_STICKY
        try {
            tun = Builder()
                .setSession("RAJA OS Lite – حاجب الإعلانات")
                .addAddress(LOCAL, 32)
                .addDnsServer(FAKE_DNS)
                .addRoute(FAKE_DNS, 32)          // only the DNS questions enter the tunnel
                .setBlocking(true)
                .establish()
        } catch (e: Exception) { tun = null }
        val fd = tun ?: run { stopSelf(); return START_NOT_STICKY }
        on = true; running = true
        reader = Thread({ loop(fd) }, "adblock").apply { start() }
        return START_STICKY
    }

    private fun loop(fd: ParcelFileDescriptor) {
        val input = FileInputStream(fd.fileDescriptor)
        val output = FileOutputStream(fd.fileDescriptor)
        val buf = ByteArray(32767)
        while (on) {
            val n = try { input.read(buf) } catch (e: Exception) { break }
            if (n <= 28) continue
            val pkt = buf.copyOf(n)
            if ((pkt[0].toInt() shr 4) != 4 || pkt[9].toInt() != 17) continue     // IPv4 + UDP only
            val ihl = (pkt[0].toInt() and 0x0F) * 4
            val dport = ((pkt[ihl + 2].toInt() and 0xFF) shl 8) or (pkt[ihl + 3].toInt() and 0xFF)
            if (dport != 53) continue
            pool.execute { answer(pkt, ihl, output) }
        }
    }

    private fun answer(q: ByteArray, ihl: Int, out: FileOutputStream) {
        val udpLen = ((q[ihl + 4].toInt() and 0xFF) shl 8) or (q[ihl + 5].toInt() and 0xFF)
        val payload = q.copyOfRange(ihl + 8, (ihl + udpLen).coerceAtMost(q.size))
        var reply = ByteArray(4096)
        var got = 0
        val key = if (payload.size > 12) android.util.Base64.encodeToString(payload, 12, payload.size - 12, android.util.Base64.NO_WRAP) else ""
        val hit = synchronized(cache) { cache[key] }?.takeIf { it.first > System.currentTimeMillis() }?.second
        if (hit != null) {
            reply = hit.copyOf(); got = reply.size
            reply[0] = payload[0]; reply[1] = payload[1]       // this question's id
        } else for (server in UPSTREAM) {
            try {
                DatagramSocket().use { s ->
                    protect(s); s.soTimeout = 1500
                    s.send(DatagramPacket(payload, payload.size, InetAddress.getByName(server), 53))
                    val p = DatagramPacket(reply, reply.size); s.receive(p); got = p.length
                }
                if (got > 0) break
            } catch (_: Exception) {}
        }
        if (got <= 0) return
        if (hit == null && key.isNotEmpty()) synchronized(cache) { cache[key] = (System.currentTimeMillis() + 300_000L) to reply.copyOf(got) }
        // the answer back to the asking app: swap the addresses and ports
        val total = 20 + 8 + got
        val r = ByteArray(total)
        r[0] = 0x45; r[2] = (total shr 8).toByte(); r[3] = total.toByte()
        r[6] = 0x40; r[8] = 64; r[9] = 17
        System.arraycopy(q, 16, r, 12, 4)       // from: the address that was asked
        System.arraycopy(q, 12, r, 16, 4)       // to: the app
        var sum = 0
        for (i in 0 until 20 step 2) sum += ((r[i].toInt() and 0xFF) shl 8) or (r[i + 1].toInt() and 0xFF)
        while (sum shr 16 != 0) sum = (sum and 0xFFFF) + (sum shr 16)
        val ck = sum.inv() and 0xFFFF
        r[10] = (ck shr 8).toByte(); r[11] = ck.toByte()
        r[20] = q[ihl + 2]; r[21] = q[ihl + 3]  // source port 53
        r[22] = q[ihl]; r[23] = q[ihl + 1]      // the app's port
        val ul = 8 + got
        r[24] = (ul shr 8).toByte(); r[25] = ul.toByte()   // UDP checksum 0 (allowed on IPv4)
        System.arraycopy(reply, 0, r, 28, got)
        synchronized(out) { try { out.write(r) } catch (_: Exception) {} }
    }

    private fun shutdown() {
        on = false; running = false
        try { tun?.close() } catch (_: Exception) {}
        tun = null
    }

    override fun onRevoke() { shutdown(); Prefs.setAdBlock(this, false); super.onRevoke() }
    override fun onDestroy() { shutdown(); pool.shutdownNow(); super.onDestroy() }

    companion object {
        const val STOP = "com.raja.lite.ADBLOCK_STOP"
        private const val LOCAL = "10.111.222.1"
        private const val FAKE_DNS = "10.111.222.2"
        private val UPSTREAM = listOf("94.140.14.14", "94.140.15.15")   // AdGuard DNS (blocks ads and trackers)
        @Volatile var running = false

        /** Starts it if the user turned it on and Android's VPN permission was given once. */
        fun startIfOn(c: Context) {
            if (!Prefs.adBlock(c) || running || VpnService.prepare(c) != null) return
            try { c.startService(Intent(c, AdBlockService::class.java)) } catch (_: Exception) {}
        }
        fun stop(c: Context) { try { c.startService(Intent(c, AdBlockService::class.java).setAction(STOP)) } catch (_: Exception) {} }
    }
}
