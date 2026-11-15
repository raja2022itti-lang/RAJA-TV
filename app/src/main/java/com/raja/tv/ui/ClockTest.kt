package com.raja.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.ExoPlayer
import com.raja.tv.data.Channel
import com.raja.tv.data.Repo
import com.raja.tv.player.FrameReader
import kotlinx.coroutines.delay

/**
 * «قناة اختبار ساعة المباراة»: the app's own channel for trying the score clock. It plays one of the customer's
 * own channels (the last one watched; ◀ ▶ change it) with the clock over it, and the remote's numbers fire test
 * events. Everything on it is marked as a test: no event here is a real match event.
 */
object ClockTestChannel {
    const val ID = "*clocktest"
    const val URL = "raja:clocktest"

    fun channel() = Channel(ID, S.ClockTestName.t, APP_LOGO, "*", URL, null, 0)
    fun isIt(ch: Channel?) = ch?.url == URL

    /** The channel played under the clock. */
    var source by mutableStateOf<Channel?>(null)
        private set
    /** Ask the server for HLS (.m3u8) instead of TS: HLS may carry the time each piece was made. */
    var hls by mutableStateOf(false)
        private set
    /** Test events waiting their turn (the remote's numbers). */
    val queue = mutableStateListOf<Int>()

    /** The customer's channel to play: the one picked, else the last one watched, else the first. */
    fun pick(): Channel? {
        source?.let { return it }
        val all = Repo.catalog.value.channels
        source = all.firstOrNull { it.id == Repo.store.lastChannel } ?: all.firstOrNull()
        return source
    }

    /** The next or previous channel in the same category. */
    fun step(d: Int) {
        val cur = pick() ?: return
        val same = Repo.catalog.value.channels.filter { it.categoryId == cur.categoryId }
        if (same.isEmpty()) return
        val i = same.indexOfFirst { it.id == cur.id }.coerceAtLeast(0)
        source = same[(i + d + same.size) % same.size]
    }

    fun toggleHls() { hls = !hls }

    /** The link played: as the server gives it, or its HLS form when asked for (Xtream: ".ts" → ".m3u8"). */
    fun urlOf(ch: Channel): String = if (hls && ch.url.endsWith(".ts", true)) ch.url.dropLast(3) + ".m3u8" else ch.url

    /** A number pressed on this channel (remotes that have them): 1-7 an event, 8 TS/HLS, 0 start again. */
    fun key(d: Int) { if (d == 8) toggleHls() else queue += d }

    /** The test menu (for remotes without numbers, like TCL): OK opens it, ▲ ▼ move, OK fires, Back closes. */
    var menu by mutableStateOf(false)
    var sel by mutableIntStateOf(0)
    val items = listOf(1, 2, 3, 4, 5, 6, 7, 8, 0)

    fun label(d: Int): String = when (d) {
        1 -> S.MenuGoalA.t; 2 -> S.MenuGoalB.t; 3 -> S.MenuRed.t; 4 -> S.MenuSecondYellow.t; 5 -> S.MenuOffside.t
        6 -> S.MenuVarStands.t; 7 -> S.MenuVarOff.t; 8 -> if (hls) S.MenuToTs.t else S.MenuToHls.t; else -> S.MenuReset.t
    }

    /** OK on this channel: opens the menu, or fires the chosen line. */
    fun ok() { if (!menu) menu = true else key(items[sel]) }
    fun move(d: Int) { sel = (sel + d + items.size) % items.size }
}

/** The channel's preview in the list: what it is and how to use it. */
@Composable
fun ClockTestPreview(modifier: Modifier = Modifier) {
    Box(modifier.background(Color(0xFF0B0B0D)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                ClockBar("TMA", "TMB", "0 - 0", "00:00")
            }
            Text(S.ClockTestIntro.t, color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 24.dp))
        }
    }
}

private fun mmssOf(sec: Long) = "%02d:%02d".format(sec / 60, sec % 60)

private class Shown(val kind: ClockEvent, val sub: String, val ar: String? = null, val gold: Boolean = false, val home: Boolean? = null)

/**
 * Over the test channel: a test match's clock, the test events, and what the app can tell about this stream's
 * timing (a real measurement only when the stream carries the time its pieces were made).
 */
@Composable
fun ClockTestOverlay(player: ExoPlayer, view: androidx.media3.ui.PlayerView?, modifier: Modifier = Modifier) {
    val started = remember { System.currentTimeMillis() }
    var now by remember { mutableLongStateOf(started) }
    var home by remember { mutableIntStateOf(0) }
    var away by remember { mutableIntStateOf(0) }
    val goals = remember { ArrayList<Boolean>() } // who scored each test goal, in order (VAR can take the last back)
    var card by remember { mutableStateOf<Shown?>(null) }
    var waiting by remember { mutableStateOf<String?>(null) }
    var corrected by remember { mutableLongStateOf(0L) }
    var measure by remember { mutableStateOf(S.TestMeasuring.t) }
    var measured by remember { mutableStateOf(false) }
    var buffer by remember { mutableStateOf("") }
    var screenClock by remember { mutableStateOf<String?>(null) }

    // The test events, one after another.
    LaunchedEffect(Unit) {
        ClockTestChannel.queue.clear()
        ClockTestChannel.menu = false
        while (true) {
            val k = ClockTestChannel.queue.removeFirstOrNull()
            if (k == null) { delay(150); continue }
            suspend fun show(s: Shown, ms: Long) { card = s; delay(ms); card = null; delay(450) }
            when (k) {
                1, 2 -> {
                    val isHome = k == 1
                    // As the real clock does when the channel's clock cannot be read: held by the manual delay.
                    val hold = Repo.store.clockDelay
                    for (left in hold downTo 1) { waiting = S.TestGoalHeld.f(left); delay(1_000) }
                    waiting = null
                    show(Shown(ClockEvent.GOAL, if (isHome) S.TestHome.t else S.TestAway.t, home = isHome), 2_600)
                    goals += isHome
                    if (isHome) home++ else away++
                }
                3 -> show(Shown(ClockEvent.RED, S.TestSentOff.f(S.TestHome.t)), 4_000)
                4 -> {
                    show(Shown(ClockEvent.SECOND_YELLOW, S.TestRedAndOff.t), 2_600)
                    show(Shown(ClockEvent.RED, S.TestSentOff.f(S.TestAway.t)), 3_400)
                }
                5 -> show(Shown(ClockEvent.OFFSIDE, S.TestAttackOff.t), 3_500)
                6, 7 -> {
                    card = Shown(ClockEvent.VAR, S.TestReviewing.t)
                    delay(4_000)
                    val keep = k == 6
                    card = Shown(ClockEvent.VAR, if (keep) S.TestGoalStands.t else S.TestGoalOff.t, gold = true)
                    if (!keep && goals.isNotEmpty()) {
                        if (goals.removeAt(goals.size - 1)) home-- else away--
                        corrected = System.currentTimeMillis()
                    }
                    delay(3_200); card = null; delay(450)
                }
                0 -> { home = 0; away = 0; goals.clear(); card = null }
            }
        }
    }
    // Every second: the test clock and what the stream itself says about its timing.
    LaunchedEffect(player) {
        val window = Timeline.Window()
        while (true) {
            now = System.currentTimeMillis()
            val tl = player.currentTimeline
            val w = if (!tl.isEmpty && player.currentMediaItemIndex < tl.windowCount) tl.getWindow(player.currentMediaItemIndex, window) else null
            val stamped = w != null && w.windowStartTimeMs != C.TIME_UNSET
            val offset = player.currentLiveOffset
            measured = false
            measure = when {
                player.playbackState == androidx.media3.common.Player.STATE_IDLE || w == null -> S.TestMeasuring.t
                !player.isCurrentMediaItemLive -> S.TestNotLive.t
                stamped && offset != C.TIME_UNSET && offset >= 0 -> { measured = true; S.TestMeasured.f("%.1f".format(offset / 1000.0)) }
                else -> S.TestNoStamp.t
            }
            buffer = S.TestBuffer.f("%.1f".format((player.totalBufferedDuration) / 1000.0))
            delay(1_000)
        }
    }
    // The channel's own match clock in the picture (what the real score clock follows when it can read it).
    LaunchedEffect(view) {
        val rx = Regex("(?<!\\d)(\\d{1,3})\\s?[:.]\\s?([0-5]\\d)(?!\\d)")
        while (true) {
            delay(5_000)
            val lines = FrameReader.read(view) ?: continue
            screenClock = lines.firstNotNullOfOrNull { rx.find(it)?.value }
        }
    }

    val fs = if (Device.phone) 13.sp else 16.sp
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier) {
            Column(Modifier.align(Alignment.TopStart).padding(if (Device.phone) 10.dp else 28.dp).width(IntrinsicSize.Max)) {
                ClockBar("TMA", "TMB", "$home - $away", mmssOf((now - started) / 1000))
                AnimatedContent(
                    targetState = card,
                    transitionSpec = { (slideInHorizontally(tween(400)) { -it } + fadeIn(tween(250))) togetherWith (slideOutHorizontally(tween(350)) { -it } + fadeOut(tween(250))) },
                    label = "event"
                ) { s ->
                    if (s != null) EventCard(s.kind, s.sub, ar = s.ar, subGold = s.gold,
                        tint = when (s.home) { true -> Color(0xFF0E8A4A); false -> Color(0xFF0B6FB8); null -> null })
                }
                waiting?.let { ClockNote(it) }
                if (now - corrected < 6_000) ClockNote(S.ScoreFixed.t)
                // Never taken for a real match.
                ClockNote(S.TestBadge.t, ClockGold)
            }
            // What this stream allows: a real measurement, or why there is none.
            Column(
                Modifier.align(Alignment.TopEnd).padding(if (Device.phone) 10.dp else 28.dp).widthIn(max = 460.dp)
                    .background(Color(0xD90B0B0D), RoundedCornerShape(8.dp)).border(1.dp, ClockGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.End
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column {
                        Text(S.TestSyncTitle.t, color = ClockGold, fontSize = fs, fontWeight = FontWeight.Black)
                        Text(ClockTestChannel.source?.name.orEmpty() + "  •  " + (if (ClockTestChannel.hls) "HLS" else "TS"), color = Color.White, fontSize = fs * 0.8f)
                        Spacer(Modifier.height(6.dp))
                        Text(measure, color = if (measured) Color(0xFF5BD68A) else Color(0xFFFF8A8A), fontSize = fs * 0.85f, fontWeight = FontWeight.Bold)
                        Text(buffer, color = Color.White.copy(alpha = 0.75f), fontSize = fs * 0.75f)
                        Text(screenClock?.let { S.TestScreenClock.f(it) } ?: S.TestNoScreenClock.t, color = Color.White.copy(alpha = 0.75f), fontSize = fs * 0.75f)
                        Text(S.TestManual.f(Repo.store.clockDelay), color = Color.White.copy(alpha = 0.75f), fontSize = fs * 0.75f)
                    }
                }
            }
            // The test menu, or how to open it.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                if (ClockTestChannel.menu) {
                    Column(
                        Modifier.align(Alignment.BottomEnd).padding(if (Device.phone) 10.dp else 28.dp)
                            .background(Color(0xE60B0B0D), RoundedCornerShape(8.dp)).border(1.dp, ClockGold, RoundedCornerShape(8.dp))
                            .padding(8.dp).width(IntrinsicSize.Max)
                    ) {
                        Text(S.MenuTitle.t, color = ClockGold, fontSize = fs * 0.85f, fontWeight = FontWeight.Black, modifier = Modifier.padding(6.dp))
                        ClockTestChannel.items.forEachIndexed { i, d ->
                            val on = i == ClockTestChannel.sel
                            Text(
                                ClockTestChannel.label(d), color = if (on) Color.Black else Color.White, fontSize = fs * 0.85f, fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().background(if (on) ClockGold else Color.Transparent, RoundedCornerShape(5.dp)).padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Text(S.MenuHint.t, color = Color.White.copy(alpha = 0.7f), fontSize = fs * 0.65f, modifier = Modifier.padding(6.dp))
                    }
                } else {
                    Text(
                        S.MenuOpenHint.t, color = Color.White, fontSize = fs * 0.8f,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
                            .background(Color(0xCC000000), RoundedCornerShape(8.dp)).padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
