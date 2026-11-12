package com.raja.tv.ui

import android.app.ActivityManager
import android.os.Build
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.raja.tv.R
import com.raja.tv.data.Channel
import com.raja.tv.data.NewFeed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
 * How much movement this TV can take: the viewer's own setting first, then the device (a TV with little
 * memory or an old Android gets the light version: no 3D turn, no moving light, plain fades).
 */
@Composable
private fun rememberLite(): Boolean {
    val context = LocalContext.current
    val weak = remember {
        val am = context.getSystemService(ActivityManager::class.java)
        am == null || am.isLowRamDevice || am.memoryClass < 192 || Build.VERSION.SDK_INT < Build.VERSION_CODES.O
    }
    return weak || Ui.motion != Motion.FULL
}

/** One title's time on screen: long enough to read the name, its kind, season, episode and category. */
private const val HOLD_MS = 9_000L

/**
 * The channel's picture, in the manner of a cinema trailer: the title's real poster comes forward with a light
 * 3D turn, in front of the same poster large, soft and slowly moving; gold light drifts across; the name, then
 * its kind (or «حلقة جديدة» in gold), season and episode, and the server's category appear one after another.
 * Each title stays [HOLD_MS], then the next, over and over. A small RAJA TV logo stays in the corner.
 */
@Composable
fun NewBroadcast(modifier: Modifier = Modifier) {
    KeepFeedFresh()
    val entries by NewFeed.entries.collectAsState()
    val arrived by NewFeed.arrived.collectAsState()
    val dated by NewFeed.dated.collectAsState()
    val error by NewFeed.error.collectAsState()
    val now = rememberNow()
    val lite = rememberLite()
    // Just arrived first, then newest first.
    val order = remember(entries, arrived) { entries.sortedByDescending { it.key in arrived } }
    BoxWithConstraints(modifier.background(Color(0xFF050506))) {
        val u = (maxWidth.value / 960f).coerceIn(0.3f, 1.6f)
        fun d(v: Float): Dp = (v * u).dp
        fun t(v: Float) = (v * u).toInt().coerceAtLeast(8)
        var i by remember(order) { mutableIntStateOf(0) }
        LaunchedEffect(order) {
            while (order.isNotEmpty()) {
                delay(HOLD_MS)
                i = (i + 1) % order.size
            }
        }
        val current = order.getOrNull(i.coerceIn(0, (order.size - 1).coerceAtLeast(0)))
        when {
            !dated -> Message("🎬", S.NewNoDates.t, ::t)
            current == null && error != null -> Message("⚠️", S.NewOffline.t, ::t)
            current == null -> Message("🎬", S.Loading.t, ::t)
            else -> AnimatedContent(
                targetState = current,
                transitionSpec = { fadeIn(tween(if (lite) 400 else 900)) togetherWith fadeOut(tween(if (lite) 300 else 700)) },
                label = "title"
            ) { e -> Scene(e, e.key in arrived, now, lite, ::d, ::t) }
        }
        if (!lite) GoldLight()
        // The channel's mark, still, in the corner.
        Row(
            Modifier.align(Alignment.TopStart).padding(d(22f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(painterResource(R.mipmap.ic_launcher), null, Modifier.size(d(40f)).clip(RoundedCornerShape(d(10f))))
            Spacer(Modifier.width(d(10f)))
            Column {
                Text(S.NewArrivals.t, style = txt(t(15f), true, K.Accent), maxLines = 1)
                if (error != null) Text(S.NewOffline.t, style = txt(t(11f), color = Color(0xFFFF8A8A)), maxLines = 1)
            }
        }
    }
}

@Composable
private fun Message(icon: String, text: String, t: (Float) -> Int) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Text(icon, style = txt(t(56f)))
        Text(text, style = txt(t(24f), true), textAlign = TextAlign.Center)
    }
}

/** A soft gold light that drifts slowly over the picture, and a faint gold edge at the bottom. */
@Composable
private fun GoldLight() {
    val drift = rememberInfiniteTransition(label = "light")
    val x by drift.animateFloat(0.15f, 0.85f, infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Reverse), label = "x")
    val glow by drift.animateFloat(0.10f, 0.22f, infiniteRepeatable(tween(4_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow")
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(
                Brush.radialGradient(
                    listOf(K.Accent.copy(alpha = glow), Color.Transparent),
                    center = Offset(size.width * x, size.height * 0.05f),
                    radius = size.width * 0.55f
                )
            )
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, K.Accent.copy(alpha = 0.10f)), startY = size.height * 0.82f, endY = size.height)
            )
        }
    )
}

/** One title: the moving soft poster behind, the poster coming forward, and the texts one after another. */
@Composable
private fun Scene(e: NewFeed.Entry, justIn: Boolean, now: Long, lite: Boolean, d: (Float) -> Dp, t: (Float) -> Int) {
    val context = LocalContext.current
    // Behind: the same poster large, soft (loaded tiny and stretched, which blurs it on every Android), drifting.
    val bg = rememberInfiniteTransition(label = "bg")
    val zoom by bg.animateFloat(1.12f, if (lite) 1.12f else 1.28f, infiniteRepeatable(tween(HOLD_MS.toInt() + 2000, easing = LinearEasing), RepeatMode.Reverse), label = "zoom")
    val pan by bg.animateFloat(-1f, if (lite) -1f else 1f, infiniteRepeatable(tween(HOLD_MS.toInt() + 4000, easing = LinearEasing), RepeatMode.Reverse), label = "pan")
    AsyncImage(
        model = remember(e.poster) { ImageRequest.Builder(context).data(e.poster).size(36, 54).build() },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = zoom; scaleY = zoom
                translationX = pan * size.width * 0.03f
                alpha = 0.55f
            }
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.horizontalGradient(listOf(Color(0xF2050506), Color(0xB3050506), Color(0x66050506)))
        )
    )
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x99050506), Color.Transparent, Color(0xE6050506)))))

    // The steps of the entrance: poster, name, kind or «حلقة جديدة», season and episode, category, time.
    val poster = remember { Animatable(0f) }
    val steps = remember { List(5) { Animatable(0f) } }
    LaunchedEffect(Unit) {
        launch { poster.animateTo(1f, tween(if (lite) 500 else 1100, easing = FastOutSlowInEasing)) }
        steps.forEachIndexed { k, a ->
            launch {
                delay((if (lite) 150L else 450L) + k * (if (lite) 120L else 380L))
                a.animateTo(1f, tween(if (lite) 300 else 650, easing = FastOutSlowInEasing))
            }
        }
    }
    // While on screen the poster floats a little, so the picture is never still.
    val float = rememberInfiniteTransition(label = "float")
    val bob by float.animateFloat(-1f, if (lite) -1f else 1f, infiniteRepeatable(tween(3_200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")

    Row(
        Modifier.fillMaxSize().padding(start = d(70f), end = d(56f), top = d(70f), bottom = d(50f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .aspectRatio(2f / 3f)
                .graphicsLayer {
                    val p = poster.value
                    cameraDistance = 14f * density
                    rotationY = if (lite) 0f else (1f - p) * -28f + bob * 2.5f
                    rotationX = if (lite) 0f else bob * 1.2f
                    val s = 0.78f + 0.22f * p
                    scaleX = s; scaleY = s
                    translationY = bob * 5.dp.toPx()
                    alpha = p
                }
        ) {
            Picture(
                e.poster,
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(d(16f)))
                    .border(d(2f), Brush.linearGradient(listOf(K.Accent, Color(0xFF7A5A00), K.Accent)), RoundedCornerShape(d(16f)))
            )
            // A gold shine that crosses the poster once as it arrives.
            if (!lite) Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(d(16f)))
                    .drawBehind {
                        val p = poster.value
                        val x = size.width * (2.2f * p - 0.6f)
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.22f * (1f - p * 0.4f)), Color.Transparent),
                                start = Offset(x - size.width * 0.3f, 0f), end = Offset(x + size.width * 0.3f, size.height)
                            )
                        )
                    }
            )
        }
        Spacer(Modifier.width(d(54f)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(16f))) {
            if (justIn) Reveal(steps[0], lite) { Tag(S.NewArrived.t, Color(0xFFE5484D), Color.White, t, d) }
            Reveal(steps[0], lite) {
                Text(e.title, style = txt(t(54f), true), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (e.kind == "movie") {
                Reveal(steps[1], lite) { Tag(S.KindMovie.t, Color(0xFFEDEDED), K.OnAccent, t, d) }
            } else {
                Reveal(steps[1], lite) { GoldBadge(S.NewEpisode.t, lite, t, d) }
                Reveal(steps[2], lite) {
                    val known = e.season != null && e.episode != null
                    Text(
                        if (known) S.NewSeasonEpisode.f(e.season!!, e.episode!!) else S.NewEpisodeUnknown.t,
                        style = txt(t(if (known) 34f else 20f), known, if (known) Color.White else K.Text3)
                    )
                }
            }
            Reveal(steps[3], lite) {
                Text(
                    if (e.category.isNotBlank()) S.NewCategory.f(e.category) else S.NewCategoryUnknown.t,
                    style = txt(t(22f), color = if (e.category.isNotBlank()) Color(0xFFE6D8A8) else K.Text3),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Reveal(steps[4], lite) { Text(ago(e.added, now), style = txt(t(17f), color = K.Text2)) }
        }
    }
}

/** A text that rises into place and appears when its step comes. */
@Composable
private fun Reveal(step: Animatable<Float, *>, lite: Boolean, content: @Composable () -> Unit) {
    Box(
        Modifier.graphicsLayer {
            val p = step.value
            alpha = p
            translationY = if (lite) 0f else (1f - p) * 24.dp.toPx()
        }
    ) { content() }
}

@Composable
private fun Tag(text: String, bg: Color, fg: Color, t: (Float) -> Int, d: (Float) -> Dp) {
    Text(
        text, style = txt(t(19f), true, fg),
        modifier = Modifier.clip(RoundedCornerShape(d(8f))).background(bg).padding(horizontal = d(14f), vertical = d(5f))
    )
}

/** «حلقة جديدة» in gold, with light passing over it. */
@Composable
private fun GoldBadge(text: String, lite: Boolean, t: (Float) -> Int, d: (Float) -> Dp) {
    val shine = rememberInfiniteTransition(label = "shine")
    val x by shine.animateFloat(-0.5f, if (lite) -0.5f else 1.5f, infiniteRepeatable(tween(2_400, easing = LinearEasing)), label = "x")
    Text(
        "✦  $text",
        style = txt(t(26f), true, K.OnAccent),
        modifier = Modifier
            .clip(RoundedCornerShape(d(10f)))
            .background(Brush.linearGradient(listOf(Color(0xFFB8860B), K.Accent, Color(0xFFFFE680), K.Accent, Color(0xFFB8860B))))
            .drawBehind {
                val cx = size.width * x
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                        start = Offset(cx - size.height, 0f), end = Offset(cx + size.height, size.height)
                    )
                )
            }
            .padding(horizontal = d(18f), vertical = d(7f))
    )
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
