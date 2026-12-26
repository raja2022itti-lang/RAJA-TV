package com.raja.tv.ui

import android.view.TextureView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.raja.tv.data.Panel
import com.raja.tv.data.PanelDenied
import kotlinx.coroutines.delay
import org.json.JSONObject

private val gold = K.Accent

/** «ملعب الأربعة» on its own screen; its players stop while the app is out of sight. */
@Composable
fun FourScreen() {
    val lifecycle = (LocalContext.current as ComponentActivity).lifecycle
    var started by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ -> started = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    if (started) FourBoard()
}

@Composable
private fun FourBoard() {
    var guide by remember { mutableStateOf<JSONObject?>(null) }
    var error by remember { mutableStateOf("") }
    var audible by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            try {
                val next = Panel.fourMatches()
                guide = next
                error = ""
            } catch (e: PanelDenied) {
                guide = null
                error = e.message.orEmpty()
            } catch (e: java.io.IOException) {
                error = "تعذر الاتصال باللوحة"
            }
            delay(15000)
        }
    }
    Column(Modifier.fillMaxSize().background(K.Bg).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text("ملعب الأربعة   " + guide?.optString("league").orEmpty(), style = head(18, gold))
        if (error.isNotEmpty()) Text(error, color = Color.White)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth().weight(1f)) {
                Column(Modifier.weight(3f)) {
                    repeat(2) { row ->
                        Row(Modifier.fillMaxWidth().weight(1f)) {
                            repeat(2) { col ->
                                val i = row * 2 + col
                                val slot = guide?.optJSONArray("slots")?.optJSONObject(i)
                                Tile(slot, audible == i, { audible = i }, Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }
                }
                if (guide?.optString("table").orEmpty().isNotBlank()) Column(Modifier.weight(1f).padding(8.dp), horizontalAlignment = Alignment.End) {
                    if (guide?.optString("table").orEmpty().isNotBlank()) Text("ترتيب الفرق", style = head(15))
                    Text(guide?.optString("table").orEmpty(), color = Color.White)
                }
            }
        }
        Text(guide?.optString("news").orEmpty(), color = Color.White, maxLines = 1)
    }
}

@Composable
private fun Tile(slot: JSONObject?, audible: Boolean, select: () -> Unit, modifier: Modifier) {
    val path = slot?.optString("path").orEmpty()
    val target = Feed(slot?.optString("rev").orEmpty(), path, slot?.optString("label").orEmpty())
    var focused by remember { mutableStateOf(false) }
    Box(modifier.padding(4.dp).clip(CARD).background(if (path.isBlank()) K.Surface else Color.Black)
        .border(3.dp, if (focused) gold else Color.Transparent, CARD)
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = select)) {
        if (path.isBlank()) {
            Text("بانتظار البث", Modifier.align(Alignment.Center).padding(top = 74.dp), style = txt(14, color = K.Text3))
            BrandMark(Modifier.align(Alignment.Center).width(86.dp).height(56.dp).graphicsLayer { alpha = 0.35f })
        } else {
            var visible by remember { mutableStateOf<Feed?>(null) }
            val current = visible
            val layers = if (current != null && current.rev != target.rev) listOf(current, target) else listOf(target)
            for (feed in layers) key(feed.rev) {
                val front = feed.rev == visible?.rev
                FeedVideo(feed, audible && front, Modifier.fillMaxSize().zIndex(if (front) 1f else 0f)) {
                    visible = feed
                }
            }
            val label = if (current == null || current.rev == target.rev) target.label else current.label
            Text((if (audible) "🔊  " else "") + label,
                Modifier.align(Alignment.BottomEnd).zIndex(2f).background(Color.Black.copy(alpha = .65f)).padding(4.dp), color = Color.White)
        }
    }
}

private data class Feed(val rev: String, val path: String, val label: String)

@Composable
private fun FeedVideo(feed: Feed, audible: Boolean, modifier: Modifier, onReady: () -> Unit) {
    val context = LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build().apply { volume = 0f } }
    val latest by rememberUpdatedState(feed)
    val promote by rememberUpdatedState(onReady)
    var retries by remember { mutableIntStateOf(0) }
    var rendered by remember { mutableStateOf(false) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() { rendered = true; promote() }
            override fun onPlayerError(error: PlaybackException) { retries++ }
            override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) retries++ }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.volume = 0f; player.release() }
    }
    LaunchedEffect(player, retries) {
        if (retries > 0) delay(minOf(15000L, 2000L * retries))
        rendered = false
        player.setMediaItem(MediaItem.fromUri(Panel.url + latest.path))
        player.prepare()
        player.play()
        delay(20000)
        if (!rendered) retries++
    }
    SideEffect { player.volume = if (audible) 1f else 0f }
    AndroidView(factory = { TextureView(it).also(player::setVideoTextureView) }, modifier = modifier)
}
