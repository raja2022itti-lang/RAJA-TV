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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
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

private val gold = Color(0xffffc632)

@Composable
fun MatchHub() {
    var watching by remember { mutableStateOf(false) }
    if (!watching) {
        Column(Modifier.fillMaxSize()) {
            Button(onClick = { watching = true }) { Text("ملعب الأربعة") }
            Box(Modifier.weight(1f)) { MatchesScreen() }
        }
        return
    }
    BackHandler { watching = false }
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
    Column(Modifier.fillMaxSize().background(Color(0xff0c1220)).padding(8.dp)) {
        Text("RAJA TV    |    ملعب الأربعة    " + guide?.optString("league").orEmpty(), color = gold)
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
                Column(Modifier.weight(1f).padding(8.dp), horizontalAlignment = Alignment.End) {
                    Text("ترتيب الفرق", color = gold)
                    Text(guide?.optString("table").orEmpty(), color = Color.White)
                }
            }
        }
        Text(guide?.optString("news").orEmpty(), color = Color.White, maxLines = 1)
    }
}

@Composable
private fun Tile(slot: JSONObject?, audible: Boolean, select: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val path = slot?.optString("path").orEmpty()
    val rev = slot?.optString("rev").orEmpty()
    var focused by remember { mutableStateOf(false) }
    Box(modifier.padding(2.dp).background(Color.Black)
        .border(2.dp, if (focused) Color.White else if (audible) gold else Color.DarkGray)
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = select)) {
        if (path.isNotBlank()) key(rev) {
            val player = remember { ExoPlayer.Builder(context).build().apply { volume = if (audible) 1f else 0f } }
            val latestPath by rememberUpdatedState(path)
            var failures by remember { mutableIntStateOf(0) }
            DisposableEffect(player) {
                val listener = object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) { failures++ }
                    override fun onPlaybackStateChanged(state: Int) {
                        if (state == Player.STATE_ENDED) failures++
                    }
                }
                player.addListener(listener)
                onDispose { player.removeListener(listener); player.release() }
            }
            LaunchedEffect(player, failures) {
                if (failures > 0) delay(minOf(15000L, 2000L * failures))
                player.setMediaItem(MediaItem.fromUri(Panel.url + latestPath))
                player.prepare()
                player.play()
            }
            SideEffect { player.volume = if (audible) 1f else 0f }
            AndroidView(factory = { TextureView(it).also(player::setVideoTextureView) }, modifier = Modifier.fillMaxSize())
        } else Text("بانتظار البث", Modifier.align(Alignment.Center), color = Color.LightGray)
        Text((if (audible && path.isNotBlank()) "🔊  " else "") + slot?.optString("label").orEmpty(),
            Modifier.align(Alignment.BottomEnd).background(Color.Black.copy(alpha = .65f)).padding(4.dp), color = Color.White)
    }
}
