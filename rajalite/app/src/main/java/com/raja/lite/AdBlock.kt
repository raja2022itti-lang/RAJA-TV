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
 * Ad and tracker blocker for the whole TV. A local VPN that carries only the name lookups (DNS) of all apps and sends
 * them to AdGuard DNS, which answers «not found» for ad and tracking servers. Videos and everything else go straight
 * out as before, untouched. Ads served from the same servers as the content (YouTube's) can't be told apart this way.
 */
class AdBlockVpn : VpnService() {
    private var tun: ParcelFileDescriptor? = null
    private var reader: Thread? = null
    private val pool = Executors.newFixedThreadPool(6)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) { shut(); stopSelf(); return START_NOT_STICKY }
        if (tun == null) open()
        return START_STICKY
    }

    private fun open() {
        val b = Builder().setSession("RAJA OS Lite: حاجب الإعلانات")
            .addAddress(LOCAL, 32)
            .addDnsServer(DNS)
            .addRoute(DNS, 32)          // only the lookups come in here; nothing else is routed
            .setBlocking(true)
        try { b.addDisallowedApplication(packageName) } catch (_: Exception) {}
        tun = try { b.establish() } catch (_: Exception) { null }
        val fd = tun ?: run { stopSelf(); return }
        running = true
        reader = Thread { loop(fd) }.apply { start() }
    }

    private fun loop(fd: ParcelFileDescriptor) {
        val input = FileInputStream(fd.fileDescriptor)
        val output = FileOutputStream(fd.fileDescriptor)
        val buf = ByteArray(32767)
        try {
            while (running) {
                val n = input.read(buf)
                if (n <= 0) continue
                val pkt = buf.copyOf(n)
                if ((pkt[0].toInt() shr 4) != 4 || pkt[9].toInt() != 17) continue     // IPv4 + UDP only
                val ihl = (pkt[0].toInt() and 0x0F) * 4
                val dport = u16(pkt, ihl + 2)
                if (dport != 53) continue
                val query = pkt.copyOfRange(ihl + 8, n)
                pool.execute { answer(pkt, ihl, query, output) }
            }
        } catch (_: Exception) { }
    }

    private fun answer(req: ByteArray, ihl: Int, query: ByteArray, out: FileOutputStream) {
        for (up in UPSTREAM) {
            try {
                DatagramSocket().use { s ->
                    protect(s)
                    s.soTimeout = 3500
                    s.send(DatagramPacket(query, query.size, InetAddress.getByName(up), 53))
                    val rb = ByteArray(4096); val rp = DatagramPacket(rb, rb.size)
                    s.receive(rp)
                    val reply = build(req, ihl, rb.copyOf(rp.length))
                    synchronized(out) { out.write(reply) }
                }
                return
            } catch (_: Exception) { }
        }
    }

    /** The reply packet: addresses and ports swapped, the DNS answer as payload. */
    private fun build(req: ByteArray, ihl: Int, dns: ByteArray): ByteArray {
        val total = 20 + 8 + dns.size
        val p = ByteArray(total)
        p[0] = 0x45; p[6] = 0x40; p[8] = 64; p[9] = 17
        put16(p, 2, total)
        System.arraycopy(req, 16, p, 12, 4)     // from: the DNS address
        System.arraycopy(req, 12, p, 16, 4)     // to: the app
        put16(p, 10, checksum(p, 0, 20))
        put16(p, 20, 53)
        put16(p, 22, u16(req, ihl))
        put16(p, 24, 8 + dns.size)              // UDP checksum 0 = none (allowed on IPv4)
        System.arraycopy(dns, 0, p, 28, dns.size)
        return p
    }

    private fun u16(b: ByteArray, i: Int) = ((b[i].toInt() and 0xFF) shl 8) or (b[i + 1].toInt() and 0xFF)
    private fun put16(b: ByteArray, i: Int, v: Int) { b[i] = (v shr 8).toByte(); b[i + 1] = v.toByte() }
    private fun checksum(b: ByteArray, off: Int, len: Int): Int {
        var sum = 0L; var i = off
        while (i < off + len) { sum += u16(b, i); i += 2 }
        while (sum shr 16 != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun shut() {
        running = false
        try { tun?.close() } catch (_: Exception) {}
        tun = null; reader?.interrupt(); reader = null
    }

    override fun onRevoke() { shut(); Prefs.setAdBlock(this, false); super.onRevoke() }
    override fun onDestroy() { shut(); pool.shutdownNow(); super.onDestroy() }

    companion object {
        const val STOP = "com.raja.lite.STOP_ADBLOCK"
        private const val LOCAL = "10.111.222.1"
        private const val DNS = "10.111.222.2"
        private val UPSTREAM = listOf("94.140.14.14", "94.140.15.15")   // AdGuard DNS (ads and trackers blocked)
        @Volatile var running = false

        /** Starts it if the user turned it on and already allowed the VPN once. */
        fun startIfOn(c: Context) {
            if (Prefs.adBlock(c) && prepare(c) == null && !running)
                try { c.startService(Intent(c, AdBlockVpn::class.java)) } catch (_: Exception) {}
        }
        fun stop(c: Context) { try { c.startService(Intent(c, AdBlockVpn::class.java).setAction(STOP)) } catch (_: Exception) {} }
    }
}
