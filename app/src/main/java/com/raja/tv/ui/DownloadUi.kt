package com.raja.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.data.Downloads
import com.raja.tv.data.Downloads.State
import com.raja.tv.data.Downloads.Why
import com.raja.tv.player.VodItem
import com.raja.tv.player.VodPlay
import kotlinx.coroutines.delay
import java.io.File

/** Bytes as the viewer reads them ("1.4 GB", "350 MB"). */
fun sizeText(b: Long): String = when {
    b >= 1L shl 30 -> String.format(Lang.locale, "%.1f %s", b / (1L shl 30).toDouble(), S.UnitGB.t)
    b >= 1L shl 20 -> String.format(Lang.locale, "%d %s", b / (1L shl 20), S.UnitMB.t)
    else -> String.format(Lang.locale, "%d %s", b / 1024, S.UnitKB.t)
}

fun whyText(w: Why): String = when (w) {
    Why.STREAM_ONLY -> S.DlWhyStream.t
    Why.NOT_A_FILE -> S.DlWhyNotFile.t
    Why.REFUSED -> S.DlWhyRefused.t
    Why.NOT_FOUND -> S.DlWhyGone.t
    Why.NO_SPACE -> S.DlWhySpace.t
    Why.NETWORK -> S.DlWhyNetwork.t
    Why.STORAGE -> S.DlWhyStorage.t
    Why.NONE -> ""
}

/** What an item is doing, in a few words. */
fun stateText(i: Downloads.Item): String = when (i.state) {
    State.QUEUED -> S.DlQueued.t
    State.RUNNING -> if (i.total > 0) S.DlRunning.f((i.progress * 100).toInt(), sizeText(i.done), sizeText(i.total)) else S.DlRunningNoSize.f(sizeText(i.done))
    State.PAUSED -> S.DlPaused.t + if (i.total > 0) "  ·  ${(i.progress * 100).toInt()}%" else ""
    State.WAITING -> S.DlWaiting.t
    State.DONE -> S.DlDone.f(sizeText(i.done))
    State.FAILED -> whyText(i.why)
}

/** The play link: the downloaded file when it is there (works without internet), else the server's. */
fun playUrl(key: String, url: String): String = Downloads.localFile(key)?.let { android.net.Uri.fromFile(it).toString() } ?: url

/**
 * The download button of a film or an episode: download, then its progress (pressing pauses), go on, or done.
 * Works with the remote and with a finger.
 */
@Composable
fun DownloadButton(item: Downloads.Item, modifier: Modifier = Modifier, small: Boolean = false) {
    val all by Downloads.items.collectAsState()
    val now = all.firstOrNull { it.key == item.key }
    val label = when (now?.state) {
        null -> S.DlStart.t
        State.QUEUED -> S.DlQueuedShort.t
        State.RUNNING -> if (now.total > 0) "⏸ ${(now.progress * 100).toInt()}%" else "⏸ ${sizeText(now.done)}"
        State.PAUSED, State.WAITING -> "▶ " + S.DlGoOn.t
        State.DONE -> S.DlDoneShort.t
        State.FAILED -> S.DlRetry.t
    }
    Btn(if (small) label.replace(S.DlStart.t, "⬇") else label, primary = now?.state == State.DONE, modifier = modifier) {
        when (now?.state) {
            null, State.FAILED -> Downloads.add(listOf(item))
            State.QUEUED, State.RUNNING -> Downloads.pause(item.key)
            State.PAUSED, State.WAITING -> Downloads.resume(item.key)
            State.DONE -> {}
        }
    }
}

/** «تحميلاتي»: everything downloaded or on its way, films then each series by season and episode. */
@Composable
fun DownloadsScreen() {
    val nav = LocalNav.current
    val all by Downloads.items.collectAsState()
    val free by Downloads.free.collectAsState()
    val list = remember(all) { Downloads.ordered(all) }
    val first = remember { FocusRequester() }
    LaunchedEffect(list.isNotEmpty()) {
        repeat(5) {
            delay(120)
            runCatching { first.requestFocus() }
        }
    }
    val used = all.filter { it.state == State.DONE }.sumOf { it.done }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(S.MyDownloads.t)
        AccentLine()
        Text(
            S.DlSpace.f(sizeText(free), sizeText(used)) + if (free < Downloads.MARGIN * 2) "  ·  " + S.DlLowSpace.t else "",
            style = txt(14, free < Downloads.MARGIN * 2, if (free < Downloads.MARGIN * 2) Color(0xFFFF8A8A) else K.Text2),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
        )
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(30.dp), contentAlignment = Alignment.Center) {
                Text(S.DlNone.t, style = txt(17, color = K.Text2))
            }
            return@Column
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            var lastGroup = ""
            list.forEachIndexed { n, i ->
                val group = if (i.isEpisode) "${i.showName} · " + S.SeasonN.f(i.season) else S.Movies.t
                if (group != lastGroup) {
                    lastGroup = group
                    item(key = "h:$group") { Text(group, style = txt(17, true, K.Accent), modifier = Modifier.padding(top = 8.dp)) }
                }
                item(key = i.key) { DlRow(i, if (n == 0) Modifier.focusRequester(first) else Modifier) {
                    val title = if (i.isEpisode) S.EpisodeTitle.f(i.showName.orEmpty(), i.season, i.episode) else i.title
                    nav.go(Screen.Player(VodPlay(listOf(VodItem(i.key, title, android.net.Uri.fromFile(File(i.file)).toString(), i.poster, i.showId)), 0)))
                } }
            }
        }
    }
}

@Composable
private fun DlRow(i: Downloads.Item, first: Modifier, play: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(K.Surface).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Picture(i.poster, Modifier.width(58.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (i.isEpisode) S.EpisodeN.f(i.episode) + if (i.title.isNotBlank() && i.title != i.showName) "  ·  ${i.title}" else "" else i.title,
                style = txt(16, true), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(stateText(i), style = txt(13, color = if (i.state == State.FAILED) Color(0xFFFF8A8A) else K.Text2), maxLines = 2)
            if (i.state != State.DONE && i.total > 0) {
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(K.Surface2)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(i.progress).background(K.Accent))
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (i.state) {
                State.DONE -> Btn(S.Play.t, primary = true, modifier = first) { play() }
                State.RUNNING, State.QUEUED -> Btn(S.DlPause.t, modifier = first) { Downloads.pause(i.key) }
                State.PAUSED, State.WAITING, State.FAILED -> Btn(S.DlGoOn.t, primary = true, modifier = first) { Downloads.resume(i.key) }
            }
            Btn(if (i.state == State.DONE) S.DlDelete.t else S.DlCancel.t) { Downloads.remove(i.key) }
        }
    }
}

/** The download of an episode of [show]. */
fun episodeDownload(show: com.raja.tv.data.Show, e: com.raja.tv.data.Episode) = Downloads.Item(
    "ep:${e.id}", e.title, e.image ?: show.poster, e.url, show.id, show.name, e.season, e.number
)
