package com.raja.tv.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.raja.tv.R
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/** RAJA TV's colours: black with a yellow accent. */
object K {
    // RAJA TV V3.0 (LITE): the approved black and gold, on a deep blue-black.
    private val lite = com.raja.tv.BuildConfig.LITE
    val Bg = if (lite) Color(0xFF0B0D12) else Color(0xFF070708)
    val Surface = if (lite) Color(0xFF161A23) else Color(0xFF171719)
    val Surface2 = if (lite) Color(0xFF202533) else Color(0xFF292725)
    val Accent = if (lite) Color(0xFFF2C14E) else Color(0xFFFFD000)
    val OnAccent = if (lite) Color(0xFF1A1200) else Color(0xFF171300)
    val Text = Color(0xFFF2F4FA)
    val Text2 = if (lite) Color(0xFFDADDE6) else Color(0xFFCBCBCB)
    val Text3 = Color(0xFF999999)
    val Live = if (lite) Color(0xFFE50914) else Color(0xFFFF5470)
    val Gold = if (lite) Color(0xFFF2C14E) else Color(0xFFFFC94A)
    /** LITE: the gold of buttons and the selected tab, light at the top and deeper below. */
    val GoldFill = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFFFE08A), Color(0xFFF2C14E), Color(0xFFC8932C)))
}

fun txt(size: Int, bold: Boolean = false, color: Color = K.Text) = TextStyle(
    fontSize = size.sp,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    color = color,
    lineHeight = (size * 1.4).sp
)

/** Pressable with the remote: an accent ring and a slight lift show the selected item. */
@Composable
fun Modifier.tvClick(shape: Shape, lift: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    // The viewer can reduce or turn off this movement in the settings (the yellow frame stays).
    val target = if (!focused || !lift) 1f else when (Ui.motion) {
        Motion.FULL -> 1.06f
        Motion.REDUCED -> 1.02f
        Motion.OFF -> 1f
    }
    val scale by animateFloatAsState(
        target,
        animationSpec = if (Ui.motion == Motion.FULL) tween(160) else snap(),
        label = "focusScale"
    )
    return this
        .graphicsLayer {
            val s = scale
            scaleX = s
            scaleY = s
        }
        // LITE: a calm gold light around the selected item.
        .then(
            if (com.raja.tv.BuildConfig.LITE && focused) Modifier.shadow(22.dp, shape, clip = false, ambientColor = K.Gold, spotColor = K.Gold)
            else Modifier
        )
        .clip(shape)
        .border(BorderStroke(3.dp, if (focused) K.Accent else Color.Transparent), shape)
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}

@Composable
fun Btn(label: String, primary: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        label,
        style = txt(17, true, if (primary) K.OnAccent else K.Text),
        modifier = modifier
            .tvClick(RoundedCornerShape(14.dp), onClick = onClick)
            .background(if (primary) K.Accent else K.Surface2)
            .padding(horizontal = 22.dp, vertical = 11.dp)
    )
}

/** A picture from the web, or a plain box while there is none. */
@Composable
fun Picture(url: String?, modifier: Modifier, crop: Boolean = true) {
    Box(modifier.background(K.Surface2)) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = if (crop) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** A film or series poster with its name under it. */
@Composable
fun Poster(title: String, url: String?, note: String?, modifier: Modifier = Modifier, progress: Float? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .tvClick(shape, onClick = onClick)
        ) {
            Picture(url, Modifier.fillMaxSize())
            if (title.isNotBlank() && url.isNullOrBlank()) {
                Text(
                    title,
                    style = txt(15, true),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(8.dp)
                )
            }
            if (note != null) {
                Text(
                    note,
                    style = txt(12, true, K.OnAccent),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(K.Gold)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            if (progress != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x66000000))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .padding(vertical = 2.dp)
                            .background(K.Accent)
                    )
                }
            }
        }
        Text(
            title,
            style = txt(14, color = K.Text2),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
    }
}

/**
 * A channel's logo. When the server gives none (or it does not load), a tile with the channel's own short
 * name ("beIN 1", "SSC 2") instead of an empty box.
 */
@Composable
fun Logo(url: String?, size: Dp, name: String = "") {
    var shown by remember(url) { mutableStateOf(false) }
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(K.Surface2),
        contentAlignment = Alignment.Center
    ) {
        if (!shown && name.isNotBlank()) {
            Text(
                logoText(name),
                style = txt((size.value * 0.26f).toInt().coerceAtLeast(8), true, K.Accent),
                textAlign = TextAlign.Center, maxLines = 2,
                lineHeight = (size.value * 0.30f).sp
            )
        }
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onSuccess = { shown = true },
                onError = { shown = false },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** A channel's name cut down to fit a small tile: its words' starts and its number ("beIN SP 1 ULTRA 4K" → "beIN 1"). */
fun logoText(name: String): String {
    val clean = name.replace(Regex("^[A-Za-z]{2,3}\\s*[|:\\-]\\s*"), "")
        .replace(Regex("\\b(ULTRA|UHD|FHD|HD|SD|4K|HEVC|H265|MULTI|AUDIO|LOW)\\b", RegexOption.IGNORE_CASE), " ").trim()
    val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return name.take(4)
    val num = words.lastOrNull { it.all(Char::isDigit) }
    val first = words.first().take(5)
    return if (num != null && num != words.first()) "$first\n$num" else if (words.size > 1) "$first\n${words[1].take(5)}" else first
}

@Composable
fun Title(text: String, modifier: Modifier = Modifier) {
    Text(text, style = txt(22, true), modifier = modifier)
}

@Composable
fun Empty(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, style = txt(18, color = K.Text2), textAlign = TextAlign.Center)
    }
}

/** The RAJA TV falcon with the name under it. */
@Composable
fun BrandLogo(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.logo_full), contentDescription = "RAJA TV", contentScale = ContentScale.Fit, modifier = modifier)
}

/** The falcon alone, for headers. */
@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.logo_mark), contentDescription = null, contentScale = ContentScale.Fit, modifier = modifier)
}

/** One of the app's own line icons, in a single colour (pictures from the subscription are never tinted). */
@Composable
fun AppIcon(res: Int, color: Color, size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(res), contentDescription = null, colorFilter = ColorFilter.tint(color), modifier = modifier.size(size))
}

/** The clock, ticking every 20 seconds. */
@Composable
fun rememberNow(): Long {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(20_000)
            value = System.currentTimeMillis()
        }
    }
    return now
}

/** A section's top line: the falcon, the title with a yellow bar, and the day and time at the far end. */
@Composable
fun ScreenHeader(title: String, modifier: Modifier = Modifier) {
    val now = rememberNow()
    val locale = Lang.locale
    val day = remember(locale) { SimpleDateFormat("EEEE، d MMMM", locale) }
    val dayEn = remember(locale) { SimpleDateFormat("EEEE, d MMMM", locale) }
    val clock = remember { SimpleDateFormat("HH:mm", java.util.Locale.US) }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandMark(Modifier.size(width = 48.dp, height = 32.dp))
        Spacer(Modifier.width(14.dp))
        Box(
            Modifier
                .width(4.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(K.Accent)
        )
        Spacer(Modifier.width(10.dp))
        Text(title, style = txt(24, true))
        Spacer(Modifier.weight(1f))
        Text(
            (if (Lang.en) dayEn else day).format(Date(now)) + "   |   " + clock.format(Date(now)),
            style = txt(15, color = K.Text2)
        )
    }
}

/** A thin yellow line under a header. */
@Composable
fun AccentLine(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(Color.Transparent, K.Accent.copy(alpha = 0.7f), Color.Transparent)
                )
            )
    )
}

/** A vertical yellow line between panes. */
@Composable
fun AccentDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxHeight()
            .width(1.dp)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color.Transparent, K.Accent.copy(alpha = 0.6f), Color.Transparent)
                )
            )
    )
}
