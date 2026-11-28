package com.raja.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.raja.tv.R
import com.raja.tv.data.Channel
import com.raja.tv.data.Panel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

/** The app's logo as a picture link, for the app's own channels in the lists, the guide bar and the player. */
val APP_LOGO = "android.resource://com.raja.tv/${R.mipmap.ic_launcher}"

/**
 * «جدول المباريات» as a channel of the list: it plays like the others (preview, full screen, up/down), but its
 * picture is drawn by the app from today's schedule instead of a stream. Nothing reaches the video player.
 */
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

/** The last list with the customer's own channel names put in (the same list again: no new matching). */
private var ownCache: Pair<List<Panel.Fixture>, List<Panel.Fixture>>? = null
private fun ownKept(list: List<Panel.Fixture>) = ownCache?.takeIf { it.first == list }?.second

@Composable
fun rememberFixtureFeed(): FixtureFeed {
    val feed = remember { FixtureFeed() }
    val now = rememberNow()
    // What was loaded before, at once (no waiting when moving between the preview and the full screen).
    // The kept list shows at once as it is; the customer's own channel names (matched in the TV guide, which
    // takes a while on a big guide) are put in after, and remembered for the next time the channel opens.
    LaunchedEffect(Unit) {
        if (feed.list == null) withContext(Dispatchers.IO) { runCatching { Panel.keptFixtures() }.getOrNull() }?.let { kept ->
            if (feed.list == null) feed.list = ownKept(kept) ?: kept
            if (ownKept(kept) == null) runCatching { withOwnChannels(kept) }.getOrNull()?.let { mine -> ownCache = kept to mine; if (feed.list === kept) feed.list = mine }
        }
    }
    val day = (now + 3 * 3600_000L) / 86_400_000L
    LaunchedEffect(feed.attempt, day) {
        while (true) {
            val wait = try {
                val got = Panel.fixtures()
                if (feed.list == null) feed.list = ownKept(got) ?: got
                feed.list = ownKept(got) ?: withOwnChannels(got).also { ownCache = got to it }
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

// ------------------------------------------------------------------ the show

/** One part of the show: the day's opening, one match in large, or a board of the next ones. */
private sealed interface Part {
    val key: String
    val ms: Long

    data class Intro(val count: Int) : Part {
        override val key = "intro"
        override val ms = 4_500L
    }

    data class One(val m: Panel.Fixture) : Part {
        override val key = "m:" + m.id
        // Long enough for the paper foot to build itself and be read.
        override val ms = 13_000L
    }

    data class Board(val list: List<Panel.Fixture>, val n: Int) : Part {
        override val key = "board:$n"
        override val ms = 7_000L
    }
}

/** Live first, then those to come, then the finished; a board of the next ones after every four. */
private fun partsOf(list: List<Panel.Fixture>): List<Part> {
    val order = list.sortedWith(compareBy<Panel.Fixture> { when (it.state) { "in" -> 0; "pre" -> 1; else -> 2 } }.thenBy { it.time })
    val out = ArrayList<Part>()
    out += Part.Intro(list.size)
    order.forEachIndexed { k, m ->
        out += Part.One(m)
        if ((k + 1) % 4 == 0 && k + 1 < order.size) out += Part.Board(order.drop(k + 1).take(6), k)
    }
    return out
}

private val clockFmt get() = SimpleDateFormat("h:mm a", Lang.locale).apply { timeZone = RIYADH_TZ }

/**
 * The channel's picture, in the manner of a sports broadcast: the day's opening (the date large in outlined
 * layers over gold stripes), then each match (the screen split on a gold slash in the teams' colours, their
 * names running large behind, the teams' logos landing in gold hexagons, the time or score, and a bar with
 * the venue and channel opening from the middle), and after every four a tilted board of the next ones.
 * Sizes follow the box, so the same picture fits the preview and the full screen.
 */
@Composable
fun ScheduleBroadcast(modifier: Modifier = Modifier) {
    val feed = rememberFixtureFeed()
    val lite = rememberLite()
    BoxWithConstraints(modifier.background(Color(0xFF07070A))) {
        val u = (maxWidth.value / 960f).coerceIn(0.3f, 1.6f)
        fun d(v: Float): Dp = (v * u).dp
        fun t(v: Float) = (v * u).toInt().coerceAtLeast(8)
        val list = feed.list
        when {
            list == null && feed.error != null -> Center("⚠️", S.ScheduleFailed.t, S.ScheduleRetrying.t, ::t)
            list == null -> Center("⚽", S.Loading.t, null, ::t)
            list.isEmpty() -> Center("⚽", S.ScheduleEmpty.t, null, ::t)
            else -> {
                val parts = remember(list) { partsOf(list) }
                var i by remember(parts.size) { mutableIntStateOf(0) }
                val part = parts[i.coerceIn(0, parts.lastIndex)]
                LaunchedEffect(part.key, parts.size) {
                    delay(part.ms)
                    i = (i + 1) % parts.size
                }
                AnimatedContent(
                    targetState = part,
                    contentKey = { it.key },
                    transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
                    label = "part"
                ) { p ->
                    when (p) {
                        is Part.Intro -> Intro(p.count, lite, ::d, ::t)
                        is Part.One -> OneMatch(p.m, lite, ::d, ::t)
                        is Part.Board -> Board(p.list, lite, ::d, ::t)
                    }
                }
            }
        }
        // The channel's mark, still, in the corner.
        Image(
            painterResource(R.mipmap.ic_launcher), null,
            Modifier.align(Alignment.TopStart).padding(d(18f)).size(d(42f)).clip(RoundedCornerShape(d(10f)))
        )
    }
}

@Composable
private fun Center(icon: String, title: String, detail: String?, t: (Float) -> Int) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Text(icon, style = txt(t(60f)))
        Text(title, style = txt(t(30f), true), textAlign = TextAlign.Center)
        detail?.let { Text(it, style = txt(t(18f), color = K.Text2), textAlign = TextAlign.Center) }
    }
}

/** 0→1 over [ms] after [wait], on entering (or at once when the TV is slow). */
@Composable
private fun enter(wait: Long, ms: Int, lite: Boolean): Animatable<Float, *> {
    val a = remember { Animatable(if (lite) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (lite) return@LaunchedEffect
        delay(wait)
        a.animateTo(1f, tween(ms, easing = FastOutSlowInEasing))
    }
    return a
}

// ------------------------------------------------------------------ 1. the day's opening

@Composable
private fun Intro(count: Int, lite: Boolean, d: (Float) -> Dp, t: (Float) -> Int) {
    val now = remember { System.currentTimeMillis() }
    val dayNum = remember { SimpleDateFormat("d", java.util.Locale.US).apply { timeZone = RIYADH_TZ }.format(Date(now)) }
    val dayName = remember { SimpleDateFormat("EEEE d MMMM", Lang.locale).apply { timeZone = RIYADH_TZ }.format(Date(now)) }
    val stripes = listOf(
        Triple(0.08f, K.Accent, 0L), Triple(0.21f, Color(0xFFB8860B), 80L), Triple(0.34f, Color(0xFF1D1D22), 160L),
        Triple(0.63f, K.Accent, 240L), Triple(0.76f, Color(0xFF7A5A00), 320L)
    )
    val anims = stripes.map { enter(it.third, 1000, lite) }
    val big = listOf(enter(350, 900, lite), enter(450, 900, lite), enter(550, 900, lite))
    val text = enter(1100, 700, lite)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF0B0B0D))) {
        val w = maxWidth
        val h = maxHeight
        stripes.forEachIndexed { k, (y, c, _) ->
            Box(
                Modifier
                    .offset(x = -w * 0.1f, y = h * y)
                    .width(w * 1.2f)
                    .height(h * 0.1f)
                    .graphicsLayer {
                        rotationZ = -8f
                        translationX = (1f - anims[k].value) * size.width
                    }
                    .background(c)
            )
        }
        // The day of the month, large, in three outlined layers (white, gold, dark gold).
        listOf(Color(0xFFB8860B) to 2f, K.Accent to 1f, Color.White to 0f).forEachIndexed { k, (c, off) ->
            Text(
                dayNum,
                style = txt(t(420f), true, c).copy(drawStyle = Stroke(width = d(5f).value * 2.6f)),
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = d(20f * off), y = d(18f * off))
                    .graphicsLayer {
                        val p = big[k].value
                        alpha = p
                        val s = 1.6f - 0.6f * p
                        scaleX = s; scaleY = s
                    }
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = d(60f), bottom = d(54f))
                .graphicsLayer { alpha = text.value; translationY = (1f - text.value) * 40f },
            horizontalAlignment = Alignment.End
        ) {
            Text(
                S.TodayMatches.t, style = txt(t(56f), true),
                modifier = Modifier.background(Color(0xFF050506)).padding(horizontal = d(20f), vertical = d(4f))
            )
            Spacer(Modifier.height(d(8f)))
            Text(
                "$dayName · " + S.ScheduleCount.f(count), style = txt(t(26f), true, Color(0xFF050506)),
                modifier = Modifier.background(K.Accent).padding(horizontal = d(20f), vertical = d(5f))
            )
        }
    }
}

// ------------------------------------------------------------------ 2. one match

private val Hexagon = GenericShape { s, _ ->
    moveTo(s.width / 2f, 0f)
    lineTo(s.width, s.height * 0.25f)
    lineTo(s.width, s.height * 0.75f)
    lineTo(s.width / 2f, s.height)
    lineTo(0f, s.height * 0.75f)
    lineTo(0f, s.height * 0.25f)
    close()
}

private val Slanted = GenericShape { s, _ ->
    moveTo(s.width * 0.04f, 0f)
    lineTo(s.width, 0f)
    lineTo(s.width * 0.96f, s.height)
    lineTo(0f, s.height)
    close()
}

private fun teamColor(hex: String, fallback: Color): Color = runCatching {
    val h = hex.removePrefix("#")
    if (h.length != 6) fallback else Color(0xFF000000 or h.toLong(16))
}.getOrDefault(fallback)

@Composable
private fun OneMatch(m: Panel.Fixture, lite: Boolean, d: (Float) -> Dp, t: (Float) -> Int) {
    val halves = enter(0, 700, lite)
    val slash = enter(550, 500, lite)
    val comp = enter(1100, 500, lite)
    val slam = enter(800, 550, lite)
    val names = enter(1250, 500, lite)
    val mid = enter(1400, 600, lite)
    // The teams' names, large and outlined, running slowly behind.
    val run = rememberInfiniteTransition(label = "run")
    val drift by run.animateFloat(0f, if (lite) 0f else 1f, infiniteRepeatable(tween(16_000, easing = LinearEasing), RepeatMode.Restart), label = "drift")
    // Home on the right (Arabic order), in its colour; away on the left.
    val home = teamColor(m.home.color, Color(0xFF0B3D91))
    val away = teamColor(m.away.color, Color(0xFF21304F))
    val live = m.state == "in"
    val played = m.state == "post"
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            val p = halves.value
            val sw = size.width
            val sh = size.height
            // Away: the left part, coming from the left.
            drawPath(
                Path().apply {
                    moveTo(-sw * (1 - p), 0f); lineTo(sw * 0.62f - sw * (1 - p), 0f)
                    lineTo(sw * 0.48f - sw * (1 - p), sh); lineTo(-sw * (1 - p), sh); close()
                },
                Brush.linearGradient(listOf(lerp(away, Color.Black, 0.35f), lerp(away, Color.Black, 0.75f)), Offset.Zero, Offset(sw * 0.6f, sh))
            )
            // Home: the right part, coming from the right.
            drawPath(
                Path().apply {
                    moveTo(sw * 0.52f + sw * (1 - p), 0f); lineTo(sw + sw * (1 - p), 0f)
                    lineTo(sw + sw * (1 - p), sh); lineTo(sw * 0.38f + sw * (1 - p), sh); close()
                },
                Brush.linearGradient(listOf(lerp(home, Color.Black, 0.35f), lerp(home, Color.Black, 0.75f)), Offset(sw, 0f), Offset(sw * 0.4f, sh))
            )
            // The gold slash between them, drawn from the middle.
            val s = slash.value
            val cx = sw * 0.5f
            drawLine(
                K.Accent,
                Offset(cx + sw * 0.07f * s, sh * (0.5f - 0.6f * s)), Offset(cx - sw * 0.07f * s, sh * (0.5f + 0.6f * s)),
                strokeWidth = 12f * (sw / 1280f)
            )
        }
        val ghost = (m.home.en.ifBlank { m.home.name } + " · " + m.away.en.ifBlank { m.away.name } + " · ").uppercase().repeat(3)
        Text(
            ghost,
            style = txt(t(170f), true, Color.White.copy(alpha = 0.16f)).copy(drawStyle = Stroke(width = 2.5f)),
            maxLines = 1, softWrap = false,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .graphicsLayer { translationX = -drift * size.width / 3f; alpha = halves.value }
        )
        // The competition on a gold slanted tag at the top.
        Text(
            m.competition.ifBlank { S.NotAvailable.t },
            style = txt(t(24f), true, Color(0xFF050506)), maxLines = 1,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = d(34f))
                .graphicsLayer { alpha = comp.value; translationY = (1f - comp.value) * -30f }
                .clip(Slanted)
                .background(K.Accent)
                .padding(horizontal = d(30f), vertical = d(7f))
        )
        // The teams in gold hexagons, landing from the sides.
        val float = rememberInfiniteTransition(label = "float")
        val bob by float.animateFloat(-1f, if (lite) -1f else 1f, infiniteRepeatable(tween(2_400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
        if (!lite) PaperConfetti()
        HexTeam(m.home, slam.value, names.value, fromRight = true, d, t, Modifier.align(Alignment.CenterEnd).padding(end = d(90f)).offset(y = d(-56f)), if (lite) 0f else bob)
        HexTeam(m.away, slam.value, names.value, fromRight = false, d, t, Modifier.align(Alignment.CenterStart).padding(start = d(90f)).offset(y = d(-56f)), if (lite) 0f else -bob)
        // The middle: time, or score when it has started.
        Column(
            Modifier
                .align(Alignment.Center)
                .offset(y = d(-86f))
                .graphicsLayer { val s = 0.3f + 0.7f * mid.value; scaleX = s; scaleY = s; alpha = mid.value },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (live || played) {
                Text("${m.home.score.ifBlank { "0" }} - ${m.away.score.ifBlank { "0" }}", style = txt(t(72f), true, if (live) K.Accent else Color.White))
                Text(
                    if (live) "🔴 " + S.ScheduleLive.t + (if (m.detail.isNotBlank()) " · ${m.detail}" else "") else S.ScheduleEnded.t,
                    style = txt(t(20f), true, if (live) Color(0xFFFF6B6B) else K.Text2), maxLines = 1
                )
            } else {
                // The time is on its paper card below; here the two sides face each other.
                Text("VS", style = txt(t(72f), true, K.Accent), maxLines = 1,
                    modifier = Modifier.graphicsLayer { val s = 1f + 0.06f * (bob + 1f); scaleX = s; scaleY = s })
                Text(S.ScheduleKsaTime.t + "  " + clockFmt.format(Date(m.time)), style = txt(t(17f), color = Color(0xFFDDDDDD)), maxLines = 1)
            }
            // The commentator, when the panel knows it (Arabic channels).
            if (m.commentator.isNotBlank()) {
                Text(S.ScheduleCommentator.f(m.commentator), style = txt(t(18f), true, K.Accent), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            // The channels showing the match.
            if (m.channels.isNotEmpty()) {
                Text(S.ScheduleChannels.f(m.channels.distinct().take(3).joinToString(" · ")), style = txt(t(18f), true, Color.White),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = d(560f)))
            }
        }
        PaperFoot(m, lite, d, t)
    }
}

@Composable
private fun HexTeam(
    s: Panel.Side, landed: Float, named: Float, fromRight: Boolean, d: (Float) -> Dp, t: (Float) -> Int, modifier: Modifier,
    bob: Float = 0f,
) {
    Column(modifier.width(d(210f)), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(d(170f), d(192f))
                .graphicsLayer {
                    alpha = landed
                    val k = 1.4f - 0.4f * landed
                    scaleX = k; scaleY = k
                    translationX = (1f - landed) * (if (fromRight) 300f else -300f)
                    // Once landed it floats and tilts a little.
                    translationY = bob * 10.dp.toPx() * landed
                    rotationZ = bob * 4f * landed
                }
                .clip(Hexagon)
                .background(K.Accent),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.size(d(148f), d(168f)).clip(Hexagon).background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                var shown by remember(s.logo) { mutableStateOf(false) }
                if (!shown) Text(
                    s.code.ifBlank { s.name.take(3) }.take(4).uppercase(),
                    style = txt(t(44f), true, teamColor(s.color, Color(0xFF1D2F5E)).let { if (it.lum() > 0.8f) Color(0xFF1D2F5E) else it })
                )
                if (s.logo.isNotBlank()) AsyncImage(
                    model = s.logo, contentDescription = null, contentScale = ContentScale.Fit,
                    onSuccess = { shown = true }, onError = { shown = false },
                    modifier = Modifier.size(d(100f))
                )
            }
        }
        Spacer(Modifier.height(d(14f)))
        Text(
            s.name.ifBlank { S.NotAvailable.t }, style = txt(t(34f), true), maxLines = 2,
            textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer { alpha = named; translationY = (1f - named) * 30f }
        )
    }
}

private fun Color.lum() = 0.299f * red + 0.587f * green + 0.114f * blue

// ------------------------------------------------------------------ 3. the next ones on a tilted board

@Composable
private fun Board(list: List<Panel.Fixture>, lite: Boolean, d: (Float) -> Dp, t: (Float) -> Int) {
    val title = enter(0, 600, lite)
    val cards = list.indices.map { enter(400L + it * 150L, 800, lite) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF2A2208), Color(0xFF050506)), center = Offset(640f, 200f), radius = 1100f))
    ) {
        Text(
            S.ScheduleNext.t, style = txt(t(40f), true, K.Accent),
            modifier = Modifier.align(Alignment.TopEnd).padding(top = d(36f), end = d(60f))
                .graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 30f }
        )
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(top = d(50f))
                .graphicsLayer {
                    cameraDistance = 16f * density
                    rotationX = if (lite) 0f else 24f
                    rotationZ = if (lite) 0f else -5f
                },
            verticalArrangement = Arrangement.spacedBy(d(20f))
        ) {
            list.chunked(3).forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(d(20f))) {
                    row.forEachIndexed { c, m ->
                        val a = cards[r * 3 + c].value
                        MiniCard(m, d, t, Modifier.graphicsLayer {
                            alpha = a
                            val s = 1.5f - 0.5f * a
                            scaleX = s; scaleY = s
                            translationY = (1f - a) * -120f
                            rotationY = (1f - a) * 30f
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCard(m: Panel.Fixture, d: (Float) -> Dp, t: (Float) -> Int, modifier: Modifier) {
    val live = m.state == "in"
    Column(
        modifier
            .width(d(270f))
            .height(d(122f))
            .clip(RoundedCornerShape(d(14f)))
            .background(Brush.linearGradient(listOf(Color(0xFF18181C), Color(0xFF0D0D10))))
            .border(d(2f), if (live) Color(0xFFFF4D4D) else K.Accent.copy(alpha = 0.55f), RoundedCornerShape(d(14f)))
            .padding(horizontal = d(14f), vertical = d(10f)),
        verticalArrangement = Arrangement.spacedBy(d(4f))
    ) {
        Text(
            when (m.state) {
                "in" -> "🔴 ${S.ScheduleLive.t} ${m.home.score.ifBlank { "0" }} - ${m.away.score.ifBlank { "0" }}"
                "post" -> "${S.ScheduleEnded.t} ${m.home.score.ifBlank { "0" }} - ${m.away.score.ifBlank { "0" }}"
                else -> clockFmt.format(Date(m.time))
            },
            style = txt(t(24f), true, if (live) Color(0xFFFF6B6B) else K.Accent), maxLines = 1
        )
        Text("${m.home.name} × ${m.away.name}", style = txt(t(18f), true), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            m.competition + (if (m.channels.isNotEmpty()) " · " + m.channels.first() else "") +
                (if (m.commentator.isNotBlank()) " · 🎙️ " + m.commentator else ""),
            style = txt(t(13f), color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}
