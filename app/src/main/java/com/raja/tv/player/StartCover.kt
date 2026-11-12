package com.raja.tv.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

/**
 * True for a moment at the start of an H.265 stream (the 4K channels). A live stream joined in the middle
 * of a group of pictures gives some phones' decoders pictures that lean on ones they never got: pink and
 * green blocks for a second. The picture is kept covered for that second. Other streams are not covered,
 * and nothing in how the stream is loaded or decoded is changed.
 */
@Composable
fun rememberStartCover(player: ExoPlayer): Boolean {
    var cover by remember { mutableStateOf(false) }
    var starts by remember { mutableIntStateOf(0) }
    DisposableEffect(player) {
        var fresh = false
        val l = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                fresh = true
            }

            override fun onRenderedFirstFrame() {
                if (!fresh) return
                fresh = false
                if (player.videoFormat?.sampleMimeType == MimeTypes.VIDEO_H265) {
                    cover = true
                    starts++
                }
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l) }
    }
    LaunchedEffect(starts) {
        if (starts == 0) return@LaunchedEffect
        delay(1_000)
        cover = false
    }
    return cover
}
