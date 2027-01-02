@file:OptIn(UnstableApi::class)

package com.raja.tv.player

import android.content.Context
import android.view.KeyEvent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.raja.tv.data.Channel
import com.raja.tv.data.Guide
import com.raja.tv.data.Repo
import com.raja.tv.data.Resume
import com.raja.tv.ui.BrandLogo
import com.raja.tv.ui.K
import com.raja.tv.ui.Lang
import com.raja.tv.ui.S
import com.raja.tv.ui.Logo
import com.raja.tv.ui.tvClick
import com.raja.tv.ui.txt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.CancellationException
import androidx.media3.exoplayer.SeekParameters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What to play: live channels (switching between them), or films / episodes one after another. */
sealed interface Play

data class LivePlay(val channels: List<Channel>, val index: Int) : Play

data class VodItem(val key: String, val title: String, val url: String, val poster: String?, val showId: String? = null)

data class VodPlay(val items: List<VodItem>, val index: Int) : Play

/** What is shown over the picture. CONTROLS is only a display; LIST and TRACKS take the remote. */
private enum class Panel { NONE, CONTROLS, LIST, TRACKS, MIX, SYNC, MATCH }

private val ASPECTS = listOf(
    AspectRatioFrameLayout.RESIZE_MODE_FIT to S.Fit,
    AspectRatioFrameLayout.RESIZE_MODE_ZOOM to S.Zoom,
    AspectRatioFrameLayout.RESIZE_MODE_FILL to S.Stretch,
    AspectRatioFrameLayout.RESIZE_MODE_FIT to S.Boxed
)

/** "Box": the picture at 3/4 of the screen on the app's background, like the channel preview (smaller looks sharper). */
private const val BOXED = 3

private val SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

/**
 * One live player passed from the channel preview to full screen. Subscriptions often allow a single
 * connection: going full screen keeps the same stream instead of opening a second one (which the
 * server would cut). Not taken within a few seconds, it is let go.
 */
object LiveHandoff {
    private var player: ExoPlayer? = null
    private var url: String? = null
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val drop = Runnable { release() }

    /** [pause]: quiet until taken (when nobody takes it, it is let go a few seconds later). */
    fun give(p: ExoPlayer, u: String?, pause: Boolean = false) {
        main.removeCallbacks(drop)
        if (pause) p.playWhenReady = false
        if (player !== p) player?.release()
        player = p
        url = u
        main.postDelayed(drop, 4_000)
    }

    /** The player and the link it is playing, or null. */
    fun take(): Pair<ExoPlayer, String?>? {
        main.removeCallbacks(drop)
        val p = player ?: return null
        val u = url
        player = null
        url = null
        return p to u
    }

    fun release() {
        main.removeCallbacks(drop)
        player?.release()
        player = null
        url = null
    }
}

internal fun buildPlayer(context: Context, live: Boolean, clean: Boolean = false): ExoPlayer {
    // A live stream that stops sending is noticed after 15 s (not 90) and reconnected.
    val http = if (live) Repo.http.newBuilder().readTimeout(15, java.util.concurrent.TimeUnit.SECONDS).build() else Repo.http
    val data = OkHttpDataSource.Factory(http).setUserAgent(Repo.USER_AGENT)
    // Live keeps a bigger store, and after a stall waits for more before playing again, so it cuts less often.
    val load = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            30_000,
            if (live) 90_000 else 120_000,
            if (live) 2_000 else 2_500,
            if (live) 8_000 else 5_000
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()
    // A failed piece is fetched again quietly, several times, before the viewer sees anything.
    val sources = DefaultMediaSourceFactory(androidx.media3.datasource.DefaultDataSource.Factory(context, data))
        .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(if (live) 10 else 6))
    // Starts at a modest quality and climbs as the line allows.
    val meter = DefaultBandwidthMeter.Builder(context).setInitialBitrateEstimate(5_000_000L).build()
    // A second picture at once (the commentary preview): when the device's main video decoder is busy,
    // another one it has is used instead of failing.
    val renderers = androidx.media3.exoplayer.DefaultRenderersFactory(context).setEnableDecoderFallback(true)
    val built = ExoPlayer.Builder(context, renderers)
        .setMediaSourceFactory(sources)
        .setLoadControl(load)
        .setBandwidthMeter(meter)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()
    // Pixel cleaner (experimental): does nothing at all unless the viewer chose a level.
    if (clean) PixelCleaner.prepare(context, built)
    return built
}

internal fun item(url: String): MediaItem = MediaItem.Builder()
    .setUri(url)
    .apply { if (url.contains(".m3u8", ignoreCase = true)) setMimeType(MimeTypes.APPLICATION_M3U8) }
    .build()

private fun time(ms: Long): String {
    if (ms < 0 || ms == C.TIME_UNSET) return "--:--"
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, sec) else String.format(Locale.US, "%02d:%02d", m, sec)
}

/** How far ◀ ▶ jump: further the longer the button is held. */
private fun seekStep(repeat: Int): Long = when {
    repeat < 4 -> 10_000L
    repeat < 12 -> 30_000L
    else -> 60_000L
}

private fun digitOf(code: Int): Int? = when (code) {
    in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> code - KeyEvent.KEYCODE_0
    in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> code - KeyEvent.KEYCODE_NUMPAD_0
    else -> null
}

/** Keys the player answers; their key-up is swallowed too, so nothing else reacts to it. */
private val PLAYER_KEYS = setOf(
    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
    KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_LAST_CHANNEL,
    KeyEvent.KEYCODE_INFO, KeyEvent.KEYCODE_GUIDE, KeyEvent.KEYCODE_MENU,
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE,
    KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
    KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_MEDIA_PREVIOUS
)

@Composable
fun PlayerScreen(play: Play, onExit: () -> Unit) {
    androidx.compose.runtime.key(play is LivePlay) { PlayerScreenInternal(play, onExit) }
}

@Composable
private fun PlayerScreenInternal(play: Play, onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val live = play is LivePlay
    // From the channel preview: the same stream goes on (no second connection to the server).
    val handed = remember { if (live) LiveHandoff.take() else null }
    val player = remember { handed?.first ?: buildPlayer(context, live, clean = true) }
    var adoptedUrl by remember { mutableStateOf(handed?.second) }
    val handedBack = remember { mutableStateOf(false) }
    val channels = (play as? LivePlay)?.channels ?: emptyList()
    var items by remember { mutableStateOf((play as? VodPlay)?.items ?: emptyList()) }
    val playerView = remember { androidx.compose.runtime.mutableStateOf<PlayerView?>(null) }
    var index by remember {
        mutableIntStateOf(
            when (play) {
                is LivePlay -> play.index
                is VodPlay -> play.index
            }
        )
    }
    val count = if (live) channels.size else items.size
    var previous by remember { mutableIntStateOf(-1) }
    var panel by remember { mutableStateOf(if (live) Panel.NONE else Panel.CONTROLS) }
    var panelTick by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var banner by remember { mutableIntStateOf(1) }
    var bannerOn by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    var noteTick by remember { mutableIntStateOf(0) }
    // Commentary from another channel: its sound with this channel's picture, and how far apart they play.
    var mixCh by remember { mutableStateOf<Channel?>(null) }
    var mixOffset by remember { mutableLongStateOf(0L) }
    var mixHold by remember { mutableStateOf<ExoPlayer?>(null) }
    // «مباراة اليوم»: changes when its picture or commentary is chosen again (the stream is opened anew).
    var matchTick by remember { mutableIntStateOf(0) }
    var matchClockOn by remember { mutableStateOf(Repo.store.matchClock) }
    val holdScope = rememberHoldScope()
    var okDown by remember { mutableStateOf(false) }
    var okSwallow by remember { mutableStateOf(false) }
    var aspect by remember { mutableIntStateOf(Repo.store.pictureSize.coerceIn(0, ASPECTS.lastIndex)) }
    var retries by remember { mutableIntStateOf(0) }
    var nextIn by remember { mutableIntStateOf(-1) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(true) }
    // RAJA Safe is VOD-only and opt-in. Once requested, never fall back to unfiltered playback
    // on an unreviewed episode, a server error or a mismatched version.
    var safeRequested by remember { mutableStateOf(false) }
    var safeCover by remember { mutableStateOf(false) }
    var safeReady by remember { mutableStateOf(false) }
    var safeFailure by remember { mutableStateOf<String?>(null) }
    var safeFrame by remember { mutableLongStateOf(0L) }
    var safeManual by remember { mutableStateOf<Long?>(null) }
    var safeResume by remember { mutableStateOf(true) }
    var safeVolume by remember { mutableStateOf(1f) }
    var safeSpeed by remember { mutableStateOf(1f) }
    fun safeActive() = SafePlaybackPolicy.active(live, safeRequested)
    fun safeText(ar: String, en: String) = if (Lang.en) en else ar
    val rootFocus = remember { FocusRequester() }

    // What is on screen: a new value loads a new stream (the episode list growing around it does not).
    val currentKey = if (live) "$index:${channels.getOrNull(index)?.id}" +
        (if (com.raja.tv.ui.MatchChannel.isIt(channels.getOrNull(index))) ":" + Repo.store.matchPicture + ":" + matchTick else "") else items.getOrNull(index)?.key ?: ""
    // For the connection quality in RAJA Panel.
    if (live) {
        // On «مباراة اليوم» the picture is the channel chosen for it.
        val pic = channels.getOrNull(index)?.let { if (com.raja.tv.ui.MatchChannel.isIt(it)) com.raja.tv.ui.MatchChannel.picture() else it }
        CommentaryPlayer(
            player, mixCh,
            offsetMs = { mixOffset },
            onHold = { p, ms -> holdFor(holdScope, p, ms) },
            onReady = { mixHold = it },
            onPictureStarved = {
                // The line cannot play two channels at once: back to the picture's own sound, said plainly.
                if (com.raja.tv.ui.MatchChannel.isIt(channels.getOrNull(index))) Repo.store.matchSound = null
                mixCh = null
                note = S.MixTooMany.t
                noteTick++
            }
        )
        LaunchedEffect(mixCh?.url, pic?.url) {
            mixHold = null
            val m = mixCh
            mixOffset = if (m != null && pic != null) Repo.store.mixOffset(Commentary.pairKey(pic, m)) else 0L
        }
    }
    PlayStats.Track(player) { if (live) channels.getOrNull(index)?.name.orEmpty() else items.getOrNull(index)?.title.orEmpty() }

    fun show(msg: String) {
        note = msg
        noteTick++
    }

    fun refocus() {
        scope.launch {
            delay(60)
            runCatching { rootFocus.requestFocus() }
        }
    }

    fun openPanel(p: Panel) {
        panel = p
        panelTick++
    }

    fun closePanel() {
        panel = Panel.NONE
        refocus()
    }

    fun saveVod() {
        if (live) return
        val entry = items.getOrNull(index) ?: return
        val dur = player.duration
        val pos = player.currentPosition
        if (dur <= 0 || dur == C.TIME_UNSET) return
        if (pos > dur * 0.95) Repo.clearResume(entry.key)
        else if (pos > 10_000) {
            Repo.saveResume(Resume(entry.key, entry.title, entry.poster, entry.url, pos, dur, System.currentTimeMillis(), entry.showId))
        }
    }

    fun blockSafe(message: String) {
        if (!safeActive()) return
        safeCover = true
        safeReady = false
        safeFailure = message
        player.playWhenReady = false
        player.volume = 0f
    }

    fun toggleSafe() {
        if (live) return
        if (safeRequested) {
            safeRequested = false
            safeReady = false
            safeFailure = null
            safeManual = null
            safeCover = false
            player.volume = safeVolume
            player.setPlaybackSpeed(safeSpeed)
            player.setSeekParameters(SeekParameters.DEFAULT)
            player.play()
            show(safeText("المشاهدة الأصلية", "Original playback"))
        } else {
            safeVolume = player.volume
            safeSpeed = player.playbackParameters.speed
            player.setPlaybackSpeed(1f)
            safeCover = true
            safeReady = false
            safeFailure = null
            player.pause()
            player.volume = 0f
            safeRequested = true
        }
    }

    fun safeSeek(target: Long) {
        if (!safeActive()) { player.seekTo(target); return }
        if (!safeReady || safeCover || safeFailure != null) return
        safeResume = player.playWhenReady
        safeCover = true
        player.pause()
        player.volume = 0f
        safeManual = target
    }

    fun switchTo(i: Int) {
        if (count == 0) return
        saveVod()
        val n = ((i % count) + count) % count
        if (live && n != index) {
            previous = index
            // Another match: the commentary goes back to the channel's own.
            mixCh = null
        }
        if (safeActive() && n != index) {
            safeCover = true
            safeReady = false
            safeFailure = null
            safeManual = null
            player.pause()
            player.volume = 0f
        }
        index = n
        nextIn = -1
        bannerOn = true
        banner++
    }

    fun togglePlay() {
        if (safeActive() && (!safeReady || safeCover || safeFailure != null)) return
        if (player.isPlaying) player.pause() else {
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
        playing = player.isPlaying || player.playWhenReady
    }

    fun seekBy(ms: Long) {
        val d = player.duration
        var t = player.currentPosition + ms
        t = if (d > 0 && d != C.TIME_UNSET) t.coerceIn(0L, (d - 1_000L).coerceAtLeast(0L)) else t.coerceAtLeast(0L)
        if (safeActive()) safeSeek(t) else player.seekTo(t)
        if (!safeActive()) position = t
        show(if (ms > 0) S.SeekForward.f(ms / 1000) else S.SeekBack.f(-ms / 1000))
        openPanel(Panel.CONTROLS)
    }

    fun jumpToNumber(text: String) {
        val n = text.toIntOrNull() ?: return
        val i = channels.indexOfFirst { it.num == n }
        if (i >= 0) switchTo(i) else show(S.NoChannelNumber.f(n))
    }

    // A new channel, film or episode.
    LaunchedEffect(currentKey) {
        if (currentKey.isEmpty()) return@LaunchedEffect
        retries = 0
        status = null
        nextIn = -1
        loading = true
        if (live) {
            val ch = channels[index]
            // The clock test channel: one of the customer's own channels plays under the test clock.
            if (com.raja.tv.ui.ClockTestChannel.isIt(ch)) {
                adoptedUrl = null
                val src = com.raja.tv.ui.ClockTestChannel.pick()
                if (src == null) { player.stop(); player.clearMediaItems(); loading = false; return@LaunchedEffect }
                player.setMediaItem(item(com.raja.tv.ui.ClockTestChannel.urlOf(src)))
                player.prepare()
                player.playWhenReady = true
                return@LaunchedEffect
            }
            // «مباراة اليوم»: the chosen channel's picture with the chosen commentary (asked for the first time).
            if (com.raja.tv.ui.MatchChannel.isIt(ch)) {
                adoptedUrl = null
                val pic = com.raja.tv.ui.MatchChannel.picture()
                if (pic == null) {
                    player.stop()
                    player.clearMediaItems()
                    loading = false
                    openPanel(Panel.MATCH)
                    return@LaunchedEffect
                }
                player.setMediaItem(item(pic.url))
                player.prepare()
                player.playWhenReady = true
                mixCh = com.raja.tv.ui.MatchChannel.sound()
                return@LaunchedEffect
            }
            // The app's own schedule channel: nothing to play, its picture is drawn over the video.
            if (com.raja.tv.ui.isAppChannel(ch)) {
                adoptedUrl = null
                player.stop()
                player.clearMediaItems() // nothing comes back on play/pause
                loading = false
                return@LaunchedEffect
            }
            if (adoptedUrl != null && adoptedUrl == ch.url) {
                // Already playing (handed over from the preview).
                adoptedUrl = null
                Repo.store.lastChannel = ch.id
                loading = player.playbackState != Player.STATE_READY
                player.playWhenReady = true
                return@LaunchedEffect
            }
            adoptedUrl = null
            // Quick zapping: only the channel the viewer stops on is opened.
            delay(250)
            Repo.store.lastChannel = ch.id
            player.setMediaItem(item(ch.url))
            player.prepare()
            player.playWhenReady = true
        } else {
            val entry = items[index]
            if (player.currentMediaItem?.localConfiguration?.uri?.toString() == entry.url) return@LaunchedEffect
            player.setMediaItem(item(entry.url))
            val saved = Repo.store.resumeOf(entry.key)
            if (saved != null && saved.positionMs > 30_000 && saved.positionMs < saved.durationMs * 0.95) {
                player.seekTo(saved.positionMs)
                show(S.ResumedAt.f(time(saved.positionMs)))
            }
            player.prepare()
            player.playWhenReady = !safeActive()
            openPanel(Panel.CONTROLS)
        }
    }

    // Only a single stream is used: the map is small and the approved cuts are skipped locally.
    // Start the skip one second early; remain covered and quiet until the new frame is decoded.
    // This is an experimental safety aid, not frame-perfect censorship on all Android devices.
    if (!live) LaunchedEffect(currentKey, safeRequested) {
        if (!safeActive()) return@LaunchedEffect
        val entry = items.getOrNull(index) ?: return@LaunchedEffect
        safeCover = true
        safeReady = false
        safeFailure = null
        safeManual = null
        player.pause()
        player.volume = 0f
        val map = try {
            withTimeoutOrNull(20_000L) { com.raja.tv.data.Panel.safeTimeline(entry.key, entry.url) }
        } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
        if (map == null) {
            blockSafe(safeText("هذه النسخة غير مراجعة أو تعذر تحميل توقيتها. اختر المشاهدة الأصلية من الإعدادات.", "No verified map for this version. Choose original playback in settings."))
            return@LaunchedEffect
        }
        val prepared = withTimeoutOrNull(20_000L) {
            while (player.currentMediaItem?.localConfiguration?.uri?.toString() != entry.url ||
                player.playbackState != Player.STATE_READY || player.duration <= 0) delay(50)
            true
        } == true
        if (safeFailure != null) return@LaunchedEffect
        if (!prepared || !map.matchesDuration(player.duration) || !player.isCurrentMediaItemSeekable) {
            blockSafe(safeText("مدة النسخة أو إمكانية التخطي غير مطابقة. أوقفت المشاهدة النقية.", "Version duration or seekability does not match. Filtered playback stopped."))
            return@LaunchedEffect
        }
        player.setSeekParameters(SeekParameters.EXACT)
        suspend fun jump(target: Long, resume: Boolean): Boolean {
            if (target >= map.durationMs - 100L) {
                // A forbidden tail: end here without ever reopening that tail.
                Repo.clearResume(entry.key)
                if (index + 1 < items.size) switchTo(index + 1) else onExit()
                return false
            }
            safeCover = true
            player.pause()
            player.volume = 0f
            val frame = safeFrame
            player.seekTo(target)
            val fresh = withTimeoutOrNull(7_000L) {
                while (safeFrame <= frame || player.playbackState != Player.STATE_READY ||
                    player.currentPosition < target - 80L) delay(40)
                true
            } == true
            if (!fresh || safeFailure != null || !map.matchesDuration(player.duration) || map.skipTarget(player.currentPosition) != null) {
                blockSafe(safeText("تعذر التحقق من التخطي؛ أوقفت المشاهدة النقية.", "Skip could not be verified. Filtered playback stopped."))
                return false
            }
            safeCover = false
            player.volume = safeVolume
            player.playWhenReady = resume
            return true
        }
        if (map.skipTarget(player.currentPosition) != null) {
            if (!jump(map.allowedTarget(player.currentPosition), true)) return@LaunchedEffect
        } else {
            safeCover = false
            player.volume = safeVolume
            player.play()
        }
        safeReady = true
        show(safeText("مشاهدة نقية تجريبية · " + map.version, "Reviewed filter · " + map.version))
        while (true) {
            if (safeFailure != null) return@LaunchedEffect
            if (player.duration > 0 && !map.matchesDuration(player.duration)) {
                blockSafe(safeText("تغيّرت مدة النسخة؛ أوقفت المشاهدة النقية.", "Duration changed. Filtered playback stopped."))
                return@LaunchedEffect
            }
            val manual = safeManual
            if (manual != null) {
                safeManual = null
                if (!jump(map.allowedTarget(manual), safeResume)) return@LaunchedEffect
            } else {
                val target = map.skipTarget(player.currentPosition)
                if (target != null) {
                    if (!jump(target, player.playWhenReady)) return@LaunchedEffect
                    show(safeText("تم تخطي مشهد", "Scene skipped"))
                }
            }
            delay(50)
        }
    }

    // An episode opened alone (from «تابع المشاهدة»): the rest of its series, for the list and what comes next.
    LaunchedEffect(Unit) {
        val p = play as? VodPlay ?: return@LaunchedEffect
        val only = p.items.singleOrNull() ?: return@LaunchedEffect
        val showId = only.showId ?: return@LaunchedEffect
        if (!only.key.startsWith("ep:")) return@LaunchedEffect
        val show = Repo.catalog.value.shows.firstOrNull { it.id == showId } ?: return@LaunchedEffect
        val eps = runCatching { Repo.episodes(show) }.getOrNull() ?: return@LaunchedEffect
        val list = eps.map { e ->
            VodItem("ep:${e.id}", S.EpisodeTitle.f(show.name, e.season, e.number), e.url, e.image ?: show.poster, show.id)
        }
        val at = list.indexOfFirst { it.key == only.key }
        if (at >= 0) {
            items = list
            index = at
        }
    }

    // A live stream stuck loading for 20 s: reconnected by itself.
    LaunchedEffect(loading, currentKey) {
        if (!live || !loading) return@LaunchedEffect
        delay(20_000)
        if (loading && player.playbackState == Player.STATE_BUFFERING && player.playerError == null) {
            val now = player.currentMediaItem ?: return@LaunchedEffect
            player.stop()
            player.setMediaItem(now)
            player.prepare()
            player.playWhenReady = true
        }
    }

    // Time and progress on screen; where a film stopped, every ten seconds.
    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            delay(500)
            position = player.currentPosition
            duration = player.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: 0L
            buffered = player.bufferedPosition
            playing = player.playWhenReady
            if (++tick % 20 == 0 && player.isPlaying) saveVod()
        }
    }

    LaunchedEffect(Unit) {
        repeat(6) {
            delay(100)
            if (panel != Panel.LIST && panel != Panel.TRACKS) runCatching { rootFocus.requestFocus() }
        }
    }

    LaunchedEffect(panel, panelTick, playing) {
        if (panel == Panel.CONTROLS && playing) {
            delay(5_000)
            panel = Panel.NONE
        }
    }

    LaunchedEffect(banner) {
        if (bannerOn) {
            delay(5_000)
            bannerOn = false
        }
    }

    LaunchedEffect(noteTick) {
        if (note != null) {
            delay(2_000)
            note = null
        }
    }

    // Channel number typed with the remote's digits.
    LaunchedEffect(digits) {
        if (digits.isNotEmpty()) {
            delay(1_500)
            val typed = digits
            digits = ""
            jumpToNumber(typed)
        }
    }

    // The next episode after a countdown.
    LaunchedEffect(nextIn) {
        if (nextIn > 0) {
            delay(1_000)
            nextIn--
        } else if (nextIn == 0) {
            switchTo(index + 1)
        }
    }

    DisposableEffect(Unit) {
        var liveRetry: kotlinx.coroutines.Job? = null
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() { if (safeActive()) safeFrame++ }
            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_BUFFERING -> loading = true
                    Player.STATE_READY -> {
                        // A recovered live stream must not be reopened by an earlier delayed retry.
                        if (live) { liveRetry?.cancel(); liveRetry = null }
                        loading = false
                        status = null
                        retries = 0
                    }
                    Player.STATE_ENDED -> {
                        loading = false
                        if (live) {
                            // A live stream that ended: open it again.
                            player.prepare()
                        } else {
                            items.getOrNull(index)?.let { Repo.clearResume(it.key) }
                            if (index + 1 < items.size) nextIn = 10 else onExit()
                        }
                    }
                    else -> {}
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (safeActive()) {
                    blockSafe(safeText("تعذر تشغيل النسخة المنقاة. جرّب لاحقاً.", "Filtered playback failed. Try again later."))
                    loading = false
                    return
                }
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    liveRetry?.cancel()
                    liveRetry = null
                    // The server removed this part of its live window; the remaining position is unavailable.
                    player.seekToDefaultPosition()
                    player.prepare()
                    return
                }
                retries++
                if (!live && retries > 3) {
                    loading = false
                    status = S.CantPlay.t
                    return
                }
                status = if (live && retries > 3) S.ChannelDown.t else S.Reconnecting.t
                val at = player.currentPosition
                if (live) {
                    // Only retry the same failed stream. A stale retry must not restart recovered
                    // playback or a newly selected channel (which can repeat/skip live seconds).
                    val failedItem = player.currentMediaItem
                    liveRetry?.cancel()
                    liveRetry = scope.launch {
                        delay(minOf(2_000L * retries, 8_000L))
                        if (LiveRecoveryPolicy.shouldRetry(
                                sameItem = failedItem != null && player.currentMediaItem == failedItem,
                                sameError = player.playerError === error,
                                idle = player.playbackState == Player.STATE_IDLE
                            )) {
                            player.prepare()
                            player.playWhenReady = true
                        }
                    }
                } else {
                    scope.launch {
                        delay(if (retries <= 3) 1_500L else 5_000L)
                        if (!safeActive()) {
                            if (at > 0) player.seekTo(at)
                            player.prepare()
                            player.playWhenReady = true
                        }
                    }
                }
            }
        }
        player.addListener(listener)
        PixelCleaner.onTrip = { show(S.CleanTripped.t) }
        PixelCleaner.onUpscaleTrip = { show(S.UpscaleTripped.t) }
        onDispose {
            liveRetry?.cancel()
            PixelCleaner.onTrip = null
            PixelCleaner.onUpscaleTrip = null
            saveVod()
            player.removeListener(listener)
            if (!handedBack.value) player.release()
        }
    }

    // Back from a channel: the stream goes on in the channel preview (no reconnect); the viewer just picks another.
    BackHandler(enabled = live) {
        handedBack.value = true
        LiveHandoff.give(player, channels.getOrNull(index)?.url, pause = true)
        onExit()
    }

    fun backInside() {
        when {
            digits.isNotEmpty() -> digits = ""
            nextIn >= 0 -> {
                nextIn = -1
                openPanel(Panel.CONTROLS)
            }
            else -> closePanel()
        }
    }

    BackHandler(enabled = panel != Panel.NONE || digits.isNotEmpty() || nextIn >= 0) { backInside() }

    fun liveKey(code: Int, repeat: Int): Boolean {
        // On the clock test channel: the numbers fire test events, ◀ ▶ change the channel under the clock.
        if (com.raja.tv.ui.ClockTestChannel.isIt(channels.getOrNull(index))) {
            digitOf(code)?.let { d -> if (repeat == 0) com.raja.tv.ui.ClockTestChannel.key(d); return true }
            val t = com.raja.tv.ui.ClockTestChannel
            when (code) {
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> { if (repeat == 0) t.ok(); return true }
                KeyEvent.KEYCODE_DPAD_UP -> if (t.menu) { t.move(-1); return true }
                KeyEvent.KEYCODE_DPAD_DOWN -> if (t.menu) { t.move(1); return true }
            }
            if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (repeat == 0) com.raja.tv.ui.ClockTestChannel.step(if (code == KeyEvent.KEYCODE_DPAD_RIGHT) 1 else -1)
                return true
            }
        }
        digitOf(code)?.let { d ->
            digits = (digits + d).take(4)
            return true
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP -> switchTo(index - 1)
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> switchTo(index + 1)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (repeat > 0) return true
                if (digits.isNotEmpty()) {
                    val typed = digits
                    digits = ""
                    jumpToNumber(typed)
                } else openPanel(Panel.LIST)
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> if (repeat == 0) openPanel(Panel.LIST)
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_INFO, KeyEvent.KEYCODE_GUIDE -> {
                bannerOn = true
                banner++
            }
            KeyEvent.KEYCODE_LAST_CHANNEL -> if (previous in 0 until count) switchTo(previous)
            KeyEvent.KEYCODE_MENU -> openPanel(Panel.TRACKS)
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE -> togglePlay()
            else -> return false
        }
        return true
    }

    fun vodKey(code: Int, repeat: Int): Boolean {
        if (nextIn >= 0) {
            when (code) {
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
                KeyEvent.KEYCODE_MEDIA_NEXT -> switchTo(index + 1)
                else -> {
                    nextIn = -1
                    openPanel(Panel.CONTROLS)
                }
            }
            return true
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                if (repeat > 0) return true
                if (panel == Panel.CONTROLS || !player.isPlaying) togglePlay()
                openPanel(Panel.CONTROLS)
            }
            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                if (!safeActive() || (safeReady && !safeCover && safeFailure == null)) player.play()
                openPanel(Panel.CONTROLS)
            }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                player.pause()
                openPanel(Panel.CONTROLS)
            }
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> seekBy(-seekStep(repeat))
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> seekBy(seekStep(repeat))
            KeyEvent.KEYCODE_DPAD_UP -> if (panel == Panel.CONTROLS) openPanel(Panel.TRACKS) else openPanel(Panel.CONTROLS)
            KeyEvent.KEYCODE_DPAD_DOWN -> if (items.size > 1 && panel == Panel.CONTROLS) openPanel(Panel.LIST) else openPanel(Panel.CONTROLS)
            KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_CHANNEL_UP -> {
                if (index + 1 < items.size) switchTo(index + 1) else show(S.LastEpisode.t)
            }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                if (player.currentPosition > 10_000 || index == 0) {
                    if (safeActive()) safeSeek(0) else player.seekTo(0)
                    show(S.FromStartNote.t)
                    openPanel(Panel.CONTROLS)
                } else switchTo(index - 1)
            }
            KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_INFO -> openPanel(Panel.TRACKS)
            else -> return false
        }
        return true
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .onPreviewKeyEvent { e ->
                val n = e.nativeKeyEvent
                val ok = n.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || n.keyCode == KeyEvent.KEYCODE_ENTER || n.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                // OK held to open the settings: the rest of that press must not also pick the first setting.
                if (ok && okSwallow) {
                    if (e.type == KeyEventType.KeyUp) okSwallow = false
                    return@onPreviewKeyEvent true
                }
                // An open list or panel closes on the first Back (the focus used to be let go first, and it took two).
                if (n.keyCode == KeyEvent.KEYCODE_BACK && panel != Panel.NONE && panel != Panel.CONTROLS) {
                    if (e.type == KeyEventType.KeyUp) backInside()
                    return@onPreviewKeyEvent true
                }
                // The lists and the settings take the remote themselves.
                if (panel == Panel.LIST || panel == Panel.TRACKS || panel == Panel.MIX || panel == Panel.SYNC || panel == Panel.MATCH) return@onPreviewKeyEvent false
                // Back on the clock test channel closes its menu first.
                if (n.keyCode == KeyEvent.KEYCODE_BACK && live && com.raja.tv.ui.ClockTestChannel.menu &&
                    com.raja.tv.ui.ClockTestChannel.isIt(channels.getOrNull(index))) {
                    if (e.type == KeyEventType.KeyUp) com.raja.tv.ui.ClockTestChannel.menu = false
                    return@onPreviewKeyEvent true
                }
                if (n.keyCode == KeyEvent.KEYCODE_BACK) return@onPreviewKeyEvent false
                // OK held down opens the settings (picture size, audio, subtitles): many remotes (TCL, Haier)
                // have no menu key the app can see. A short OK does what it always did, on release.
                if (ok && digits.isEmpty()) {
                    if (e.type == KeyEventType.KeyDown) {
                        if (n.repeatCount == 0) okDown = true
                        else if (okDown && n.repeatCount >= 2) {
                            okDown = false
                            okSwallow = true
                            openPanel(Panel.TRACKS)
                        }
                    } else if (e.type == KeyEventType.KeyUp && okDown) {
                        okDown = false
                        if (live) liveKey(n.keyCode, 0) else vodKey(n.keyCode, 0)
                    }
                    return@onPreviewKeyEvent true
                }
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent n.keyCode in PLAYER_KEYS || digitOf(n.keyCode) != null
                if (live) liveKey(n.keyCode, n.repeatCount) else vodKey(n.keyCode, n.repeatCount)
            }
            .focusable()
    ) {
        val boxed = aspect == BOXED
        if (boxed) {
            // Behind the boxed picture: the app's own background and logo, so it does not float alone on black.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(Color(0xFF1A1A12), K.Bg), radius = 1400f))
            )
            BrandLogo(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxHeight(0.125f)
                    .padding(vertical = 16.dp)
            )
        }
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).also { pv -> playerView.value = pv }.apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    useController = false
                    this.player = player
                    keepScreenOn = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                }
            },
            update = { v ->
                v.resizeMode = ASPECTS[aspect].first
                v.setShutterBackgroundColor(if (boxed) android.graphics.Color.TRANSPARENT else android.graphics.Color.BLACK)
            },
            modifier = if (boxed) {
                Modifier
                    .align(Alignment.Center)
                    .fillMaxSize(0.75f)
                    .border(2.dp, K.Accent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(2.dp)
            } else Modifier.fillMaxSize()
        )

        if (safeActive() && (safeCover || safeFailure != null)) {
            Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                Text(safeFailure ?: safeText("جارٍ تجهيز المشاهدة النقية…", "Preparing filtered playback…"),
                    style = txt(19, true), modifier = Modifier.padding(48.dp))
            }
        }
        if (live && rememberStartCover(player)) Box(Modifier.fillMaxSize().background(Color.Black))
        if (live && com.raja.tv.ui.ScheduleChannel.isIt(channels.getOrNull(index))) {
            com.raja.tv.ui.ScheduleBroadcast(Modifier.fillMaxSize())
        }
        if (live && com.raja.tv.ui.NewChannel.isIt(channels.getOrNull(index))) {
            com.raja.tv.ui.NewBroadcast(Modifier.fillMaxSize())
        }
        if (live && com.raja.tv.ui.ClockTestChannel.isIt(channels.getOrNull(index))) {
            // A new channel or TS/HLS picked under the test clock: played at once.
            val src = com.raja.tv.ui.ClockTestChannel.source
            val hls = com.raja.tv.ui.ClockTestChannel.hls
            LaunchedEffect(src, hls) {
                if (src == null) return@LaunchedEffect
                val url = com.raja.tv.ui.ClockTestChannel.urlOf(src)
                if (player.currentMediaItem?.localConfiguration?.uri?.toString() == url) return@LaunchedEffect
                player.setMediaItem(item(url))
                player.prepare()
                player.playWhenReady = true
            }
            com.raja.tv.ui.ClockTestOverlay(player, playerView.value, Modifier.fillMaxSize())
        }
        // RAJA TV's score clock, when this channel is showing a match being played.
        val onAir = channels.getOrNull(index)
        if (live && onAir != null && !com.raja.tv.ui.isAppChannel(onAir)) {
            com.raja.tv.ui.ScoreClockOverlay(onAir.name, playerView.value, Modifier.fillMaxSize())
        }
        // «مباراة اليوم»: the clock of the match on the picture channel (when shown in its options).
        if (live && com.raja.tv.ui.MatchChannel.isIt(onAir) && matchClockOn) {
            com.raja.tv.ui.MatchChannel.picture()?.let { p -> key(matchTick) { com.raja.tv.ui.ScoreClockOverlay(p.name, playerView.value, Modifier.fillMaxSize()) } }
        }

        if (loading && status == null) {
            CircularProgressIndicator(color = K.Accent, modifier = Modifier
                .align(Alignment.Center)
                .size(56.dp))
        }

        status?.let { s ->
            Text(
                s,
                style = txt(18, true),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 30.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }

        note?.let { s ->
            Text(
                s,
                style = txt(20, true),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (status != null) 90.dp else 30.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 22.dp, vertical = 10.dp)
            )
        }

        if (live) {
            val ch = channels.getOrNull(index)
            if (ch != null && bannerOn && panel == Panel.NONE) {
                val at = Modifier.align(Alignment.BottomCenter)
                if (com.raja.tv.ui.Device.phone) PhoneLiveBanner(ch, index + 1, count, at) else LiveBanner(ch, index + 1, count, at)
            }
            if (digits.isNotEmpty()) {
                Text(
                    digits,
                    style = txt(48, true, K.Accent),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xE6101116))
                        .padding(horizontal = 26.dp, vertical = 8.dp)
                )
            }
            if (panel == Panel.LIST) {
                ChannelList(
                    channels, index,
                    Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(480.dp)
                ) { i ->
                    closePanel()
                    if (i != index) switchTo(i)
                }
            }
        } else {
            val entry = items.getOrNull(index)
            if (entry != null && (panel == Panel.CONTROLS || !playing) && nextIn < 0 && panel != Panel.LIST && panel != Panel.TRACKS) {
                VodControls(
                    entry.title, position, duration, buffered, playing,
                    hasList = items.size > 1,
                    nextTitle = items.getOrNull(index + 1)?.title,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            if (nextIn >= 0) {
                items.getOrNull(index + 1)?.let { next ->
                    NextUp(next.title, nextIn, Modifier.align(Alignment.BottomEnd))
                }
            }
            if (panel == Panel.LIST) {
                EpisodeList(
                    items, index,
                    Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(480.dp)
                ) { i ->
                    closePanel()
                    if (i != index) switchTo(i)
                }
            }
        }

        if (panel == Panel.TRACKS) {
            TracksPanel(
                player, live, aspect,
                safeRequested = safeActive(),
                safeInfo = if (!live) items.getOrNull(index)?.let { it.key + " · " + duration + " ms" } else null,
                onSafe = { toggleSafe() },
                upscale = PixelCleaner.upscaleOn(),
                onUpscale = { on ->
                    val restart = PixelCleaner.chooseUpscale(context, player, on)
                    show(if (on) S.UpscaleOnNote.t else S.UpscaleOffNote.t)
                    if (restart) {
                        // The picture's size through the video path changes: the same stream is opened again once.
                        val now = player.currentMediaItem
                        val at = player.currentPosition
                        if (now != null) {
                            player.stop()
                            if (!live && at > 0) player.setMediaItem(now, at) else player.setMediaItem(now)
                            player.prepare()
                            player.playWhenReady = true
                        }
                    }
                },
                cleanLevel = PixelCleaner.saved().id,
                onClean = { id ->
                    val lvl = CleanLevel.of(id)
                    val restart = PixelCleaner.choose(player, lvl)
                    show(S.CleanNote.f(cleanName(lvl)))
                    if (restart) {
                        // The video path is only built when a stream starts: the same stream is opened again once.
                        val now = player.currentMediaItem
                        val at = player.currentPosition
                        if (now != null) {
                            player.stop()
                            if (!live && at > 0) player.setMediaItem(now, at) else player.setMediaItem(now)
                            player.prepare()
                            player.playWhenReady = true
                        }
                    }
                },
                // Shown to every panel customer: whether it is allowed is asked from the panel when opened.
                mix = if (live && (Repo.store.account?.panel == true || Commentary.line() != null)) (mixCh != null) else null,
                onMix = { openPanel(Panel.MIX) },
                onSync = { openPanel(Panel.SYNC) },
                onMixOff = { mixCh = null },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(420.dp),
                onAspect = {
                    aspect = it
                    Repo.store.pictureSize = it
                    show(ASPECTS[it].second.t)
                },
                channelName = channels.getOrNull(index)?.let { if (com.raja.tv.ui.MatchChannel.isIt(it)) com.raja.tv.ui.MatchChannel.picture() else it }?.name,
                matchMode = com.raja.tv.ui.MatchChannel.isIt(channels.getOrNull(index)),
                onMatchChange = { openPanel(Panel.MATCH) },
                onMatchClock = {
                    matchClockOn = !matchClockOn
                    Repo.store.matchClock = matchClockOn
                    closePanel()
                }
            ) { if (panel == Panel.TRACKS) closePanel() }
        }

        if (panel == Panel.MATCH) {
            com.raja.tv.ui.MatchPicturePicker(
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(480.dp)
            ) { ch ->
                Repo.store.matchPicture = ch.id
                openPanel(Panel.MIX)
            }
        }

        if (panel == Panel.MIX) {
            channels.getOrNull(index)?.let { if (com.raja.tv.ui.MatchChannel.isIt(it)) com.raja.tv.ui.MatchChannel.picture() else it }?.let { pic ->
                CommentaryPicker(
                    // «مباراة اليوم» may also keep the picture channel's own sound.
                    pic, mixCh != null || com.raja.tv.ui.MatchChannel.isIt(channels.getOrNull(index)),
                    Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(460.dp)
                ) { ch ->
                    if (com.raja.tv.ui.MatchChannel.isIt(channels.getOrNull(index))) {
                        // Kept for «مباراة اليوم» (also after the app restarts); the picture opens with it.
                        Repo.store.matchSound = ch
                        matchTick++
                    }
                    mixCh = ch
                    if (ch != null) {
                        show(S.MixOn.f(ch.name))
                        openPanel(Panel.SYNC)
                    } else closePanel()
                }
            }
        }

        if (panel == Panel.SYNC) {
            val pic = channels.getOrNull(index)?.let { if (com.raja.tv.ui.MatchChannel.isIt(it)) com.raja.tv.ui.MatchChannel.picture() else it }
            val m = mixCh
            fun save() { if (pic != null && m != null) Repo.store.setMixOffset(Commentary.pairKey(pic, m), mixOffset) }
            CommentarySync(
                mixOffset,
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 40.dp),
                onEarlier = {
                    // The sound earlier = the picture held back a little.
                    // Only the target moves: the watch in the commentary player holds the right side by itself.
                    mixOffset -= 500
                    save()
                },
                onReset = {
                    // Back to level: the watch brings the two together within 2 seconds.
                    mixOffset = 0L
                    save()
                },
                onLater = {
                    mixOffset += 500
                    save()
                },
                onDone = { closePanel() }
            )
            // The commentary channel's picture in a small box while syncing; gone with "Done".
            if (m != null) {
                CommentaryPreview(
                    mixHold, m.name,
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 28.dp, end = 28.dp)
                ) { show(S.MixPreviewNo.t) }
            }
        }
    }
}

private val clock = SimpleDateFormat("h:mm", Locale.US)

@Composable
private fun LiveBanner(ch: Channel, position: Int, total: Int, modifier: Modifier) {
    val guide by Repo.guide.collectAsState()
    val (now, next) = remember(guide, ch) { Guide.nowAndNext(Repo.programmes(ch), System.currentTimeMillis()) }
    Row(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Transparent, 0.45f to Color(0xCC101116), 1f to Color(0xF5101116)))
            .padding(start = 40.dp, end = 40.dp, top = 70.dp, bottom = 26.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Logo(ch.logo, 82.dp, ch.name)
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(now?.title ?: com.raja.tv.ui.plainName(ch.name), style = com.raja.tv.ui.head(24), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(16.dp))
                Text(clock.format(Date()), style = txt(18, true))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (ch.num > 0) Text("${ch.num}", style = txt(16, true, K.Accent))
                if (now != null) Text(com.raja.tv.ui.plainName(ch.name), style = txt(16, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$position / $total", style = txt(13, color = K.Text3))
            }
            if (now != null) {
                val span = (now.end - now.start).coerceAtLeast(1L)
                val done = ((System.currentTimeMillis() - now.start).toFloat() / span).coerceIn(0f, 1f)
                Bar(done, 0f, Modifier.padding(top = 8.dp, bottom = 5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(com.raja.tv.ui.leftText(now.end, System.currentTimeMillis()), style = txt(14, true))
                    Spacer(Modifier.weight(1f))
                    if (next != null) Text(S.NextShowing.f(clock.format(Date(next.start)), next.title), style = txt(14, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text(S.LiveHints.t, style = txt(12, color = K.Text3).copy(textDirection = if (Lang.en) TextDirection.Ltr else TextDirection.Rtl), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** The phone's own strip, as it was. */
@Composable
private fun PhoneLiveBanner(ch: Channel, position: Int, total: Int, modifier: Modifier) {
    val guide by Repo.guide.collectAsState()
    val (now, next) = remember(guide, ch) { Guide.nowAndNext(Repo.programmes(ch), System.currentTimeMillis()) }
    Row(
        modifier
            .fillMaxWidth()
            .padding(28.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xE60A0D1F))
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Logo(ch.logo, 72.dp, ch.name)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${ch.num}  ${ch.name}", style = txt(22, true), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("$position / $total   ${clock.format(Date())}", style = txt(15, color = K.Text2))
            }
            if (now != null) {
                val span = (now.end - now.start).coerceAtLeast(1L)
                val done = ((System.currentTimeMillis() - now.start).toFloat() / span).coerceIn(0f, 1f)
                Text(
                    S.NowShowing.f(now.title, com.raja.tv.ui.leftText(now.end, System.currentTimeMillis())),
                    style = txt(16, color = K.Accent), maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Bar(done, 0f, Modifier.padding(vertical = 4.dp))
            }
            if (next != null) {
                Text(S.NextShowing.f(clock.format(Date(next.start)), next.title), style = txt(15, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                S.LiveHints.t,
                style = txt(13, color = K.Text3), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** A thin progress bar (watched part, and what is loaded ahead). */
@Composable
private fun Bar(done: Float, ahead: Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(4.dp)
            .background(Color(0x44FFFFFF))
    ) {
        if (ahead > 0f) Box(
            Modifier
                .fillMaxWidth(ahead.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(Color(0x66FFFFFF))
        )
        Box(
            Modifier
                .fillMaxWidth(done.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(K.Accent)
        )
    }
}

@Composable
private fun VodControls(
    title: String,
    position: Long,
    duration: Long,
    buffered: Long,
    playing: Boolean,
    hasList: Boolean,
    nextTitle: String?,
    modifier: Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000))))
            .padding(horizontal = 40.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(com.raja.tv.ui.plainName(title), style = com.raja.tv.ui.head(24), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Bar(
            if (duration > 0) position.toFloat() / duration else 0f,
            if (duration > 0) buffered.toFloat() / duration else 0f
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (playing) "▶" else "⏸", style = txt(22, true, K.Accent))
            Spacer(Modifier.width(12.dp))
            Text("${time(position)} / ${if (duration > 0) time(duration) else "--:--"}", style = txt(17, true))
            if (duration > 0) {
                Spacer(Modifier.width(12.dp))
                Text(S.Remaining.f(time(duration - position)), style = txt(15, color = K.Text2))
            }
            Spacer(Modifier.weight(1f))
            if (nextTitle != null) Text(S.NextLabel.f(nextTitle), style = txt(14, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            S.VodHints.t + (if (hasList) S.VodHintsEpisodes.t else ""),
            style = txt(13, color = K.Text3).copy(textDirection = if (Lang.en) TextDirection.Ltr else TextDirection.Rtl)
        )
    }
}

@Composable
private fun NextUp(title: String, seconds: Int, modifier: Modifier) {
    Column(
        modifier
            .padding(36.dp)
            .width(420.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xF5101116))
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(S.NextIn.f(seconds), style = txt(16, color = K.Accent))
        Text(title, style = txt(20, true), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(S.NextActions.t, style = txt(14, color = K.Text2))
    }
}

/** Starts focus on the current row of a list shown over the picture. */
@Composable
private fun rememberListFocus(): FocusRequester {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(6) {
            delay(80)
            runCatching { focus.requestFocus() }
        }
    }
    return focus
}

@Composable
private fun ChannelList(channels: List<Channel>, current: Int, modifier: Modifier, onPick: (Int) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (current - 3).coerceAtLeast(0))
    val focus = rememberListFocus()
    val guide by Repo.guide.collectAsState()
    LazyColumn(
        modifier.background(Color(0xF5101116)),
        state = state,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        itemsIndexed(channels, key = { i, c -> "$i:${c.id}" }) { i, ch ->
            val now = remember(guide, ch) { Guide.nowAndNext(Repo.programmes(ch), System.currentTimeMillis()).first }
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(if (i == current) Modifier.focusRequester(focus) else Modifier)
                    .tvClick(RoundedCornerShape(12.dp), lift = false) { onPick(i) }
                    .background(if (i == current) K.Surface2 else K.Surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${ch.num}", style = txt(14, color = K.Text3), modifier = Modifier.width(48.dp))
                Logo(ch.logo, 40.dp, ch.name)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(ch.name, style = txt(16, i == current), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (now != null) Text(now.title, style = txt(13, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (i == current) Text("●", style = txt(14, true, K.Live))
            }
        }
    }
}

@Composable
private fun EpisodeList(items: List<VodItem>, current: Int, modifier: Modifier, onPick: (Int) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (current - 3).coerceAtLeast(0))
    val focus = rememberListFocus()
    LazyColumn(
        modifier.background(Color(0xF5101116)),
        state = state,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        itemsIndexed(items, key = { i, it -> "$i:${it.key}" }) { i, entry ->
            val saved = remember(entry.key) { Repo.store.resumeOf(entry.key) }
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(if (i == current) Modifier.focusRequester(focus) else Modifier)
                    .tvClick(RoundedCornerShape(12.dp), lift = false) { onPick(i) }
                    .background(if (i == current) K.Surface2 else K.Surface)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.title, style = txt(16, i == current), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (i == current) Text(S.NowMark.t, style = txt(13, true, K.Live))
                }
                if (saved != null && saved.durationMs > 0) {
                    Bar(saved.positionMs.toFloat() / saved.durationMs, 0f, Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

private fun cleanName(l: CleanLevel): String = when (l) {
    CleanLevel.OFF -> S.CleanOff.t
    CleanLevel.LIGHT -> S.CleanLight.t
    CleanLevel.MEDIUM -> S.CleanMedium.t
    CleanLevel.STRONG -> S.CleanStrong.t
}

/** One choice in the settings over the picture. */
private class Opt(val section: String, val label: String, val selected: Boolean, val action: () -> Unit)

private fun trackName(f: Format, i: Int): String {
    val lang = f.language?.takeIf { it.isNotBlank() && it != "und" }
        ?.let { Locale(it).getDisplayLanguage(com.raja.tv.ui.Lang.locale).takeIf { s -> s.isNotBlank() } ?: it }
    val parts = listOfNotNull(f.label?.takeIf { it.isNotBlank() }, lang).distinct()
    val channels = if (f.channelCount == 6) " (5.1)" else ""
    return (parts.joinToString(" · ").ifBlank { S.TrackN.f(i + 1) }) + channels
}

@Composable
private fun TracksPanel(
    player: ExoPlayer,
    live: Boolean,
    aspect: Int,
    upscale: Boolean,
    onUpscale: (Boolean) -> Unit,
    cleanLevel: Int,
    onClean: (Int) -> Unit,
    safeRequested: Boolean = false,
    safeInfo: String? = null,
    onSafe: () -> Unit = {},
    /** null: no commentary option; false: off; true: on. */
    mix: Boolean?,
    onMix: () -> Unit,
    onSync: () -> Unit,
    onMixOff: () -> Unit,
    modifier: Modifier,
    onAspect: (Int) -> Unit,
    channelName: String? = null,
    matchMode: Boolean = false,
    onMatchChange: () -> Unit = {},
    onMatchClock: () -> Unit = {},
    onDone: () -> Unit
) {
    val focus = rememberListFocus()
    val opts = remember(safeRequested, safeInfo) {
        val out = ArrayList<Opt>()
        if (!live) {
            val title = if (Lang.en) "RAJA Safe (experimental)" else "مشاهدة نقية (تجريبية)"
            val label = if (safeRequested) {
                if (Lang.en) "Return to original" else "العودة للمشاهدة الأصلية"
            } else if (Lang.en) "Enable reviewed filters" else "تفعيل التنقية المراجعة"
            out += Opt(title, label, safeRequested) { onSafe() }
            if (safeInfo != null) out += Opt(title, safeInfo, false) {}
        }
        // «مباراة اليوم»: choose its picture and commentary again, and show or hide its clock.
        if (matchMode) {
            out += Opt(S.MatchSection.t, S.MatchChange.t, false) { onMatchChange() }
            out += Opt(S.MatchSection.t, if (Repo.store.matchClock) S.MatchClockOn.t else S.MatchClockOff.t, Repo.store.matchClock) { onMatchClock() }
        }
        // The score clock: the matches being played now, to link this channel to one by hand (when the guide and
        // the channel's own scoreboard could not tell which).
        if (live && channelName != null && Repo.store.scoreClock) {
            val linked = com.raja.tv.ui.ScoreLink.pinned[channelName]
            com.raja.tv.ui.ScoreLink.live.value.forEach { f ->
                out += Opt(S.ScoreSection.t, "⚽ " + f.home.name + " × " + f.away.name, linked == f.id) {
                    com.raja.tv.ui.ScoreLink.pinned[channelName] = f.id
                    onDone()
                }
            }
            if (linked != null) out += Opt(S.ScoreSection.t, S.ScoreUnlink.t, false) {
                com.raja.tv.ui.ScoreLink.pinned.remove(channelName)
                onDone()
            }
        }
        if (mix != null) {
            out += Opt(S.MixSection.t, S.MixOption.t, mix) { onMix() }
            if (mix) {
                out += Opt(S.MixSection.t, S.MixSync.t, false) { onSync() }
                out += Opt(S.MixSection.t, S.MixOriginal.t, false) { onMixOff() }
            }
        }
        val groups = player.currentTracks.groups
        var n = 0
        groups.filter { it.type == C.TRACK_TYPE_AUDIO }.forEach { g ->
            for (j in 0 until g.length) {
                if (!g.isTrackSupported(j)) continue
                out += Opt(S.Audio.t, trackName(g.getTrackFormat(j), n++), g.isTrackSelected(j)) {
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, j))
                        .build()
                }
            }
        }
        val texts = groups.filter { it.type == C.TRACK_TYPE_TEXT }
        if (texts.isNotEmpty()) {
            val anyOn = texts.any { it.isSelected }
            out += Opt(S.Subtitles.t, S.NoSubtitles.t, !anyOn) {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
            }
            n = 0
            texts.forEach { g ->
                for (j in 0 until g.length) {
                    if (!g.isTrackSupported(j)) continue
                    out += Opt(S.Subtitles.t, trackName(g.getTrackFormat(j), n++), g.isTrackSelected(j)) {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, j))
                            .build()
                    }
                }
            }
        }
        ASPECTS.forEachIndexed { i, a -> out += Opt(S.PictureSize.t, a.second.t, i == aspect) { onAspect(i) } }
        if (!safeRequested) {
        out += Opt(S.UpscaleSection.t, S.UpscaleOff.t, !upscale) { onUpscale(false) }
        out += Opt(S.UpscaleSection.t, S.UpscaleOn.t, upscale) { onUpscale(true) }
        CleanLevel.values().forEach { l ->
            out += Opt(S.CleanSection.t, cleanName(l), l.id == cleanLevel) { onClean(l.id) }
        }
        }
        if (!live && !safeRequested) {
            val speed = player.playbackParameters.speed
            SPEEDS.forEach { s ->
                val label = if (s == 1f) S.NormalSpeed.t else "×${if (s % 1f == 0f) s.toInt().toString() else s.toString()}"
                out += Opt(S.Speed.t, label, s == speed) { player.setPlaybackSpeed(s) }
            }
        }
        out
    }
    val first = opts.indexOfFirst { it.selected }.coerceAtLeast(0)
    LazyColumn(
        modifier.background(Color(0xF5101116)),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        itemsIndexed(opts) { i, o ->
            if (i == 0 || opts[i - 1].section != o.section) {
                Text(o.section, style = txt(15, true, K.Accent), modifier = Modifier.padding(top = if (i == 0) 0.dp else 12.dp, bottom = 4.dp))
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(if (i == first) Modifier.focusRequester(focus) else Modifier)
                    .tvClick(RoundedCornerShape(12.dp), lift = false) {
                        o.action()
                        onDone()
                    }
                    .background(if (o.selected) K.Surface2 else K.Surface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(o.label, style = txt(16, o.selected), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (o.selected) Text("✓", style = txt(16, true, K.Accent))
            }
        }
        if (opts.none { it.section == S.Audio.t }) {
            itemsIndexed(listOf(Unit)) { _, _ ->
                Text(S.NoExtraAudio.t, style = txt(13, color = K.Text3), modifier = Modifier.padding(top = 12.dp))
            }
        }
    }
}
