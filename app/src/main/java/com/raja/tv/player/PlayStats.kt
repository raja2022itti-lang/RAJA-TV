package com.raja.tv.player

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import com.raja.tv.BuildConfig
import com.raja.tv.data.Panel
import kotlinx.coroutines.delay
import org.json.JSONObject

/**
 * How playback goes on this device, for the connection quality in RAJA Panel: stalls after playing had started
 * (and how long), buffer ahead, picture height, estimated speed, dropped frames, minutes watched.
 * Sent every 5 minutes while watching (and once at start, so the panel knows the device).
 */
@OptIn(UnstableApi::class)
object PlayStats {
    private val lock = Any()
    private var minutesMs = 0L
    private var stalls = 0
    private var stallMs = 0L
    private var dropped = 0
    private var bufferSum = 0.0
    private var bufferCount = 0
    private var height: Int? = null
    private var kbps: Int? = null
    @Volatile private var watching = ""

    /** Collects from [player] while it is on screen; [title] names what is playing (channel or episode). */
    @Composable
    fun Track(player: ExoPlayer, title: () -> String) {
        val name = rememberUpdatedState(title)
        DisposableEffect(player) {
            var readyOnce = false
            var stallAt = 0L
            var playingAt = if (player.isPlaying) SystemClock.elapsedRealtime() else 0L
            val listener = object : AnalyticsListener {
                override fun onPlaybackStateChanged(eventTime: AnalyticsListener.EventTime, state: Int) {
                    val now = SystemClock.elapsedRealtime()
                    when (state) {
                        Player.STATE_BUFFERING -> if (readyOnce && stallAt == 0L) stallAt = now
                        Player.STATE_READY -> {
                            if (stallAt > 0L) synchronized(lock) {
                                stalls++
                                stallMs += now - stallAt
                            }
                            stallAt = 0L
                            readyOnce = true
                        }
                        else -> stallAt = 0L
                    }
                }

                // A new channel or episode: its first loading is not a stall.
                override fun onMediaItemTransition(eventTime: AnalyticsListener.EventTime, mediaItem: MediaItem?, reason: Int) {
                    readyOnce = false
                    stallAt = 0L
                }

                override fun onIsPlayingChanged(eventTime: AnalyticsListener.EventTime, isPlaying: Boolean) {
                    val now = SystemClock.elapsedRealtime()
                    if (isPlaying) {
                        playingAt = now
                        watching = runCatching { name.value() }.getOrDefault("")
                    } else if (playingAt > 0L) {
                        synchronized(lock) { minutesMs += now - playingAt }
                        playingAt = 0L
                    }
                }

                override fun onDroppedVideoFrames(eventTime: AnalyticsListener.EventTime, droppedFrames: Int, elapsedMs: Long) {
                    synchronized(lock) { dropped += droppedFrames }
                }

                override fun onBandwidthEstimate(
                    eventTime: AnalyticsListener.EventTime, totalLoadTimeMs: Int, totalBytesLoaded: Long, bitrateEstimate: Long
                ) {
                    if (bitrateEstimate > 0) kbps = (bitrateEstimate / 1000).toInt()
                }
            }
            player.addAnalyticsListener(listener)
            onDispose {
                player.removeAnalyticsListener(listener)
                if (playingAt > 0L) synchronized(lock) { minutesMs += SystemClock.elapsedRealtime() - playingAt }
            }
        }
        // Every 10 s while on screen: how much is stored ahead, and the picture height.
        LaunchedEffect(player) {
            while (true) {
                delay(10_000)
                if (player.isPlaying) synchronized(lock) {
                    bufferSum += player.totalBufferedDuration / 1000.0
                    bufferCount++
                    player.videoFormat?.height?.takeIf { it > 0 }?.let { height = it }
                }
            }
        }
    }

    /** Takes what was gathered since the last report (and starts a new one). */
    private fun take(): JSONObject = synchronized(lock) {
        val o = JSONObject()
            .put("minutes", minutesMs / 60_000.0)
            .put("stalls", stalls)
            .put("stall_s", stallMs / 1000.0)
            .put("dropped", dropped)
            .put("watching", watching)
        if (bufferCount > 0) o.put("buffer", bufferSum / bufferCount)
        height?.let { o.put("height", it) }
        kbps?.let { o.put("kbps", it) }
        minutesMs = 0; stalls = 0; stallMs = 0; dropped = 0; bufferSum = 0.0; bufferCount = 0
        o
    }

    @SuppressLint("HardwareIds")
    private fun deviceId(context: Context): String =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"

    private fun model(): String {
        val brand = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
        val m = Build.MODEL.orEmpty()
        return if (m.startsWith(brand, ignoreCase = true)) m else "$brand $m".trim()
    }

    /** Runs for the whole app: one report at start, then every 5 minutes when something was watched. */
    suspend fun run(context: Context) {
        var first = true
        while (true) {
            if (!first) delay(5 * 60_000L)
            val stats = take()
            if (first || stats.optDouble("minutes") > 0.05) {
                runCatching {
                    Panel.heartbeat(deviceId(context), model(), BuildConfig.VERSION_NAME, stats)
                }
            }
            first = false
        }
    }
}
