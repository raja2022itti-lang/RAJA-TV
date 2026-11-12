package com.raja.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raja.tv.R
import com.raja.tv.data.Channel
import com.raja.tv.data.Panel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

/**
 * «جدول المباريات» as a channel of the list: it plays like the others (preview, full screen, up/down), but its
 * picture is drawn by the app from today's schedule instead of a stream. Nothing reaches the video player.
 */
/** The app's logo as a picture link, for the app's own channels in the lists, the guide bar and the player. */
val APP_LOGO = "android.resource://com.raja.tv/${R.mipmap.ic_launcher}"

object ScheduleChannel {
    const val ID = "*schedule"
    const val URL = "raja:schedule"

    fun channel() = Channel(ID, S.Schedule.t, APP_LOGO, "*", URL, null, 0)

    fun isIt(ch: Channel?) = ch?.url == URL

    /** Where it shows: the whole list and the sports categories (not the favourites or other categories). */
    fun belongsIn(categoryName: String?) =
        categoryName == null || Regex("sport|رياض|bein|ssc|ksa|كور|football|soccer|كأس|دوري", RegexOption.IGNORE_CASE)
            .containsMatchIn(categoryName)
}

private val RIYADH_TZ: TimeZone = TimeZone.getTimeZone("Asia/Riyadh")

/**
 * Today's matches, loaded on start, again every 5 minutes (scores) and when the day turns. A failure keeps
 * the last list; with none, [error] is set and it tries again after 30 seconds (or at once on [retry]).
 */
class FixtureFeed {
    var list by mutableStateOf<List<Panel.Fixture>?>(null)
    var error by mutableStateOf<String?>(null)
    var attempt by mutableIntStateOf(0)
    fun retry() {
        error = null
        attempt++
    }
}

@Composable
fun rememberFixtureFeed(): FixtureFeed {
    val feed = remember { FixtureFeed() }
    val now = rememberNow()
    val day = (now + 3 * 3600_000L) / 86_400_000L
    LaunchedEffect(feed.attempt, day) {
        while (true) {
            val wait = try {
                feed.list = withOwnChannels(Panel.fixtures())
                feed.error = null
                5 * 60_000L
            } catch (e: Exception) {
                if (feed.list == null) feed.error = com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t }
                30_000L
            }
            delay(wait)
        }
    }
    return feed
}

/**
 * The channel's picture: one match at a time in large (logos, names, time or score, competition, venue,
 * channels), turning every 8 seconds, the day's other matches running along the bottom, and the clock.
 * Sizes follow the box, so the same picture fits the small preview and the full screen.
 */
@Composable
fun ScheduleBroadcast(modifier: Modifier = Modifier) {
    val feed = rememberFixtureFeed()
    val now = rememberNow()
    BoxWithConstraints(
        modifier
            .background(Color(0xFF070708))
            .background(Brush.radialGradient(listOf(K.Accent.copy(alpha = 0.20f), Color.Transparent), radius = 1400f))
    ) {
        // 1 at full screen (960dp wide), smaller in the preview.
        val u = (maxWidth.value / 960f).coerceIn(0.3f, 1.6f)
        fun d(v: Float): Dp = (v * u).dp
        fun t(v: Float) = (v * u).toInt().coerceAtLeast(8)
        val list = feed.list
        Column(Modifier.fillMaxSize().padding(horizontal = d(40f), vertical = d(26f))) {
            // Top: the channel's name and the time in Saudi Arabia.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.mipmap.ic_launcher), null, Modifier.size(d(54f)).clip(RoundedCornerShape(d(12f))))
                Spacer(Modifier.width(d(14f)))
                Column(Modifier.weight(1f)) {
                    Text(S.Schedule.t, style = txt(t(30f), true, K.Accent), maxLines = 1)
                    Text(S.ScheduleRowSub.t, style = txt(t(15f), color = K.Text2), maxLines = 1)
                }
                Text(
                    SimpleDateFormat("h:mm a", Lang.locale).apply { timeZone = RIYADH_TZ }.format(Date(now)),
                    style = txt(t(30f), true), maxLines = 1
                )
            }
            Spacer(Modifier.height(d(18f)))
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    list == null && feed.error != null -> Center("⚠️", S.ScheduleFailed.t, S.ScheduleRetrying.t, ::t)
                    list == null -> Center("⚽", S.Loading.t, null, ::t)
                    list.isEmpty() -> Center("⚽", S.ScheduleEmpty.t, null, ::t)
                    else -> Rotation(list, ::d, ::t)
                }
            }
            if (!list.isNullOrEmpty()) {
                Spacer(Modifier.height(d(14f)))
                Ticker(list, ::d, ::t)
            }
        }
    }
}

@Composable
private fun Center(icon: String, title: String, detail: String?, t: (Float) -> Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(icon, style = txt(t(60f)))
        Text(title, style = txt(t(30f), true), textAlign = TextAlign.Center)
        detail?.let { Text(it, style = txt(t(18f), color = K.Text2), textAlign = TextAlign.Center) }
    }
}

/** The large match, turning every 8 seconds: live ones first, then those still to come, then the finished. */
@Composable
private fun Rotation(list: List<Panel.Fixture>, d: (Float) -> Dp, t: (Float) -> Int) {
    val order = remember(list) {
        list.sortedWith(compareBy<Panel.Fixture> { when (it.state) { "in" -> 0; "pre" -> 1; else -> 2 } }.thenBy { it.time })
    }
    var i by remember(order) { mutableIntStateOf(0) }
    LaunchedEffect(order) {
        while (true) {
            delay(8_000)
            i = (i + 1) % order.size
        }
    }
    AnimatedContent(
        targetState = order[i.coerceIn(0, order.lastIndex)],
        transitionSpec = { (fadeIn() + slideInHorizontally { -it / 6 }) togetherWith fadeOut() },
        label = "match"
    ) { m -> BigMatch(m, "${i + 1} / ${order.size}", d, t) }
}

@Composable
private fun BigMatch(m: Panel.Fixture, count: String, d: (Float) -> Dp, t: (Float) -> Int) {
    val clock = remember { SimpleDateFormat("h:mm a", Lang.locale).apply { timeZone = RIYADH_TZ } }
    val live = m.state == "in"
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(d(28f)))
            .background(Color(0xFF121214))
            .padding(horizontal = d(30f), vertical = d(24f)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🏆  " + m.competition.ifBlank { S.NotAvailable.t }, style = txt(t(22f), true, K.Accent), maxLines = 1, modifier = Modifier.weight(1f))
            Text(count, style = txt(t(16f), color = K.Text3))
        }
        Spacer(Modifier.height(d(20f)))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BigTeam(m.home, Modifier.weight(1f), d, t)
            Column(Modifier.width(d(250f)), horizontalAlignment = Alignment.CenterHorizontally) {
                if (live || m.state == "post") {
                    Text("${m.home.score.ifBlank { "0" }}  -  ${m.away.score.ifBlank { "0" }}", style = txt(t(58f), true, if (live) K.Accent else K.Text))
                    Text(
                        if (live) "🔴 " + S.ScheduleLive.t + (if (m.detail.isNotBlank()) " · ${m.detail}" else "") else S.ScheduleEnded.t,
                        style = txt(t(18f), true, if (live) Color(0xFFFF5A5A) else K.Text2), maxLines = 1
                    )
                } else {
                    Text(clock.format(Date(m.time)), style = txt(t(50f), true, K.Accent), maxLines = 1)
                    Text(S.ScheduleKsaTime.t, style = txt(t(16f), color = K.Text2))
                }
            }
            BigTeam(m.away, Modifier.weight(1f), d, t)
        }
        Spacer(Modifier.height(d(22f)))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(14f))) {
            Fact("🏟️", m.venue, Modifier.weight(1f), d, t)
            Fact("📺", m.channels.joinToString(" · "), Modifier.weight(1f), d, t, highlight = true)
        }
    }
}

@Composable
private fun BigTeam(s: Panel.Side, modifier: Modifier, d: (Float) -> Dp, t: (Float) -> Int) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Badge(s, d(120f))
        Spacer(Modifier.height(d(12f)))
        Text(
            s.name.ifBlank { S.NotAvailable.t }, style = txt(t(30f), true), maxLines = 2,
            textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun Fact(icon: String, value: String, modifier: Modifier, d: (Float) -> Dp, t: (Float) -> Int, highlight: Boolean = false) {
    val known = value.isNotBlank()
    Text(
        "$icon  " + (if (known) value else S.NotAvailable.t),
        style = txt(t(20f), highlight && known, if (!known) K.Text3 else if (highlight) K.Accent else K.Text2),
        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(d(14f)))
            .background(Color(0xFF1C1C1F))
            .padding(horizontal = d(16f), vertical = d(12f))
    )
}

/** The bar along the bottom: every match of the day with its time (or score), running like a news ticker. */
@Composable
private fun Ticker(list: List<Panel.Fixture>, d: (Float) -> Dp, t: (Float) -> Int) {
    val clock = remember { SimpleDateFormat("h:mm a", Lang.locale).apply { timeZone = RIYADH_TZ } }
    val text = remember(list) {
        list.joinToString("     ⚽     ") { m ->
            val mid = if (m.state == "pre") clock.format(Date(m.time)) else "${m.home.score.ifBlank { "0" }}-${m.away.score.ifBlank { "0" }}"
            "${m.home.name} $mid ${m.away.name}"
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(d(14f)))
            .background(K.Accent),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "RAJA TV",
            style = txt(t(18f), true, Color.White),
            modifier = Modifier.background(Color(0xFF111111)).padding(horizontal = d(16f), vertical = d(10f))
        )
        Text(
            text,
            style = txt(t(19f), true, K.OnAccent).copy(letterSpacing = 0.sp),
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = d(12f))
                .basicMarquee(iterations = Int.MAX_VALUE, velocity = 70.dp)
        )
    }
}
