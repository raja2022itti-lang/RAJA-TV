package com.raja.tv.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.raja.tv.data.Panel
import com.raja.tv.data.Repo
import com.raja.tv.data.ScoreSync
import com.raja.tv.player.FrameReader
import kotlinx.coroutines.delay

/** Matches being played now (for linking a channel by hand) and the links made, for this run of the app. */
object ScoreLink {
    val live = androidx.compose.runtime.mutableStateOf<List<Panel.Fixture>>(emptyList())
    val pinned = androidx.compose.runtime.mutableStateMapOf<String, String>()
}

/** The competition's colour on the score clock (RAJA TV's gold stays on the frame and the score). */
private fun accentOf(code: String): Color = when {
    code.startsWith("ksa") -> Color(0xFF0E8A4A)
    code.startsWith("eng") -> Color(0xFF3D195B)
    code.startsWith("esp") -> Color(0xFFE8590C)
    code.startsWith("ita") -> Color(0xFF0B6FB8)
    code.startsWith("ger") -> Color(0xFFC8102E)
    code.startsWith("fra") -> Color(0xFF13294B)
    code.startsWith("uefa.champions") -> Color(0xFF0A1F6B)
    code.startsWith("uefa") -> Color(0xFF1B3D8F)
    code.startsWith("caf") -> Color(0xFF007A3D)
    code.startsWith("afc") -> Color(0xFF00529B)
    code.startsWith("fifa") -> Color(0xFF326295)
    else -> Color(0xFF1C1C20)
}

private fun colorOf(hex: String, fallback: Color) =
    runCatching { Color(android.graphics.Color.parseColor("#" + hex.removePrefix("#"))) }.getOrDefault(fallback)

private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

private fun mmss(sec: Int) = "%d:%02d".format(sec / 60, sec % 60)

/**
 * RAJA TV's score clock over a live match: shown only when the channel on screen is one the schedule names for
 * a match being played (nothing is guessed). The score follows the viewer's own stream (see [ScoreSync]).
 */
@Composable
fun ScoreClockOverlay(channelName: String?, view: androidx.media3.ui.PlayerView?, modifier: Modifier = Modifier) {
    if (channelName == null || !Repo.store.scoreClock) return
    var fixture by remember(channelName) { mutableStateOf<Panel.Fixture?>(null) }
    val viewNow = androidx.compose.runtime.rememberUpdatedState(view)
    // The match on this channel, asked again every minute (the panel keeps the score and goals fresh).
    val pin = ScoreLink.pinned[channelName]
    LaunchedEffect(channelName, pin) {
        val want = norm(channelName)
        val opened = System.currentTimeMillis()
        var list: List<Panel.Fixture>? = null
        var askedAt = 0L
        while (true) {
            val now = System.currentTimeMillis()
            if (list == null || now - askedAt >= 60_000) {
                runCatching { withOwnChannels(Panel.fixtures(recent = true)) }.getOrNull()?.let { list = it }
                askedAt = now
            }
            // On now: as the schedule says, or by the clock (kicked off, under 2½ hours ago) when its state lags.
            val live = list.orEmpty().filter { f ->
                f.state == "in" || (f.state == "post" && now - f.time < 3 * 3600_000L) || (f.state == "pre" && now >= f.time && now - f.time < 150 * 60_000L)
            }
            ScoreLink.live.value = live.filter { it.state != "post" }
            // 0. Linked by hand to a match. 1. The schedule names this channel for the match.
            var found = ScoreLink.pinned[channelName]?.let { id -> live.firstOrNull { it.id == id } }
                ?: live.firstOrNull { f -> f.channels.any { norm(it) == want } }
            // 2. Otherwise the channel's own scoreboard names both teams ("POR 0-0 DEN"): that match, and no other.
            if (found == null && live.isNotEmpty()) {
                val text = FrameReader.read(viewNow.value)?.joinToString(" ")?.uppercase()
                if (text != null) {
                    val words = Regex("[A-Z]{3,}").findAll(text).map { it.value }.toSet()
                    fun named(sd: Panel.Side) = (sd.code.length >= 3 && sd.code.uppercase() in words) ||
                        (sd.en.length >= 4 && text.contains(sd.en.uppercase()))
                    found = live.filter { named(it.home) && named(it.away) }.singleOrNull()
                }
            }
            // Kept while its match is on (the channel's scoreboard is not always there to be read again).
            if (list != null) fixture = (found ?: fixture?.let { f -> live.firstOrNull { it.id == f.id } })?.let { f -> Panel.espnLive(f) ?: f }
            // Found: checked again with the schedule each minute. Not found: the picture is looked at often at
            // first, then now and then (a match can start later on this channel).
            delay(if (fixture != null) 60_000 else if (now - opened < 120_000) 10_000 else 45_000)
        }
    }
    val f = fixture ?: return
    ScoreClock(f, view, modifier)
}

@Composable
private fun ScoreClock(f: Panel.Fixture, view: androidx.media3.ui.PlayerView?, modifier: Modifier) {
    val sync = remember(f.id) { ScoreSync { Repo.store.clockDelay * 1000L } }
    // The source's score and status as they were each time (for when the goals cannot be timed one by one).
    val history = remember(f.id) { ArrayList<Triple<Long, Pair<Int, Int>, String>>() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var shownScore by remember(f.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var goal by remember(f.id) { mutableStateOf<Boolean?>(null) } // the side whose goal is being announced
    val minute = ScoreSync.minuteOf(f.detail)
    val source = (f.home.score.toIntOrNull() ?: 0) to (f.away.score.toIntOrNull() ?: 0)
    // The source lists every goal: timed one by one. Otherwise the whole score is shown late by the delay.
    val timed = f.goals.size == source.first + source.second

    LaunchedEffect(f) {
        val t = System.currentTimeMillis()
        sync.onGoals(t, f.goals, if (f.state == "in") minute else -1)
        history += Triple(t, source, f.detail)
        if (history.size > 40) history.removeAt(0)
    }
    // The channel's clock and score, read from the picture: often until it is known, then less.
    LaunchedEffect(f.id, view) {
        while (true) {
            val lines = FrameReader.read(view)
            val t = System.currentTimeMillis()
            if (lines != null) {
                sync.onClockRead(t, ScoreSync.clockIn(lines, minute))
                sync.onScoreRead(ScoreSync.scoreIn(lines))
            }
            delay(if (sync.channelClock(t) != null) 10_000 else 5_000)
        }
    }
    // Every second: what may be shown now.
    LaunchedEffect(f.id) {
        while (true) {
            now = System.currentTimeMillis()
            val target: Pair<Int, Int>
            var scorer: Boolean? = null
            if (timed) {
                val got = sync.release(now)
                got.lastOrNull()?.let { scorer = it.goal.home }
                val s = sync.shown()
                target = s.home to s.away
            } else {
                val late = history.lastOrNull { now - it.first >= Repo.store.clockDelay * 1000L }?.second ?: history.firstOrNull()?.second ?: (0 to 0)
                val before = shownScore
                if (before != null && (late.first > before.first || late.second > before.second)) scorer = late.first > before.first
                target = late
            }
            val before = shownScore
            if (before == null) shownScore = target
            else if (target != before) {
                if (scorer != null && Repo.store.goalAnim) {
                    goal = scorer
                    delay(2_600) // the announcement first, then the new score
                    goal = null
                }
                shownScore = target
            }
            delay(1_000)
        }
    }

    val clock = sync.channelClock(now)
    val late = history.lastOrNull { now - it.first >= Repo.store.clockDelay * 1000L }?.third ?: history.firstOrNull()?.third.orEmpty()
    val time = when {
        f.state == "post" -> S.FullTime.t
        clock != null -> mmss(clock)
        late.startsWith("HT", true) || late.contains("half", true) -> S.HalfTime.t
        else -> late.substringBefore(" ").ifBlank { "" }
    }
    val score = shownScore ?: (0 to 0)
    val phone = Device.phone
    val fs = if (phone) 13.sp else 18.sp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier) {
            Column(Modifier.align(Alignment.TopStart).padding(if (phone) 10.dp else 28.dp).width(IntrinsicSize.Max)) {
                // No live data yet (the match is on by the clock only): no score is shown rather than a wrong one.
                ClockBar(sideCode(f.home), sideCode(f.away), if (f.state == "pre") "–" else "${score.first} - ${score.second}", time)
                AnimatedVisibility(
                    visible = goal != null,
                    enter = slideInHorizontally(tween(400)) { -it } + fadeIn(tween(250)),
                    exit = slideOutHorizontally(tween(350)) { -it } + fadeOut(tween(250))
                ) {
                    val side = if (goal == true) f.home else f.away
                    EventCard(ClockEvent.GOAL, side.name, tint = colorOf(side.color, ClockGold), logo = side.logo)
                }
                // How the score is timed: by the channel's own clock, or by the manual delay (never shown as measured).
                ClockNote(if (clock != null) S.SyncOn.t else S.SyncManual.f(Repo.store.clockDelay))
                if (now - sync.correctedAt < 6_000) ClockNote(S.ScoreFixed.t)
            }
        }
    }
}

internal fun sideCode(s: Panel.Side) = s.code.ifBlank { s.name.take(3) }.uppercase()

internal val ClockGold = Color(0xFFFFD000)
private val ClockInk = Color(0xF20B0B0D)
private val CardRed = Color(0xFFFF3B4E)
private val CardYellow = Color(0xFFFFD000)

/** What a card under the clock announces. */
enum class ClockEvent { GOAL, RED, SECOND_YELLOW, OFFSIDE, VAR }

/** The clock: one flat bar between two gold lines, the falcon, home, score, away, time. */
@Composable
internal fun ClockBar(home: String, away: String, score: String, time: String) {
    val phone = Device.phone
    val h = if (phone) 30.dp else 40.dp
    val fs = if (phone) 13.sp else 18.sp
    val line = if (phone) 1.5.dp else 2.dp
    Column(Modifier.background(ClockInk)) {
        Box(Modifier.fillMaxWidth().height(line).background(ClockGold))
        Row(
            Modifier.height(h).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (phone) 10.dp else 16.dp)
        ) {
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.raja.tv.R.drawable.logo_mark), null, Modifier.size(h * 0.8f))
            Box(Modifier.width(1.dp).height(h * 0.55f).background(ClockGold))
            Text(home, color = Color.White, fontSize = fs, fontWeight = FontWeight.Bold)
            Text(score, color = ClockGold, fontSize = fs, fontWeight = FontWeight.Black)
            Text(away, color = Color.White, fontSize = fs, fontWeight = FontWeight.Bold)
            if (time.isNotBlank()) {
                Box(Modifier.width(1.dp).height(h * 0.55f).background(ClockGold))
                Text(time, color = Color.White, fontSize = fs, fontWeight = FontWeight.Bold)
            }
        }
        Box(Modifier.fillMaxWidth().height(line).background(ClockGold))
    }
}

/**
 * A card under the clock, as in design 19: its sign, the English title in gold, the Arabic title and [sub] on the
 * right. [tint]: the side's colour when known. [subGold]: a decision (VAR) shown in gold.
 */
@Composable
internal fun EventCard(kind: ClockEvent, sub: String, tint: Color? = null, logo: String = "", ar: String? = null, subGold: Boolean = false) {
    val phone = Device.phone
    val fs = if (phone) 13.sp else 18.sp
    val line = if (phone) 1.5.dp else 2.dp
    val icon = if (phone) 22.dp else 30.dp
    val (en, arTitle) = when (kind) {
        ClockEvent.GOAL -> "GOAL" to "هدف"
        ClockEvent.RED -> "RED CARD" to "بطاقة حمراء"
        ClockEvent.SECOND_YELLOW -> "SECOND YELLOW" to "إنذار ثانٍ"
        ClockEvent.OFFSIDE -> "OFFSIDE" to "تسلل"
        ClockEvent.VAR -> "VAR REVIEW" to "تقنية الفيديو"
    }
    val base = Color(0xFF141416)
    Column(Modifier.fillMaxWidth().padding(top = if (phone) 6.dp else 10.dp).background(ClockInk)) {
        Box(Modifier.fillMaxWidth().height(line).background(ClockGold))
        Row(
            Modifier.fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(base, base, (tint ?: base).copy(alpha = if (tint != null) 0.35f else 1f))))
                .padding(horizontal = 10.dp, vertical = if (phone) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                kind == ClockEvent.GOAL && logo.isNotBlank() -> AsyncImage(logo, null, Modifier.size(icon * 1.2f))
                kind == ClockEvent.RED -> Box(Modifier.width(icon * 0.7f).height(icon).background(CardRed))
                kind == ClockEvent.SECOND_YELLOW -> Box(Modifier.width(icon).height(icon)) {
                    Box(Modifier.width(icon * 0.6f).height(icon * 0.85f).align(Alignment.BottomStart).background(CardYellow))
                    Box(Modifier.width(icon * 0.6f).height(icon * 0.85f).align(Alignment.TopEnd).background(CardRed))
                }
                else -> Box(Modifier.height(icon).width(if (kind == ClockEvent.VAR) icon * 1.5f else icon).background(ClockGold), contentAlignment = Alignment.Center) {
                    Text(when (kind) { ClockEvent.OFFSIDE -> "!"; ClockEvent.VAR -> "VAR"; else -> "G" }, color = Color.Black, fontSize = fs * 0.85f, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(en, color = ClockGold, fontSize = fs * 1.05f, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f).widthIn(min = 24.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(ar ?: arTitle, color = Color.White, fontSize = fs * 1.05f, fontWeight = FontWeight.Black)
                if (sub.isNotBlank()) Text(sub, color = if (subGold) ClockGold else Color.White.copy(alpha = 0.85f), fontSize = fs * 0.7f, fontWeight = FontWeight.Bold)
            }
        }
        Box(Modifier.fillMaxWidth().height(line).background(ClockGold))
    }
}

/** A small line under the clock (how it is synced, a correction, a test label). */
@Composable
internal fun ClockNote(text: String, color: Color = Color.White.copy(alpha = 0.85f)) {
    val fs = if (Device.phone) 13.sp else 18.sp
    Text(text, color = color, fontSize = fs * 0.62f,
        modifier = Modifier.padding(top = 4.dp).background(Color(0x99000000)).padding(horizontal = 6.dp, vertical = 2.dp))
}
