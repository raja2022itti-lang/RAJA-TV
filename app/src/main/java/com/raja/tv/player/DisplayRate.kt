package com.raja.tv.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.video.VideoFrameMetadataListener
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Smooth motion: the TV's refresh rate follows the video (a 25 or 50 fps channel shows at 50 Hz, a film at 24 Hz),
 * as Kodi and Netflix do. At the TV's usual 60 Hz, 25 fps video shows some frames longer than others: the picture
 * judders when the camera follows the ball. Switches only when needed (the screen blanks a moment while it does).
 */
object DisplayRate {
    class Mode(val id: Int, val width: Int, val height: Int, val hz: Float)

    /** The usual video rates: a measured rate is taken as the nearest one. */
    private val RATES = floatArrayOf(23.976f, 24f, 25f, 29.97f, 30f, 50f, 59.94f, 60f)

    fun snap(fps: Float): Float? {
        if (fps <= 0f) return null
        val best = RATES.minBy { abs(it - fps) }
        return best.takeIf { abs(it - fps) < 0.5f }
    }

    /** Shows [fps] evenly: the refresh is a whole multiple of it. */
    fun fits(hz: Float, fps: Float): Boolean {
        val k = (hz / fps).roundToInt()
        return k in 1..5 && abs(hz - fps * k) < 0.005f * fps * k
    }

    /**
     * The mode to switch to for [fps], or null to stay ([current] already fits, or nothing fits).
     * Same resolution as now; a refresh near 50/60 Hz is preferred over a low one (25 Hz flickers the menus).
     */
    fun pick(fps: Float, current: Mode, modes: List<Mode>): Mode? {
        if (fits(current.hz, fps)) return null
        val ok = modes.filter { it.width == current.width && it.height == current.height && fits(it.hz, fps) }
        val err = { m: Mode -> abs(m.hz - fps * (m.hz / fps).roundToInt()) }
        return ok.filter { it.hz >= 47f }.minWithOrNull(compareBy<Mode>({ err(it) }, { it.hz }))
            ?: ok.minWithOrNull(compareBy<Mode>({ err(it) }, { -it.hz }))
    }

    /** Measures the video's frame rate from the frames' own times (live TS streams rarely state it). */
    @OptIn(UnstableApi::class)
    private class Meter(private val onRate: (Float) -> Unit) : VideoFrameMetadataListener {
        private val times = ArrayList<Long>(64)
        private var done = false
        private val main = Handler(Looper.getMainLooper())

        fun restart() {
            synchronized(times) { times.clear(); done = false }
        }

        override fun onVideoFrameAboutToBeRendered(
            presentationTimeUs: Long, releaseTimeNs: Long, format: androidx.media3.common.Format, mediaFormat: android.media.MediaFormat?
        ) {
            var rate = 0f
            synchronized(times) {
                if (done) return
                // A stated rate is trusted; otherwise 48 frames are measured.
                if (format.frameRate > 0f) {
                    rate = format.frameRate
                } else {
                    times.add(presentationTimeUs)
                    if (times.size < 48) return
                    val gaps = times.zipWithNext { a, b -> b - a }.filter { it in 1..200_000 }.sorted()
                    if (gaps.size < 20) { times.clear(); return }
                    rate = 1_000_000f / gaps[gaps.size / 2]
                }
                done = true
            }
            main.post { onRate(rate) }
        }
    }

    private tailrec fun Context.activity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.activity()
        else -> null
    }

    private fun apply(activity: Activity, fps: Float) {
        @Suppress("DEPRECATION")
        val display: Display = (if (Build.VERSION.SDK_INT >= 30) activity.display else activity.windowManager.defaultDisplay) ?: return
        val now = display.mode
        val current = Mode(now.modeId, now.physicalWidth, now.physicalHeight, now.refreshRate)
        val modes = display.supportedModes.map { Mode(it.modeId, it.physicalWidth, it.physicalHeight, it.refreshRate) }
        val to = pick(fps, current, modes) ?: return
        val w = activity.window ?: return
        w.attributes = w.attributes.apply { preferredDisplayModeId = to.id }
    }

    /** While [player] plays full screen, the TV's refresh follows its video. */
    @OptIn(UnstableApi::class)
    @Composable
    fun Follow(player: ExoPlayer) {
        val context = LocalContext.current
        DisposableEffect(player) {
            val activity = context.activity()
            val meter = Meter { fps -> snap(fps)?.let { f -> activity?.let { runCatching { apply(it, f) } } } }
            val listener = object : androidx.media3.common.Player.Listener {
                // A new channel or episode: measure again.
                override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) = meter.restart()
                override fun onTracksChanged(tracks: androidx.media3.common.Tracks) = meter.restart()
            }
            player.setVideoFrameMetadataListener(meter)
            player.addListener(listener)
            onDispose {
                // The mode stays (back to the channel list would blank the screen again); Android drops it when the app leaves.
                player.clearVideoFrameMetadataListener(meter)
                player.removeListener(listener)
            }
        }
    }
}
