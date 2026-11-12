package com.raja.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.raja.tv.data.Panel
import com.raja.tv.data.Repo
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

// The paper's colours, inside RAJA TV's black and gold.
private val Cream = Color(0xFFEFE3C4)
private val Ink = Color(0xFF1A1408)
private val DarkGold = Color(0xFFB8860B)
private val Pop = CubicBezierEasing(0.3f, 1.35f, 0.5f, 1f)

/** A card of torn paper: uneven along the top and the bottom. */
private val Torn = GenericShape { s, _ ->
    val top = floatArrayOf(.04f, 0f, .03f, 0f, .02f, 0f, .03f, 0f, .02f, 0f, .03f, 0f)
    val bottom = floatArrayOf(1f, .97f, 1f, .97f, 1f, .97f, 1f, .97f, 1f, .97f, 1f, .96f)
    moveTo(0f, s.height * top[0])
    for (k in 1 until top.size) lineTo(s.width * k / (top.size - 1), s.height * top[k])
    for (k in bottom.indices) lineTo(s.width * (1f - k.toFloat() / (bottom.size - 1)), s.height * bottom[k])
    close()
}

/** 0→1 over [ms] after [wait] with a little overshoot; already 1 on a slow TV. */
@Composable
private fun rise(wait: Long, ms: Int, lite: Boolean, pop: Boolean = true): Animatable<Float, *> {
    val a = remember { Animatable(if (lite) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (lite) return@LaunchedEffect
        delay(wait)
        a.animateTo(1f, tween(ms, easing = if (pop) Pop else FastOutSlowInEasing))
    }
    return a
}

/**
 * The foot of a match's picture, as a paper world that builds itself: a strip of paper unrolls, a paper crowd
 * stands up on it, then three cards stand up one after another (the channel with its logo, the stadium, the
 * time), the pieces inside each put themselves together, and the cards go on swinging from their gold pins.
 * Calm in pace; on a slow TV everything is simply there, still.
 */
@Composable
fun BoxScope.PaperFoot(m: Panel.Fixture, lite: Boolean, d: (Float) -> Dp, t: (Float) -> Int) {
    val base = rise(1600, 1400, lite, pop = false)
    val crowd = rise(2600, 1200, lite)
    val swing = rememberInfiniteTransition(label = "swing")
    val sway by swing.animateFloat(-5f, if (lite) -5f else 5f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sway")
    val blink by swing.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "blink")
    val turn by swing.animateFloat(0f, 360f, infiniteRepeatable(tween(12_000, easing = LinearEasing)), label = "turn")

    // The strip of paper on the floor, unrolling from the middle.
    Canvas(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = d(24f)).height(d(60f))
            .graphicsLayer { scaleX = base.value }
    ) {
        val p = Path().apply {
            val peaks = 14
            moveTo(0f, size.height * 0.3f)
            for (k in 1..peaks) lineTo(size.width * k / peaks, size.height * (if (k % 2 == 0) 0.3f else 0.12f))
            lineTo(size.width, size.height); lineTo(0f, size.height); close()
        }
        drawPath(p, Cream)
    }
    // The paper crowd, standing up behind the cards.
    Canvas(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = d(34f)).padding(bottom = d(46f)).height(d(34f))
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                rotationX = (1f - crowd.value) * 90f
                alpha = crowd.value.coerceIn(0f, 1f)
                cameraDistance = 12f * density
            }
    ) {
        val n = 44
        val step = size.width / n
        for (k in 0 until n) {
            val c = when (k % 3) { 0 -> Ink; 1 -> Color(0xFF3A2A10); else -> DarkGold }
            val x = step * (k + 0.5f)
            val y = size.height * (0.28f + ((k * 7) % 9) / 40f)
            drawCircle(c, step * 0.34f, Offset(x, y))
            drawRoundRect(c, Offset(x - step * 0.38f, y + step * 0.2f), Size(step * 0.76f, size.height), CornerRadius(step * 0.3f))
        }
    }

    val names = remember(m.channels) { m.channels.map { it to Panel.channelArabic(it) } }
    val channel = names.firstOrNull()
    val logo = remember(channel) { channel?.let { c -> Repo.catalog.value.channels.firstOrNull { it.name == c.first }?.logo } }
    val venue = remember(m) { Panel.venueLine(m) }
    val time = remember(m.time) {
        SimpleDateFormat("h:mm a", Lang.locale).apply { timeZone = TimeZone.getTimeZone("Asia/Riyadh") }.format(Date(m.time))
    }
    Row(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = d(34f)).padding(bottom = d(22f)),
        horizontalArrangement = Arrangement.spacedBy(d(18f)),
        verticalAlignment = Alignment.Bottom
    ) {
        // The channel: its logo from the customer's own list, its name in Arabic.
        PaperCard(
            Color(0xFF1B1B1F), K.Accent, K.Accent.copy(alpha = 0.75f), S.PaperChannel.t,
            (channel?.second ?: "") + if (names.size > 1) "  +${names.size - 1}" else "",
            3300, -2f, sway, lite, d, t, Modifier.weight(1.15f)
        ) { step ->
            Box(
                Modifier.size(d(60f)).graphicsLayer { rotationY = (1f - step) * 90f; alpha = step.coerceIn(0f, 1f) },
                contentAlignment = Alignment.Center
            ) {
                var shown by remember(logo) { mutableStateOf(false) }
                if (!shown) Canvas(Modifier.fillMaxSize()) { paperTv() }
                if (!logo.isNullOrBlank()) AsyncImage(
                    model = logo, contentDescription = null, contentScale = ContentScale.Fit,
                    onSuccess = { shown = true }, onError = { shown = false },
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(d(10f)))
                )
            }
        }
        // The stadium: stands, poles and lights put themselves together.
        PaperCard(Cream, Ink, Ink.copy(alpha = 0.7f), S.PaperVenue.t, venue, 3900, 1.5f, sway, lite, d, t, Modifier.weight(1.25f)) { step ->
            Canvas(Modifier.size(d(74f), d(60f))) { paperStadium(step, blink, lite) }
        }
        // The time: the clock's face, then its hands, turning.
        PaperCard(K.Accent, Ink, Ink.copy(alpha = 0.7f), S.PaperTime.t, time, 4500, -1f, sway, lite, d, t, Modifier.weight(1f)) { step ->
            Canvas(Modifier.size(d(54f))) { paperClock(step, turn, lite) }
        }
    }
}

/**
 * One card: it stands up from the floor (hinged at its foot), then hangs from its pin and swings.
 * [art] draws its picture, given how far its pieces have come (0→1).
 */
@Composable
private fun PaperCard(
    paper: Color, ink: Color, faint: Color, label: String, value: String, wait: Long, tilt: Float, sway: Float,
    lite: Boolean, d: (Float) -> Dp, t: (Float) -> Int, modifier: Modifier, art: @Composable (Float) -> Unit,
) {
    val up = rise(wait, 1300, lite)
    val pieces = rise(wait + 900, 900, lite)
    val lab = rise(wait + 1100, 700, lite, pop = false)
    val name = rise(wait + 1400, 700, lite, pop = false)
    Box(
        modifier
            .height(d(96f))
            .graphicsLayer {
                val p = up.value
                val standing = p >= 0.999f
                cameraDistance = 12f * density
                // Standing up turns on the foot; once up, it hangs and swings from the pin at the top.
                transformOrigin = if (standing) TransformOrigin(0.5f, 0f) else TransformOrigin(0.5f, 1f)
                rotationX = if (standing) 0f else (1f - p) * 88f
                rotationZ = if (standing && !lite) tilt + sway else 0f
                alpha = p.coerceIn(0f, 1f)
            }
    ) {
        // The card's shadow on what is behind it, then the card.
        Box(Modifier.fillMaxSize().offset(y = d(6f)).clip(Torn).background(Color(0x66000000)))
        Row(
            Modifier.fillMaxSize().clip(Torn).background(paper).padding(horizontal = d(14f), vertical = d(10f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            art(pieces.value)
            Spacer(Modifier.width(d(12f)))
            Column(Modifier.weight(1f)) {
                Text(
                    label, style = txt(t(12f), true, faint), maxLines = 1,
                    modifier = Modifier.graphicsLayer { alpha = lab.value; translationY = (1f - lab.value) * 12f }
                )
                Text(
                    value.ifBlank { S.NotAvailable.t }, style = txt(t(if (value.length > 20) 17f else 21f), true, if (value.isBlank()) faint else ink),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { alpha = name.value; translationY = (1f - name.value) * 12f }
                )
            }
        }
        // The gold pin it hangs from.
        Box(Modifier.align(Alignment.TopCenter).offset(y = d(-3f)).size(d(12f)).clip(CircleShape).background(Ink).padding(d(2.5f)).clip(CircleShape).background(K.Accent))
    }
}

/** A paper stadium of the app's own drawing: pitch, stands growing up, poles, and lights that flicker. */
private fun DrawScope.paperStadium(step: Float, blink: Float, lite: Boolean) {
    val w = size.width
    val h = size.height
    val stands = (step * 2.2f).coerceIn(0f, 1f)
    val poles = ((step - 0.3f) * 2.2f).coerceIn(0f, 1f)
    val lamps = ((step - 0.6f) * 2.5f).coerceIn(0f, 1f)
    // Pitch.
    drawOval(Color(0xFF2F7D32), Offset(w * 0.14f, h * 0.70f), Size(w * 0.72f, h * 0.26f))
    drawLine(Cream, Offset(w * 0.5f, h * 0.71f), Offset(w * 0.5f, h * 0.95f), strokeWidth = w * 0.015f)
    // Stands, growing from the ground.
    val top = h * (0.84f - 0.50f * stands)
    drawPath(Path().apply {
        moveTo(w * 0.04f, h * 0.84f); quadraticBezierTo(w * 0.5f, top - h * 0.14f, w * 0.96f, h * 0.84f)
        quadraticBezierTo(w * 0.5f, h * 0.66f, w * 0.04f, h * 0.84f); close()
    }, Ink)
    drawPath(Path().apply {
        moveTo(w * 0.13f, h * 0.80f); quadraticBezierTo(w * 0.5f, top + h * 0.02f, w * 0.87f, h * 0.80f)
        quadraticBezierTo(w * 0.5f, h * 0.68f, w * 0.13f, h * 0.80f); close()
    }, DarkGold)
    // Poles and their lamps.
    for (x in floatArrayOf(0.08f, 0.92f)) {
        drawLine(Ink, Offset(w * x, h * 0.52f), Offset(w * x, h * (0.52f - 0.44f * poles)), strokeWidth = w * 0.03f)
        if (lamps > 0f) {
            val lamp = if (lite) K.Accent else androidx.compose.ui.graphics.lerp(K.Accent, Color(0xFFFFF6B0), blink)
            if (!lite) drawPath(Path().apply {
                moveTo(w * x, h * 0.10f); lineTo(w * 0.32f, h * 0.86f); lineTo(w * 0.68f, h * 0.86f); close()
            }, Color(0xFFFFF3A0).copy(alpha = 0.10f + 0.25f * blink * lamps))
            drawRoundRect(lamp.copy(alpha = lamps), Offset(w * x - w * 0.07f, h * 0.03f), Size(w * 0.14f, h * 0.10f), CornerRadius(w * 0.01f))
            drawRoundRect(Ink.copy(alpha = lamps), Offset(w * x - w * 0.07f, h * 0.03f), Size(w * 0.14f, h * 0.10f), CornerRadius(w * 0.01f), style = Stroke(w * 0.02f))
        }
    }
}

/** A paper clock: the face, then the hands, turning (it is a picture; the time is written beside it). */
private fun DrawScope.paperClock(step: Float, turn: Float, lite: Boolean) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    drawCircle(Ink, r, c)
    drawCircle(Cream, r * 0.8f, c)
    val hands = ((step - 0.4f) * 1.7f).coerceIn(0f, 1f)
    if (hands > 0f) {
        rotate(if (lite) 0f else turn, c) {
            drawLine(Ink, c, Offset(c.x, c.y - r * 0.58f * hands), strokeWidth = r * 0.13f, cap = StrokeCap.Round)
        }
        rotate(if (lite) 110f else turn * 4f + 110f, c) {
            drawLine(DarkGold, c, Offset(c.x, c.y - r * 0.42f * hands), strokeWidth = r * 0.13f, cap = StrokeCap.Round)
        }
        drawCircle(Ink, r * 0.1f, c)
    }
}

/** A paper television, when the channel's own logo is not in the customer's list. */
private fun DrawScope.paperTv() {
    val w = size.width
    val h = size.height
    drawRoundRect(K.Accent, Offset(w * 0.06f, h * 0.18f), Size(w * 0.88f, h * 0.6f), CornerRadius(w * 0.08f))
    drawRoundRect(Ink, Offset(w * 0.13f, h * 0.25f), Size(w * 0.74f, h * 0.46f), CornerRadius(w * 0.05f))
    drawLine(K.Accent, Offset(w * 0.35f, h * 0.9f), Offset(w * 0.65f, h * 0.9f), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
    drawLine(K.Accent, Offset(w * 0.5f, h * 0.78f), Offset(w * 0.5f, h * 0.9f), strokeWidth = h * 0.06f)
}

/** Small pieces of gold paper falling slowly over the picture. */
@Composable
fun PaperConfetti(modifier: Modifier = Modifier) {
    val fall = rememberInfiniteTransition(label = "confetti")
    val p by fall.animateFloat(0f, 1f, infiniteRepeatable(tween(9_000, easing = LinearEasing)), label = "p")
    Canvas(modifier.fillMaxSize()) {
        val n = 14
        for (k in 0 until n) {
            val phase = (p + k * 0.37f) % 1f
            val x = size.width * (((k * 83) % 100) / 100f)
            val y = size.height * (phase * 1.1f - 0.05f)
            val c = when (k % 3) { 0 -> K.Accent; 1 -> DarkGold; else -> Cream }
            rotate(phase * 720f + k * 40f, Offset(x, y)) {
                drawRect(c.copy(alpha = 0.8f), Offset(x - size.width * 0.005f, y - size.width * 0.003f), Size(size.width * 0.010f, size.width * 0.006f))
            }
        }
    }
}
