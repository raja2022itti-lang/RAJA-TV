@file:OptIn(UnstableApi::class)

package com.raja.tv.player

import android.content.Context
import android.view.KeyEvent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.ui.PlayerView
import com.raja.tv.data.Channel
import com.raja.tv.data.Guide
import com.raja.tv.data.Repo
import com.raja.tv.data.Resume
import com.raja.tv.ui.K
import com.raja.tv.ui.Logo
import com.raja.tv.ui.tvClick
import com.raja.tv.ui.txt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What to play: live channels (switching between them), or films / episodes one after another. */
sealed interface Play

data class LivePlay(val channels: List<Channel>, val index: Int) : Play

data class VodItem(val key: String, val title: String, val url: String, val poster: String?, val showId: String? = null)

data class VodPlay(val items: List<VodItem>, val index: Int) : Play

/** The player's view, letting the screen take the remote's keys first. */
class RajaPlayerView(context: Context) : PlayerView(context) {
    var onKey: ((KeyEvent) -> Boolean)? = null

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (onKey?.invoke(event) == true) return true
        return super.dispatchKeyEvent(event)
    }
}

private fun buildPlayer(context: Context, live: Boolean): ExoPlayer {
    val data = OkHttpDataSource.Factory(Repo.http).setUserAgent(Repo.USER_AGENT)
    // Live keeps a bigger store before playing again after a stall, so a shaky line cuts less.
    val load = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            if (live) 20_000 else 30_000,
            if (live) 60_000 else 120_000,
            if (live) 3_000 else 2_500,
            if (live) 8_000 else 5_000
        )
        .build()
    // Starts at a modest quality and climbs as the line allows.
    val meter = DefaultBandwidthMeter.Builder(context).setInitialBitrateEstimate(5_000_000L).build()
    return ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(data))
        .setLoadControl(load)
        .setBandwidthMeter(meter)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()
}

private fun item(url: String): MediaItem = MediaItem.Builder()
    .setUri(url)
    .apply { if (url.contains(".m3u8", ignoreCase = true)) setMimeType(MimeTypes.APPLICATION_M3U8) }
    .build()

@Composable
fun PlayerScreen(play: Play, onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val live = play is LivePlay
    val player = remember { buildPlayer(context, live) }
    val count = when (play) {
        is LivePlay -> play.channels.size
        is VodPlay -> play.items.size
    }
    var index by remember {
        mutableIntStateOf(
            when (play) {
                is LivePlay -> play.index
                is VodPlay -> play.index
            }
        )
    }
    var status by remember { mutableStateOf<String?>(null) }
    var showList by remember { mutableStateOf(false) }
    var banner by remember { mutableIntStateOf(1) } // changes to show the live banner again
    var bannerOn by remember { mutableStateOf(true) }
    var view by remember { mutableStateOf<RajaPlayerView?>(null) }
    var retries by remember { mutableIntStateOf(0) }

    fun saveVod() {
        val p = play as? VodPlay ?: return
        val entry = p.items.getOrNull(index) ?: return
        val dur = player.duration
        val pos = player.currentPosition
        if (dur <= 0 || dur == C.TIME_UNSET) return
        if (pos > dur * 0.95) Repo.clearResume(entry.key)
        else if (pos > 10_000) {
            Repo.saveResume(Resume(entry.key, entry.title, entry.poster, entry.url, pos, dur, System.currentTimeMillis(), entry.showId))
        }
    }

    fun switchTo(i: Int) {
        if (count == 0) return
        saveVod()
        index = ((i % count) + count) % count
        bannerOn = true
        banner++
    }

    // A new channel, film or episode.
    LaunchedEffect(index) {
        retries = 0
        status = null
        when (play) {
            is LivePlay -> {
                val ch = play.channels[index]
                Repo.store.lastChannel = ch.id
                player.setMediaItem(item(ch.url))
                player.prepare()
                player.playWhenReady = true
            }
            is VodPlay -> {
                val entry = play.items[index]
                player.setMediaItem(item(entry.url))
                val saved = Repo.store.resumeOf(entry.key)
                if (saved != null && saved.positionMs > 30_000 && saved.positionMs < saved.durationMs * 0.95) {
                    player.seekTo(saved.positionMs)
                }
                player.prepare()
                player.playWhenReady = true
            }
        }
    }

    // Where a film stopped, every ten seconds.
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000)
            if (player.isPlaying) saveVod()
        }
    }

    LaunchedEffect(banner) {
        if (bannerOn) {
            delay(5_000)
            bannerOn = false
        }
    }

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_BUFFERING -> if (status == null) status = "جارٍ التحميل…"
                    Player.STATE_READY -> {
                        status = null
                        retries = 0
                    }
                    Player.STATE_ENDED -> {
                        val p = play as? VodPlay
                        if (p != null) {
                            p.items.getOrNull(index)?.let { Repo.clearResume(it.key) }
                            if (index + 1 < p.items.size) switchTo(index + 1) else onExit()
                        } else {
                            // A live stream that ended: open it again.
                            player.prepare()
                        }
                    }
                    else -> {}
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                retries++
                if (!live && retries > 3) {
                    status = "ما قدرنا نشغّل هذا المحتوى. جرّب مرة ثانية بعدين."
                    return
                }
                status = "انقطع الاتصال… يعيد المحاولة"
                val at = player.currentPosition
                scope.launch {
                    delay(if (retries <= 3) 1_500L else 5_000L)
                    if (!live && at > 0) player.seekTo(at)
                    player.prepare()
                    player.playWhenReady = true
                }
            }
        }
        player.addListener(listener)
        onDispose {
            saveVod()
            player.removeListener(listener)
            player.release()
        }
    }

    BackHandler(enabled = showList) {
        showList = false
        view?.requestFocus()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                RajaPlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    this.player = player
                    keepScreenOn = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    setShowSubtitleButton(true)
                    setShowNextButton(false)
                    setShowPreviousButton(false)
                    controllerAutoShow = !live
                    controllerShowTimeoutMs = 4_000
                    isFocusable = true
                    isFocusableInTouchMode = true
                    view = this
                    requestFocus()
                }
            },
            update = { v ->
                v.onKey = keys@{ e ->
                    if (e.action != KeyEvent.ACTION_DOWN) return@keys false
                    if (e.keyCode == KeyEvent.KEYCODE_BACK && v.isControllerFullyVisible) {
                        v.hideController()
                        return@keys true
                    }
                    if (!live || v.isControllerFullyVisible) return@keys false
                    when (e.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP -> {
                            switchTo(index - 1)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                            switchTo(index + 1)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            showList = true
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_INFO -> {
                            bannerOn = true
                            banner++
                            true
                        }
                        KeyEvent.KEYCODE_MENU -> {
                            // The player's own controls: sound and subtitle tracks.
                            v.showController()
                            true
                        }
                        else -> false
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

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

        if (play is LivePlay) {
            val ch = play.channels[index]
            if (bannerOn && !showList) LiveBanner(ch, Modifier.align(Alignment.BottomCenter))
            if (showList) {
                ChannelList(
                    play.channels, index,
                    Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(460.dp)
                ) { i ->
                    showList = false
                    if (i != index) switchTo(i)
                    view?.requestFocus()
                }
            }
        }
    }
}

private val clock = SimpleDateFormat("HH:mm", Locale.US)

@Composable
private fun LiveBanner(ch: Channel, modifier: Modifier) {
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
        Logo(ch.logo, 64.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text("${ch.num}  ${ch.name}", style = txt(22, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (now != null) {
                Text(
                    "الحين: ${now.title}  (${clock.format(Date(now.start))} - ${clock.format(Date(now.end))})",
                    style = txt(16, color = K.Accent), maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (next != null) {
                Text("بعده: ${clock.format(Date(next.start))} ${next.title}", style = txt(15, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("▲▼ تغيير القناة · OK قائمة القنوات · Menu الصوت والترجمة", style = txt(13, color = K.Text3))
        }
    }
}

@Composable
private fun ChannelList(channels: List<Channel>, current: Int, modifier: Modifier, onPick: (Int) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (current - 3).coerceAtLeast(0))
    val focus = remember { FocusRequester() }
    val guide by Repo.guide.collectAsState()
    LaunchedEffect(Unit) {
        repeat(5) {
            delay(80)
            runCatching { focus.requestFocus() }
        }
    }
    LazyColumn(
        modifier.background(Color(0xF00A0D1F)),
        state = state,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        itemsIndexed(channels, key = { _, c -> c.id }) { i, ch ->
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
                Text("${ch.num}", style = txt(14, color = K.Text3), modifier = Modifier.width(44.dp))
                Logo(ch.logo, 40.dp)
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
