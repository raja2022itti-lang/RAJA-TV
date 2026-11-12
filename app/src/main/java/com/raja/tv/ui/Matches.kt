package com.raja.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.data.Panel
import com.raja.tv.data.Repo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

/**
 * The channels from the customer's own list where the guide shows the match (their names, so they find them
 * in the list); the panel's channels when none of theirs does.
 */
internal suspend fun withOwnChannels(list: List<Panel.Fixture>): List<Panel.Fixture> = withContext(Dispatchers.Default) {
    val guide = Repo.guide.value
    if (guide.isEmpty()) return@withContext list
    val names = HashMap<String, String>()
    for (ch in Repo.catalog.value.channels) names.putIfAbsent(Repo.guideKey(ch), ch.name)
    list.map { f ->
        val mine = runCatching { Panel.channelsFromGuide(f, guide, { names[it] }) }.getOrDefault(emptyList())
        if (mine.isEmpty()) f else f.copy(channels = mine)
    }
}

private val RIYADH: TimeZone = TimeZone.getTimeZone("Asia/Riyadh")
private fun riyadhDay(now: Long) = (now + 3 * 3600_000L) / 86_400_000L

/**
 * «جدول المباريات»: the channel of the app's own that shows today's matches (Riyadh time) instead of a
 * stream. Loaded when opened, again when the day turns and every few minutes for the scores. Nothing is
 * guessed: a venue or channel the sources do not give is shown as «غير متوفر».
 */
@Composable
fun MatchesScreen() {
    var list by remember { mutableStateOf<List<Panel.Fixture>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val now = rememberNow()
    val day = riyadhDay(now)
    LaunchedEffect(attempt, day) {
        error = null
        while (true) {
            try {
                list = withOwnChannels(Panel.fixtures())
                error = null
            } catch (e: Exception) {
                // An old list stays on screen; with none, the message and the retry button.
                if (list == null) {
                    error = com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t }
                    return@LaunchedEffect
                }
            }
            delay(5 * 60_000L)
        }
    }
    val first = remember { FocusRequester() }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(S.Schedule.t)
        AccentLine()
        val got = list
        when {
            error != null && got == null -> Message(S.ScheduleFailed.t, error) { list = null; attempt++ }
            got == null -> Message(S.Loading.t, null, null)
            got.isEmpty() -> Message(S.ScheduleEmpty.t, null) { list = null; attempt++ }
            else -> {
                LaunchedEffect(Unit) {
                    repeat(5) {
                        delay(120)
                        runCatching { first.requestFocus() }
                    }
                }
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 40.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "count") {
                        Text(S.ScheduleCount.f(got.size), style = txt(15, color = K.Text2))
                    }
                    items(got, key = { it.id }) { m ->
                        FixtureCard(m, if (m === got.first()) Modifier.focusRequester(first) else Modifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(title: String, detail: String?, retry: (() -> Unit)?) {
    val focus = remember { FocusRequester() }
    if (retry != null) LaunchedEffect(Unit) {
        repeat(5) {
            delay(120)
            runCatching { focus.requestFocus() }
        }
    }
    Column(
        Modifier.fillMaxSize().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        Text("⚽", style = txt(44))
        Text(title, style = txt(20, true), textAlign = TextAlign.Center)
        detail?.let { Text(it, style = txt(14, color = K.Text2), textAlign = TextAlign.Center, maxLines = 2) }
        if (retry != null) Btn(S.Retry.t, primary = true, modifier = Modifier.focusRequester(focus), onClick = retry)
    }
}

/** One match: time (or score), both teams with their badges, then competition, venue and channels. */
@Composable
private fun FixtureCard(m: Panel.Fixture, modifier: Modifier) {
    val clock = remember { SimpleDateFormat("h:mm a", Lang.locale).apply { timeZone = RIYADH } }
    val live = m.state == "in"
    val played = m.state == "post"
    Column(
        modifier
            .fillMaxWidth()
            .tvClick(RoundedCornerShape(14.dp), lift = false) {}
            .background(K.Surface)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TeamSide(m.home, Modifier.weight(1f), start = true)
            Column(Modifier.width(150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (live || played) {
                    Text("${m.home.score.ifBlank { "0" }} - ${m.away.score.ifBlank { "0" }}", style = txt(24, true, if (live) K.Accent else K.Text))
                    Text(
                        if (live) S.ScheduleLive.t + (if (m.detail.isNotBlank()) " · ${m.detail}" else "") else S.ScheduleEnded.t,
                        style = txt(12, true, if (live) Color(0xFFFF5A5A) else K.Text2),
                        maxLines = 1
                    )
                } else {
                    Text(clock.format(Date(m.time)), style = txt(22, true, K.Accent), maxLines = 1)
                    Text(S.ScheduleKsaTime.t, style = txt(11, color = K.Text2))
                }
            }
            TeamSide(m.away, Modifier.weight(1f), start = false)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Info("🏆", m.competition, Modifier.weight(1f))
            Info("🏟️", m.venue, Modifier.weight(1f))
            Info("📺", m.channels.joinToString(" · "), Modifier.weight(1f), highlight = m.channels.isNotEmpty())
        }
    }
}

@Composable
private fun Info(icon: String, value: String, modifier: Modifier, highlight: Boolean = false) {
    val known = value.isNotBlank()
    Text(
        "$icon  " + (if (known) value else S.NotAvailable.t),
        style = txt(13, highlight, if (!known) K.Text2.copy(alpha = 0.6f) else if (highlight) K.Accent else K.Text2),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** A team: its name and an original badge (team colour + short code), not the club's official crest. */
@Composable
private fun TeamSide(t: Panel.Side, modifier: Modifier, start: Boolean) {
    Row(
        modifier,
        horizontalArrangement = if (start) Arrangement.Start else Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (start) Badge(t)
        Spacer(Modifier.width(12.dp))
        Text(
            t.name.ifBlank { S.NotAvailable.t },
            style = txt(18, true),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (start) TextAlign.Start else TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(Modifier.width(12.dp))
        if (!start) Badge(t)
    }
}

@Composable
internal fun Badge(t: Panel.Side, size: androidx.compose.ui.unit.Dp = 46.dp) {
    // The team's logo when it loads (kept by the image cache); its colour and short name until then or without one.
    var shown by remember(t.logo) { mutableStateOf(false) }
    val bg = if (shown) Color.White else colorOf(t.color) ?: K.Surface2
    val light = (0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue) > 0.6f
    Box(
        Modifier.size(size).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center
    ) {
        if (!shown) Text(
            t.code.ifBlank { t.name.take(3) }.take(4).uppercase(),
            style = txt((size.value * 0.28f).toInt(), true, if (light) Color.Black else Color.White),
            maxLines = 1
        )
        if (t.logo.isNotBlank()) coil.compose.AsyncImage(
            model = t.logo,
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            onSuccess = { shown = true },
            onError = { shown = false },
            modifier = Modifier.size(size * 0.74f)
        )
    }
}

private fun colorOf(hex: String): Color? = runCatching {
    val h = hex.removePrefix("#")
    if (h.length != 6) null else Color(0xFF000000 or h.toLong(16))
}.getOrNull()
