package com.raja.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.raja.tv.R
import com.raja.tv.data.Channel
import com.raja.tv.data.NewFeed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

/** «جديد الأفلام والمسلسلات» in the channel list: plays like a channel, drawn by the app (no stream). */
object NewChannel {
    const val ID = "*new"
    const val URL = "raja:new"

    fun channel() = Channel(ID, S.NewArrivals.t, "${com.raja.tv.data.Panel.url}/icon.png", "*", URL, null, 0)

    fun isIt(ch: Channel?) = ch?.url == URL
}

/** The app's own channels: drawn by the app, never given to the video player. */
fun isAppChannel(ch: Channel?) = ch?.url?.startsWith("raja:") == true

/** When the next check may run: shared by the preview and the full screen, so they do not both ask the server. */
private object Checks {
    @Volatile var nextAt = 0L
}

/**
 * Keeps the show up to date while it is on screen: the last show at once (even without a connection), built
 * again when older than 12 hours, and the server's films and series checked every 15 minutes (every minute
 * after a failure). New titles go in without stopping anything.
 */
@Composable
private fun KeepFeedFresh() {
    LaunchedEffect(Unit) {
        NewFeed.load()
        if (NewFeed.entries.value.isEmpty() || System.currentTimeMillis() - NewFeed.builtAt.value >= NewFeed.REBUILD_MS) {
            runCatching { NewFeed.build() }
        }
        while (true) {
            val wait = Checks.nextAt - System.currentTimeMillis()
            if (wait > 0) delay(wait)
            if (System.currentTimeMillis() < Checks.nextAt) continue
            Checks.nextAt = System.currentTimeMillis() + NewFeed.POLL_MS
            try {
                NewFeed.check()
            } catch (e: Exception) {
                NewFeed.error.value = com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t }
                Checks.nextAt = System.currentTimeMillis() + NewFeed.RETRY_MS
                if (NewFeed.entries.value.isEmpty()) runCatching { NewFeed.build() }
            }
        }
    }
}

/**
 * The channel's picture: one title at a time in large (poster, name, film or series, season and episode,
 * the server's category, when it came), turning every 7 seconds and starting again from the newest, with
 * the next ones along the bottom. Sizes follow the box: the same picture fits the preview and full screen.
 */
@Composable
fun NewBroadcast(modifier: Modifier = Modifier) {
    KeepFeedFresh()
    val entries by NewFeed.entries.collectAsState()
    val arrived by NewFeed.arrived.collectAsState()
    val dated by NewFeed.dated.collectAsState()
    val error by NewFeed.error.collectAsState()
    val checked by NewFeed.checkedAt.collectAsState()
    val now = rememberNow()
    // Just arrived first, then newest first.
    val order = remember(entries, arrived) { entries.sortedByDescending { it.key in arrived } }
    BoxWithConstraints(modifier.background(Color(0xFF070708))) {
        val u = (maxWidth.value / 960f).coerceIn(0.3f, 1.6f)
        fun d(v: Float): Dp = (v * u).dp
        fun t(v: Float) = (v * u).toInt().coerceAtLeast(8)
        var i by remember(order) { mutableIntStateOf(0) }
        LaunchedEffect(order) {
            while (order.isNotEmpty()) {
                delay(7_000)
                i = (i + 1) % order.size
            }
        }
        val current = order.getOrNull(i.coerceIn(0, (order.size - 1).coerceAtLeast(0)))
        // The poster again, faint and large, behind everything.
        if (current != null) {
            Picture(current.poster, Modifier.fillMaxSize().alpha(0.16f))
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xCC070708), Color(0xF2070708), Color(0xFF070708)))
            )
        )
        Column(Modifier.fillMaxSize().padding(horizontal = d(40f), vertical = d(24f))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.mipmap.ic_launcher), null, Modifier.size(d(52f)).clip(RoundedCornerShape(d(12f))))
                Spacer(Modifier.width(d(14f)))
                Column(Modifier.weight(1f)) {
                    Text(S.NewArrivals.t, style = txt(t(30f), true, K.Accent), maxLines = 1)
                    Text(
                        if (error != null) S.NewOffline.t
                        else if (checked > 0) S.NewChecked.f(ago(checked, now)) else S.NewUpdating.t,
                        style = txt(t(14f), color = if (error != null) Color(0xFFFF8A8A) else K.Text2), maxLines = 1
                    )
                }
                Text(
                    SimpleDateFormat("h:mm a", Lang.locale).apply { timeZone = TimeZone.getDefault() }.format(Date(now)),
                    style = txt(t(28f), true), maxLines = 1
                )
            }
            Spacer(Modifier.height(d(16f)))
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    !dated -> Message("🎬", S.NewNoDates.t, ::t)
                    current == null && error != null -> Message("⚠️", S.NewOffline.t, ::t)
                    current == null -> Message("🎬", S.Loading.t, ::t)
                    else -> AnimatedContent(
                        targetState = current,
                        transitionSpec = {
                            (fadeIn(tween(600)) + scaleIn(tween(600), initialScale = 0.92f) + slideInHorizontally(tween(600)) { -it / 5 }) togetherWith
                                fadeOut(tween(300))
                        },
                        label = "title"
                    ) { e -> Slide(e, e.key in arrived, now, d = ::d, t = ::t) }
                }
            }
            if (order.size > 1) {
                Spacer(Modifier.height(d(14f)))
                Queue(order, i, ::d)
            }
        }
    }
}

@Composable
private fun Message(icon: String, text: String, t: (Float) -> Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(icon, style = txt(t(56f)))
        Text(text, style = txt(t(24f), true), textAlign = TextAlign.Center)
    }
}

@Composable
private fun Slide(e: NewFeed.Entry, justIn: Boolean, now: Long, d: (Float) -> Dp, t: (Float) -> Int) {
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Picture(
            e.poster,
            Modifier
                .fillMaxHeight()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(d(18f)))
                .border(d(3f), K.Accent, RoundedCornerShape(d(18f)))
        )
        Spacer(Modifier.width(d(36f)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(14f))) {
            Row(horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                if (justIn) Chip(S.NewArrived.t, Color(0xFFE5484D), Color.White, t)
                Chip(
                    if (e.kind == "movie") S.KindMovie.t else S.NewKindEpisode.t,
                    if (e.kind == "movie") Color(0xFFEEEEEE) else K.Accent, K.OnAccent, t
                )
            }
            Text(e.title, style = txt(t(46f), true), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (e.kind != "movie") {
                val se = if (e.season != null && e.episode != null) S.NewSeasonEpisode.f(e.season, e.episode) else S.NewEpisodeUnknown.t
                Text("📺  $se", style = txt(t(28f), e.season != null, if (e.season != null) K.Accent else K.Text3))
            }
            Text(
                "📁  " + if (e.category.isNotBlank()) S.NewCategory.f(e.category) else S.NewCategoryUnknown.t,
                style = txt(t(22f), color = if (e.category.isNotBlank()) K.Text else K.Text3), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text("🕒  " + ago(e.added, now), style = txt(t(20f), color = K.Text2))
        }
    }
}

@Composable
private fun Chip(text: String, bg: Color, fg: Color, t: (Float) -> Int) {
    Text(
        text, style = txt(t(18f), true, fg),
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

/** The next titles along the bottom, the one on screen marked in yellow. */
@Composable
private fun Queue(order: List<NewFeed.Entry>, at: Int, d: (Float) -> Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(d(10f))) {
        for (k in 0 until minOf(10, order.size)) {
            val e = order[(at + k) % order.size]
            Picture(
                e.poster,
                Modifier
                    .height(d(96f))
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(d(8f)))
                    .then(if (k == 0) Modifier.border(d(3f), K.Accent, RoundedCornerShape(d(8f))) else Modifier.alpha(0.7f))
            )
        }
    }
}

private fun ago(at: Long, now: Long): String {
    val m = ((now - at) / 60_000L).coerceAtLeast(0)
    return when {
        m < 2 -> S.AgoNow.t
        m < 60 -> S.AgoMinutes.f(m)
        m < 24 * 60 -> S.AgoHours.f(m / 60)
        m < 48 * 60 -> S.AgoYesterday.t
        else -> S.AgoDays.f(m / 1440)
    }
}
