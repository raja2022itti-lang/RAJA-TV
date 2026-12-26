package com.raja.tv.player

import android.content.Context
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.ExoPlayer
import com.raja.tv.BuildConfig
import com.raja.tv.data.Account
import com.raja.tv.data.Channel
import com.raja.tv.data.GuideKey
import com.raja.tv.data.MatchFinder
import com.raja.tv.data.Panel
import com.raja.tv.data.Repo
import com.raja.tv.data.Xtream
import com.raja.tv.ui.K
import com.raja.tv.ui.txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/** The owner's own build («RAJA TV خاص»): its stream controls. All of it is off in the customers' app. */
object Mine {
    val on: Boolean get() = BuildConfig.MINE
    private val sp by lazy { app.getSharedPreferences("mine", Context.MODE_PRIVATE) }
    private lateinit var app: Context

    fun init(c: Context) {
        app = c.applicationContext
    }

    /** Seconds stored before a channel starts (and before it goes on after a cut). */
    var startSec: Int
        get() = if (on) sp.getInt("start", 8) else 2
        set(v) = sp.edit().putInt("start", v).apply()

    /** Channels asked for in pieces (HLS) instead of one long stream. */
    var pieces: Boolean
        get() = on && sp.getBoolean("hls", false)
        set(v) = sp.edit().putBoolean("hls", v).apply()

    /** The numbers over the picture. */
    var info: Boolean
        get() = on && sp.getBoolean("info", true)
        set(v) = sp.edit().putBoolean("info", v).apply()

    /** The small picture in the channels page (each one opens a connection on the server). */
    var preview: Boolean
        get() = !on || sp.getBoolean("preview", true)
        set(v) = sp.edit().putBoolean("preview", v).apply()

    /** The saved user whose channels take over when this one keeps cutting ("" : none). */
    var backup: String
        get() = if (on) sp.getString("backup", "").orEmpty() else ""
        set(v) = sp.edit().putString("backup", v).apply()

    fun url(u: String) = if (pieces && "/live/" in u && u.endsWith(".ts")) u.removeSuffix(".ts") + ".m3u8" else u
}

/** What really arrives from the server, in bytes. */
@OptIn(UnstableApi::class)
object StreamMeter : TransferListener {
    val bytes = AtomicLong()
    override fun onTransferInitializing(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) {}
    override fun onTransferStart(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) {}
    override fun onBytesTransferred(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean, bytesTransferred: Int) {
        if (isNetwork) bytes.addAndGet(bytesTransferred.toLong())
    }
    override fun onTransferEnd(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) {}
}

/** The same channel on the backup user's server. */
private object Backup {
    private var of = ""
    private var list: List<Channel> = emptyList()
    private var finder: MatchFinder? = null

    suspend fun same(ch: Channel): Channel? = withContext(Dispatchers.IO) {
        val who = Mine.backup
        val saved = Repo.store.accounts.firstOrNull { it.user == who && it.kind != Account.M3U } ?: return@withContext null
        if (saved.user == Repo.store.account?.user) return@withContext null
        if (of != who || list.isEmpty()) {
            val a = if (saved.server.isBlank()) Panel.login(saved.user, saved.pass) else saved
            list = Xtream(Repo.http, a).channels()
            finder = MatchFinder(list)
            of = who
        }
        val key = GuideKey.of(ch.name)
        finder?.find(listOf(ch.name)) ?: list.firstOrNull { key.length >= 3 && GuideKey.of(it.name) == key }
    }
}

/** The line's own speed now, from a place that is not the IPTV server; 0 when it cannot be reached. */
private suspend fun lineMbps(): Double = withContext(Dispatchers.IO) {
    runCatching {
        val http = Repo.http.newBuilder().callTimeout(8, TimeUnit.SECONDS).build()
        val t = SystemClock.elapsedRealtime()
        http.newCall(Request.Builder().url("https://speed.cloudflare.com/__down?bytes=2000000").build()).execute().use { r ->
            if (!r.isSuccessful) return@runCatching 0.0
            val n = r.body?.bytes()?.size ?: 0
            n * 8 / 1000.0 / (SystemClock.elapsedRealtime() - t).coerceAtLeast(1)
        }
    }.getOrDefault(0.0)
}

private fun one(v: Double) = String.format(Locale.US, "%.1f", v)

/**
 * Watches the live picture: counts the cuts, says whether the server or the line is behind one, and moves to the
 * backup user's channel after three cuts in two minutes, or one of twelve seconds.
 */
@Composable
fun MineWatch(player: ExoPlayer, ch: Channel, modifier: Modifier, onSwitch: (String) -> Unit) {
    val channel by rememberUpdatedState(ch)
    val switch by rememberUpdatedState(onSwitch)
    var cuts by remember(ch.id) { mutableIntStateOf(0) }
    var cutAt by remember(ch.id) { mutableLongStateOf(0L) }
    var verdict by remember(ch.id) { mutableStateOf<String?>(null) }
    var moved by remember(ch.id) { mutableStateOf(false) }
    var rate by remember(ch.id) { mutableStateOf(0.0) }
    var ahead by remember(ch.id) { mutableLongStateOf(0L) }
    val times = remember(ch.id) { ArrayList<Long>() }
    DisposableEffect(player, ch.id) {
        var ready = false
        val l = object : Player.Listener {
            // Another stream: its first loading is not a cut.
            override fun onMediaItemTransition(item: androidx.media3.common.MediaItem?, reason: Int) {
                ready = false
                cutAt = 0L
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    ready = true
                    cutAt = 0L
                } else if (state == Player.STATE_BUFFERING && ready && cutAt == 0L) {
                    cutAt = SystemClock.elapsedRealtime()
                    cuts++
                    times.add(cutAt)
                }
            }
        }
        ready = player.playbackState == Player.STATE_READY
        player.addListener(l)
        onDispose { player.removeListener(l) }
    }
    LaunchedEffect(player, ch.id) {
        var last = StreamMeter.bytes.get()
        while (true) {
            delay(2_000)
            val now = StreamMeter.bytes.get()
            rate = (now - last) * 8 / 2_000_000.0
            last = now
            ahead = player.totalBufferedDuration / 1000
        }
    }
    // Why it stopped: the line is tried against another place while the channel is waiting.
    LaunchedEffect(cuts) {
        if (cuts == 0) return@LaunchedEffect
        verdict = "نفحص سبب التقطيع…"
        val line = lineMbps()
        verdict = when {
            line <= 0.0 -> "السبب: النت مقطوع عندك"
            line >= 15 -> "السبب: السيرفر (نتك ${one(line)} ميجا)"
            line >= 6 -> "السبب: غالباً السيرفر (نتك ${one(line)} ميجا)"
            else -> "السبب: النت ضعيف (${one(line)} ميجا)"
        }
    }
    LaunchedEffect(cuts, cutAt) {
        if (cuts == 0 || cutAt == 0L || moved || Mine.backup.isBlank()) return@LaunchedEffect
        val recent = times.count { SystemClock.elapsedRealtime() - it < 120_000 }
        if (recent < 3) delay(12_000)
        val b = runCatching { Backup.same(channel) }.getOrNull()
        if (b != null) {
            moved = true
            switch(b.url)
        } else verdict = "القناة غير موجودة في الاشتراك الاحتياطي"
    }
    if (!Mine.info) return
    val v = player.videoFormat
    Column(modifier.background(Color(0xCC101116), RoundedCornerShape(6.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Num("الجودة", if (v != null && v.height > 0) "${v.height}p" + (v.frameRate.takeIf { it > 0 }?.let { "  ${it.toInt()} إطار" } ?: "") else "…")
        Num("الواصل من السيرفر", "${one(rate)} ميجا")
        Num("المخزّن قدام", "$ahead ثانية")
        Num("التقطيع", "$cuts مرة")
        if (moved) Text("على الاشتراك الاحتياطي", style = txt(13, true, K.Accent))
        verdict?.let { Text(it, style = txt(13, true, K.Accent)) }
    }
}

@Composable
private fun Num(label: String, value: String) {
    Row {
        Text(label, style = txt(13, color = K.Text2), modifier = Modifier.width(128.dp))
        Spacer(Modifier.width(8.dp))
        Text(value, style = txt(13, true))
    }
}
