package com.raja.tv.player

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.raja.tv.data.Channel
import com.raja.tv.data.Repo
import com.raja.tv.data.Xtream
import com.raja.tv.ui.Btn
import com.raja.tv.ui.K
import com.raja.tv.ui.S
import com.raja.tv.ui.tvClick
import com.raja.tv.ui.txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Commentary from another channel: the picture of one channel (Sky Sports, say) with the sound of another
 * (beIN with Arabic commentary), from the customer's linked second line or from the same line when it
 * allows two devices. Two players run together; the second one plays sound only.
 */
object Commentary {
    @Volatile private var cached: Pair<String, List<Channel>>? = null

    /** Where commentary can come from: the linked line's channels, else this subscription's. */
    suspend fun channels(): List<Channel> = withContext(Dispatchers.IO) {
        val link = Repo.store.mixLink ?: return@withContext Repo.catalog.value.channels
        val key = link.server + "|" + link.user
        cached?.takeIf { it.first == key }?.second?.let { return@withContext it }
        val list = Xtream(Repo.http, link).channels()
        cached = key to list
        list
    }

    /** What a channel shows now, from the guide. */
    fun now(ch: Channel): String? {
        val t = System.currentTimeMillis()
        return Repo.programmes(ch)?.firstOrNull { t >= it.start && t < it.end }?.title
    }

    private val small = setOf("vs", "v", "x", "ضد", "مع", "the", "fc", "live", "مباشر", "بث", "hd", "4k")

    private fun words(s: String): Set<String> = s.lowercase()
        .replace(Regex("[أإآ]"), "ا").replace('ى', 'ي').replace('ة', 'ه')
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.length >= 3 && it !in small }
        .toSet()

    /** Two programme titles about the same match (two team names in common, or one long one). */
    fun sameMatch(a: String?, b: String?): Boolean {
        if (a.isNullOrBlank() || b.isNullOrBlank()) return false
        val common = words(a) intersect words(b)
        return common.size >= 2 || common.any { it.length >= 6 }
    }

    class Pick(val channel: Channel, val now: String?, val same: Boolean)

    /** The channels for commentary: the same match first, then beIN, then the rest. */
    fun ranked(current: Channel, all: List<Channel>): List<Pick> {
        val match = now(current)
        val bein = Regex("bein|بي ?ان|بي إن", RegexOption.IGNORE_CASE)
        return all.asSequence()
            .filter { it.url != current.url }
            .map { val n = now(it); Pick(it, n, sameMatch(match, n)) }
            .sortedWith(compareBy({ if (it.same) 0 else if (bein.containsMatchIn(it.channel.name)) 1 else 2 }))
            .take(400)
            .toList()
    }

    fun pairKey(picture: Channel, sound: Channel) = picture.id + ">" + sound.url.hashCode()
}

/**
 * Plays [sound]'s audio with [picture]'s video, kept [offsetMs] apart (positive: the commentary later).
 * A stall on either side is made up by holding the other one as long, so they stay together.
 */
@Composable
internal fun CommentaryPlayer(main: ExoPlayer, sound: Channel?, offsetMs: () -> Long, onHold: (ExoPlayer, Long) -> Unit, onReady: (ExoPlayer) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    DisposableEffect(sound?.url) {
        if (sound == null) {
            main.volume = 1f
            return@DisposableEffect onDispose { }
        }
        val audio = buildPlayer(context, live = true)
        // Sound only: the picture of this stream is never decoded.
        audio.trackSelectionParameters = audio.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            .build()
        audio.setMediaItem(item(sound.url))
        audio.prepare()
        audio.playWhenReady = true
        main.volume = 0f
        var ready = false
        val stall = HashMap<ExoPlayer, Long>()
        fun follow(p: ExoPlayer, other: ExoPlayer) = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                val now = SystemClock.elapsedRealtime()
                if (state == Player.STATE_BUFFERING && ready && p.playWhenReady) stall[p] = now
                if (state == Player.STATE_READY) {
                    stall.remove(p)?.let { at -> onHold(other, now - at) }
                    if (!ready && main.playbackState == Player.STATE_READY && audio.playbackState == Player.STATE_READY) {
                        ready = true
                        onReady(audio)
                        // The saved offset for this pair of channels.
                        val off = offsetMs()
                        if (off > 0) onHold(audio, off) else if (off < 0) onHold(main, -off)
                    }
                }
            }
        }
        val a = follow(audio, main)
        val m = follow(main, audio)
        audio.addListener(a)
        main.addListener(m)
        onDispose {
            main.removeListener(m)
            audio.removeListener(a)
            cancelHold(audio)
            audio.release()
            main.volume = 1f
        }
    }
}

/** The list of channels to take the commentary from: the same match first. */
@Composable
internal fun CommentaryPicker(current: Channel, on: Boolean, modifier: Modifier, onPick: (Channel?) -> Unit) {
    var allowed by remember { mutableStateOf(true) }
    val picks by produceState<List<Commentary.Pick>?>(null, current.url) {
        // Asked from the panel now, so a line linked a moment ago works without restarting the app.
        Repo.store.account?.takeIf { it.panel }?.let { a -> runCatching { com.raja.tv.data.Panel.login(a.user, a.pass) } }
        if (!Repo.store.mixAllowed) {
            allowed = false
            value = emptyList()
            return@produceState
        }
        value = try {
            Commentary.ranked(current, Commentary.channels())
        } catch (e: Exception) {
            emptyList()
        }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(picks) {
        repeat(5) {
            delay(120)
            runCatching { focus.requestFocus() }
        }
    }
    val list = picks
    Column(modifier.background(Color(0xF00A0D1F)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(S.MixPick.t, style = txt(17, true, K.Accent))
        Text(if (Repo.store.mixLink != null) S.MixFromLink.t else S.MixFromSame.t, style = txt(13, color = K.Text2))
        when {
            list == null -> Text(S.Loading.t, style = txt(15, color = K.Text2))
            !allowed -> Text(S.MixNotAllowed.t, style = txt(15, color = K.Text2))
            list.isEmpty() -> Text(S.MixNone.t, style = txt(15, color = K.Text2))
            else -> LazyColumn(contentPadding = PaddingValues(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (on) item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .tvClick(RoundedCornerShape(12.dp), lift = false) { onPick(null) }
                            .background(K.Surface2)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) { Text(S.MixOriginal.t, style = txt(15, true)) }
                }
                itemsIndexed(list, key = { _, p -> p.channel.url }) { i, p ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .then(if (i == 0) Modifier.focusRequester(focus) else Modifier)
                            .tvClick(RoundedCornerShape(12.dp), lift = false) { onPick(p.channel) }
                            .background(if (p.same) Color(0xFF2A2410) else K.Surface)
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(p.channel.name, style = txt(15, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val n = p.now
                        if (n != null) {
                            Text(
                                (if (p.same) S.MixSame.t + " " else "") + n,
                                style = txt(12, p.same, if (p.same) K.Accent else K.Text2),
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Matching the commentary to the picture: each press moves it half a second; kept for this pair of channels. */
@Composable
internal fun CommentarySync(offsetMs: Long, modifier: Modifier, onEarlier: () -> Unit, onLater: () -> Unit, onDone: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(5) {
            delay(120)
            runCatching { focus.requestFocus() }
        }
    }
    val secs = String.format(java.util.Locale.US, "%.1f", kotlin.math.abs(offsetMs) / 1000.0)
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xF00A0D1F))
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(S.MixSync.t, style = txt(19, true, K.Accent))
        Text(S.MixSyncHint.t, style = txt(14, color = K.Text2))
        Text(
            when {
                offsetMs > 0 -> S.MixLater.f(secs)
                offsetMs < 0 -> S.MixEarlier.f(secs)
                else -> S.MixEven.t
            },
            style = txt(16, true)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Btn(S.MixSoundEarlier.t, modifier = Modifier.focusRequester(focus)) { onEarlier() }
            Btn(S.MixSoundLater.t) { onLater() }
            Btn(S.Done.t, primary = true) { onDone() }
        }
    }
}

/**
 * While syncing: the commentary channel's own picture in a small box, so the customer matches the two by eye.
 * Its picture is decoded only while the box is shown; a device that cannot play two pictures at once
 * gets its sound back alone and [onUnsupported] is told.
 */
@Composable
internal fun CommentaryPreview(audio: ExoPlayer?, name: String, modifier: Modifier, onUnsupported: () -> Unit) {
    var failed by remember(audio) { mutableStateOf(false) }
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xF00A0D1F))
            .border(2.dp, K.Accent, RoundedCornerShape(14.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(S.MixPreview.f(name), style = txt(13, true, K.Accent), maxLines = 1, overflow = TextOverflow.Ellipsis)
        androidx.compose.foundation.layout.Box(
            Modifier
                .width(360.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (audio == null || failed) {
                Text(if (failed) S.MixPreviewNo.t else S.Loading.t, style = txt(13, color = K.Text2))
            } else {
                val view = remember { mutableStateOf<android.view.TextureView?>(null) }
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { ctx -> android.view.TextureView(ctx).also { view.value = it } },
                    modifier = Modifier.fillMaxSize()
                )
                DisposableEffect(audio, view.value) {
                    val tv = view.value ?: return@DisposableEffect onDispose { }
                    audio.setVideoTextureView(tv)
                    audio.trackSelectionParameters = audio.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                        .build()
                    // Started again with its picture on: switched on mid-stream, the picture waited for a
                    // starting frame that never came (black box). The stall is made up on the main picture.
                    audio.stop()
                    audio.prepare()
                    audio.play()
                    val listener = object : Player.Listener {
                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            // Two pictures at once are too much for this device: sound only again.
                            failed = true
                            audio.trackSelectionParameters = audio.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                                .build()
                            audio.prepare()
                            audio.play()
                            onUnsupported()
                        }
                    }
                    audio.addListener(listener)
                    onDispose {
                        audio.removeListener(listener)
                        audio.clearVideoTextureView(tv)
                        // Back to sound only: no second picture decoded while watching.
                        audio.trackSelectionParameters = audio.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                            .build()
                    }
                }
            }
        }
    }
}

private val holdJobs = java.util.WeakHashMap<ExoPlayer, kotlinx.coroutines.Job>()

/** Holds a player still for [ms] (live streams keep arriving meanwhile), so it plays that much later. */
internal fun holdFor(scope: kotlinx.coroutines.CoroutineScope, p: ExoPlayer, ms: Long) {
    if (ms <= 0) return
    // A newer hold replaces the older one on the same player, so the older one cannot start it early.
    holdJobs.remove(p)?.cancel()
    holdJobs[p] = scope.launch {
        p.pause()
        delay(ms)
        p.play()
    }
}

/** Stops a pending hold before its player is released, so nothing plays a released player. */
internal fun cancelHold(p: ExoPlayer) {
    holdJobs.remove(p)?.cancel()
}

@Composable
internal fun rememberHoldScope() = rememberCoroutineScope()
