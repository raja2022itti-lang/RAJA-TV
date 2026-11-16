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

    /**
     * The second line commentary comes from: the one linked in the panel, else another subscription saved on
     * this device (the customer's own second line, found by itself). Null: this subscription only.
     */
    fun line(): com.raja.tv.data.Account? {
        Repo.store.mixLink?.let { return it }
        val me = Repo.store.account ?: return null
        return Repo.store.accounts.firstOrNull { a ->
            a.isXtream && a.server.isNotBlank() && a.pass.isNotBlank() && !(a.server == me.server && a.user == me.user)
        }
    }

    /** Where commentary can come from: the second line's channels, else this subscription's. */
    suspend fun channels(): List<Channel> = withContext(Dispatchers.IO) {
        val link = line() ?: return@withContext Repo.catalog.value.channels
        val key = link.server + "|" + link.user
        cached?.takeIf { it.first == key }?.second?.let { return@withContext it }
        val list = Xtream(Repo.http, link).channels()
        cached = key to list
        list
    }

    @Volatile private var cachedCats: Pair<String, List<com.raja.tv.data.Category>>? = null

    /** The categories of the channels commentary comes from (the linked line's, else this subscription's). */
    suspend fun categories(): List<com.raja.tv.data.Category> = withContext(Dispatchers.IO) {
        val link = line() ?: return@withContext Repo.catalog.value.liveCats.let { all ->
            val hidden = Repo.hiddenCategoryIds(all)
            all.filter { it.id !in hidden }
        }
        val key = link.server + "|" + link.user
        cachedCats?.takeIf { it.first == key }?.second?.let { return@withContext it }
        val list = runCatching { Xtream(Repo.http, link).liveCategories() }.getOrDefault(emptyList())
        cachedCats = key to list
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
 *
 * Kept together the whole time: how long each side has really played (not stalled, not held) is counted, and
 * every 2 seconds the one ahead by more than 0.4 s (beyond the offset chosen) is held back by that much. So a
 * stall, a slow decoder or a speed change on either side is made up, and the offset never drifts.
 * Kept alive: the commentary's own stream is opened again when it fails or ends (a cut line), and then the
 * picture is restarted with it at the live edge so both start level again, the offset applied anew.
 * Kept alone: while the commentary plays, the picture's own sound is held at zero (checked every 2 seconds, so a
 * player rebuilt or reset cannot bring the original sound back over the commentary); both sides at normal speed.
 */
@Composable
internal fun CommentaryPlayer(
    main: ExoPlayer, sound: Channel?, offsetMs: () -> Long, onHold: (ExoPlayer, Long) -> Unit, onReady: (ExoPlayer) -> Unit,
    onPictureStarved: () -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    DisposableEffect(sound?.url, main) {
        if (sound == null) {
            main.volume = 1f
            return@DisposableEffect onDispose { }
        }
        val audio = buildPlayer(context, live = true)
        // Sound only: the picture of this stream is never decoded.
        audio.trackSelectionParameters = audio.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            .build()
        fun open() {
            audio.setMediaItem(item(sound.url))
            audio.prepare()
            audio.playWhenReady = true
        }
        open()
        main.volume = 0f
        audio.volume = 1f
        // Normal speed on both (a live player may speed up or slow down by itself to reach the live edge).
        val one = androidx.media3.common.PlaybackParameters(1f)
        main.playbackParameters = one
        audio.playbackParameters = one
        var ready = false
        var played = longArrayOf(0L, 0L) // main, audio
        var since = longArrayOf(-1L, -1L)
        fun tick(i: Int, p: ExoPlayer, now: Long) {
            if (since[i] >= 0) played[i] += now - since[i]
            since[i] = if (p.isPlaying) now else -1L
        }
        fun level() {
            played = longArrayOf(0L, 0L)
            val now = SystemClock.elapsedRealtime()
            since = longArrayOf(if (main.isPlaying) now else -1L, if (audio.isPlaying) now else -1L)
        }
        var retry = 0
        var start: () -> Unit = {}
        var reopen: () -> Unit = {}
        val listenAudio = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) = tick(1, audio, SystemClock.elapsedRealtime())
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    retry = 0
                    if (!ready && main.playbackState == Player.STATE_READY) start()
                }
                // A live stream that "ends" was cut: opened again.
                if (state == Player.STATE_ENDED) reopen()
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) = reopen()
        }
        val listenMain = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) = tick(0, main, SystemClock.elapsedRealtime())
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY && !ready && audio.playbackState == Player.STATE_READY) start()
            }
            override fun onVolumeChanged(volume: Float) {
                if (volume > 0f) main.volume = 0f
            }
            // The picture's line was cut (the player opens it again at the live edge): the commentary is opened
            // again too, so both start level and the offset is applied anew.
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                ready = false
                scope.launch { delay(1_500); runCatching { open() } }
            }
        }
        fun startImpl() {
            ready = true
            onReady(audio)
            level()
            // The saved offset for this pair of channels.
            val off = offsetMs()
            if (off > 0) onHold(audio, off) else if (off < 0) onHold(main, -off)
        }
        start = ::startImpl
        reopen = {
            // Tried again after 2, 4, 8… seconds (15 at most); then both restart level at the live edge.
            val wait = minOf(15_000L, 2_000L shl minOf(retry, 3))
            retry++
            ready = false
            scope.launch {
                delay(wait)
                runCatching {
                    open()
                    main.seekToDefaultPosition()
                    main.playWhenReady = true
                }
            }
        }
        audio.addListener(listenAudio)
        main.addListener(listenMain)
        // Every 2 seconds: the original sound kept off, and the two brought back together when they drifted.
        var starvedSince = -1L
        var holdUntil = 0L
        val watch = scope.launch {
            while (true) {
                delay(1_000)
                // The commentary plays but the picture gets nothing for 12 seconds: the line takes one stream at a
                // time (the second one starves the first). The commentary is given up, so the picture comes back.
                val now0 = SystemClock.elapsedRealtime()
                val starving = audio.isPlaying && main.playWhenReady && main.playbackState != Player.STATE_READY
                if (!starving) starvedSince = -1L
                else if (starvedSince < 0) starvedSince = now0
                else if (now0 - starvedSince > 12_000) { onPictureStarved(); break }
                if (main.volume > 0f) main.volume = 0f
                if (audio.volume < 1f) audio.volume = 1f
                if (!ready) continue
                val now = SystemClock.elapsedRealtime()
                tick(0, main, now); tick(1, audio, now)
                // While a hold is still running nothing new is asked (the held side is catching up by itself; a second
                // correction on top of it made the two swing back and forth, the sound never settling).
                if (now < holdUntil) continue
                val err = (played[0] - played[1]) - offsetMs()
                if (err > 300) { onHold(main, err); holdUntil = now + err + 1_500 }
                else if (err < -300) { onHold(audio, -err); holdUntil = now - err + 1_500 }
            }
        }
        onDispose {
            watch.cancel()
            main.removeListener(listenMain)
            audio.removeListener(listenAudio)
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
    // A category chosen above the list (null: the suggested ones, the same match first).
    var cat by remember { mutableStateOf<String?>(null) }
    val cats by produceState<List<com.raja.tv.data.Category>>(emptyList()) { value = runCatching { Commentary.categories() }.getOrDefault(emptyList()) }
    val picks by produceState<List<Commentary.Pick>?>(null, current.url, cat) {
        // Asked from the panel now, so a line linked a moment ago works without restarting the app.
        Repo.store.account?.takeIf { it.panel }?.let { a -> runCatching { com.raja.tv.data.Panel.login(a.user, a.pass) } }
        if (!Repo.store.mixAllowed && Commentary.line() == null) {
            allowed = false
            value = emptyList()
            return@produceState
        }
        value = try {
            Commentary.ranked(current, Commentary.channels().let { all -> cat?.let { c -> all.filter { it.categoryId == c } } ?: all })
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
        Text(if (Commentary.line() != null) S.MixFromLink.t else S.MixFromSame.t, style = txt(13, color = K.Text2))
        if (allowed && cats.isNotEmpty()) com.raja.tv.ui.CategoryChips(S.MixSuggested.t, cats, cat) { cat = it }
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
internal fun CommentarySync(offsetMs: Long, modifier: Modifier, onEarlier: () -> Unit, onLater: () -> Unit, onReset: () -> Unit = {}, onDone: () -> Unit) {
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
        // Channels of this kind give no clock to match the two by: said plainly; the buttons do it, kept per pair.
        Text(S.MixAuto.t, style = txt(12, color = K.Text3))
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
            Btn(S.MixReset.t) { onReset() }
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
