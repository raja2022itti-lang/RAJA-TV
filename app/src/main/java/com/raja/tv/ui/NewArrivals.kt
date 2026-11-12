package com.raja.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.data.Channel
import com.raja.tv.data.NewArrivals
import com.raja.tv.data.Repo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date

/** «جديد الأفلام والمسلسلات» in the channel list: OK opens its screen (it is not played). */
object NewChannel {
    const val ID = "*new"
    const val URL = "raja:new"

    fun channel() = Channel(ID, S.NewArrivals.t, "${com.raja.tv.data.Panel.url}/icon.png", "*", URL, null, 0)

    fun isIt(ch: Channel?) = ch?.url == URL
}

/** The app's own channels: drawn by the app, never given to the video player. */
fun isAppChannel(ch: Channel?) = ch?.url?.startsWith("raja:") == true

/**
 * The newest films and series of the customer's server, newest first, as poster cards. The list is the
 * one the app already keeps for this subscription; older than 12 hours, it is loaded again on opening.
 * When the server does not answer, the kept list stays with the time it was loaded and a retry button.
 */
@Composable
fun NewArrivalsScreen() {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val refreshing by Repo.refreshing.collectAsState()
    val now = rememberNow()
    val result = remember(catalog, Repo.store.showAdult) {
        NewArrivals.latest(
            catalog, Repo.hiddenCategoryIds(catalog.movieCats), Repo.hiddenCategoryIds(catalog.showCats), System.currentTimeMillis()
        )
    }
    var failed by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    fun reload() {
        if (Repo.refreshing.value) return
        failed = null
        scope.launch {
            try {
                Repo.refresh()
            } catch (e: Exception) {
                failed = com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t }
            }
        }
    }
    // On opening, and again while it stays open: loaded again once 12 hours have passed.
    LaunchedEffect(attempt) {
        while (true) {
            if (NewArrivals.due(Repo.catalog.value.loadedAt, System.currentTimeMillis())) reload()
            delay(10 * 60_000L)
        }
    }

    val first = remember { FocusRequester() }
    val stamp = remember(catalog.loadedAt, Lang.code) {
        SimpleDateFormat("EEEE d MMMM، h:mm a", Lang.locale).format(Date(catalog.loadedAt))
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(S.NewArrivals.t)
        AccentLine()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        refreshing -> S.NewUpdating.t
                        failed != null -> S.NewFailed.f(stamp)
                        else -> S.NewUpdated.f(stamp)
                    },
                    style = txt(14, failed != null, if (failed != null) Color(0xFFFF8A8A) else K.Text2),
                    maxLines = 1
                )
                failed?.let { Text(it, style = txt(12, color = K.Text3), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            if (failed != null || result.items.isEmpty()) {
                Btn(S.Retry.t, primary = failed != null) { attempt++; reload() }
            }
        }
        when {
            !result.dated -> Notice(S.NewNoDates.t)
            result.items.isEmpty() && refreshing -> Notice(S.Loading.t)
            result.items.isEmpty() -> Notice(S.NewEmpty.t)
            else -> {
                LaunchedEffect(Unit) {
                    repeat(5) {
                        delay(120)
                        runCatching { first.requestFocus() }
                    }
                }
                LazyVerticalGrid(
                    GridCells.Adaptive(132.dp),
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp, top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(result.items, key = { _, it -> it.id }) { i, it ->
                        ArrivalCard(it, now, if (i == 0) Modifier.focusRequester(first) else Modifier) {
                            it.movie?.let { m -> nav.go(Screen.MovieDetail(m)) }
                            it.show?.let { s -> nav.go(Screen.ShowDetail(s)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Notice(text: String) {
    Box(Modifier.fillMaxSize().padding(40.dp), contentAlignment = Alignment.Center) {
        Text(text, style = txt(18, color = K.Text2), textAlign = TextAlign.Center)
    }
}

/** A poster with its name, «فيلم» or «مسلسل», and when it came («حلقة جديدة» for a series). */
@Composable
private fun ArrivalCard(it: NewArrivals.Item, now: Long, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier) {
        Poster("", it.poster, if (it.isShow) S.NewEpisode.t else null, onClick = onClick)
        Spacer(Modifier.padding(top = 6.dp))
        Text(it.title, style = txt(14, true), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (it.isShow) S.KindSeries.t else S.KindMovie.t,
                style = txt(11, true, K.OnAccent),
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (it.isShow) K.Accent else Color(0xFFDDDDDD))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(ago(it.added, now), style = txt(11, color = K.Text3), maxLines = 1)
        }
    }
}

private fun ago(at: Long, now: Long): String {
    val h = ((now - at) / 3_600_000L).coerceAtLeast(0)
    return when {
        h < 1 -> S.AgoNow.t
        h < 24 -> S.AgoHours.f(h)
        h < 48 -> S.AgoYesterday.t
        else -> S.AgoDays.f(h / 24)
    }
}

/** What the preview box shows for «جديد الأفلام والمسلسلات»: the newest posters, and how to open it. */
@Composable
fun NewArrivalsPreview(modifier: Modifier = Modifier) {
    val catalog by Repo.catalog.collectAsState()
    val items = remember(catalog) {
        NewArrivals.latest(catalog, Repo.hiddenCategoryIds(catalog.movieCats), Repo.hiddenCategoryIds(catalog.showCats), System.currentTimeMillis(), 6).items
    }
    Column(
        modifier.background(Color(0xFF070708)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("🎬  " + S.NewArrivals.t, style = txt(20, true, K.Accent))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEach { Picture(it.poster, Modifier.weight(1f).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp))) }
        }
        Text(S.NewOpenHint.t, style = txt(14, color = K.Text2))
    }
}
