@file:OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)

package com.raja.tv.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.raja.tv.R
import com.raja.tv.data.AccountInfo
import com.raja.tv.data.Channel
import com.raja.tv.data.MatchFinder
import com.raja.tv.data.Panel
import com.raja.tv.data.Repo
import com.raja.tv.data.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

/*
 * The TV's look: charcoal, with the colour coming from the content itself (the pictures of the films, the
 * channels' own logos, the teams' colours). Gold means one thing only: where the viewer is.
 */

/** The screen's edge margin, and the height of the top bar. */
val SIDE = 36.dp
val BAR = 62.dp
val CARD = RoundedCornerShape(6.dp)

/** True under the top bar: the older screens leave their own header out. */
val LocalInShell = staticCompositionLocalOf { false }

/** Keeps the selected card's row at the same height on the screen ([lead]: the room its title takes above it). */
class PinRow(private val lead: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = offset - lead
}

/** Scrolls before the selection reaches the edge, so the next card is always in sight (both directions). */
class KeepNext(private val margin: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val m = margin.coerceAtMost(((containerSize - size) / 2f).coerceAtLeast(0f))
        val end = containerSize - m
        return when {
            offset < m -> offset - m
            offset + size > end -> offset + size - end
            else -> 0f
        }
    }
}

// ------------------------------------------------------------------ top bar

private class Section(val screen: Screen, val label: S)

private val sections = listOf(
    Section(Screen.Home, S.PhoneHome), Section(Screen.Channels, S.LiveTv), Section(Screen.Matches, S.MatchesTab),
    Section(Screen.Movies, S.Movies), Section(Screen.Series, S.Series), Section(Screen.Downloads, S.MyDownloads)
)

/** The screens that sit under the top bar. */
fun underBar(s: Screen) = s == Screen.Settings || s == Screen.Search || sections.any { it.screen == s }

@Composable
fun TvShell(current: Screen, content: @Composable () -> Unit) {
    // A new version is looked for when the app opens, and every hour while it stays open (a TV is left on for days).
    LaunchedEffect(Unit) {
        runCatching { Updater.check() }
        while (true) {
            delay(3_600_000L)
            runCatching { Updater.check(force = true) }
        }
    }
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalInShell provides true, content = content)
        TvBar(current)
    }
}

@Composable
private fun TvBar(current: Screen) {
    val nav = LocalNav.current
    val now = rememberNow()
    val here = sections.indexOfFirst { it.screen == current }.let { if (it >= 0) it else if (current == Screen.Search) sections.size else sections.size + 1 }
    val spots = remember { List(sections.size + 2) { FocusRequester() } }
    val info by produceState<AccountInfo?>(null, Repo.store.account?.user) { value = Repo.accountInfo() }
    val clock = remember { SimpleDateFormat("h:mm", java.util.Locale.US) }
    val day = remember(Lang.code) { SimpleDateFormat("d MMMM", Lang.locale) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(BAR)
            .background(Brush.verticalGradient(listOf(Color(0xCC0E0F13), Color.Transparent)))
            // Coming up from the page lands on the section that is open, not on whatever is right above.
            .focusProperties { enter = { spots[here] } }
            .focusGroup()
            .padding(horizontal = SIDE),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandMark(Modifier.size(width = 50.dp, height = 34.dp))
        Spacer(Modifier.width(14.dp))
        sections.forEachIndexed { i, s ->
            BarTab(s.label.t, i == here, Modifier.focusRequester(spots[i])) { nav.tab(s.screen) }
        }
        Spacer(Modifier.weight(1f))
        UpdateButton()
        val end = info?.expires
        if (end != null) {
            val days = ((end - now) / 86_400_000L).toInt()
            Text(
                if (days in 0..7) S.ExpiresIn.f(days) else S.ExpiresOn.f(day.format(Date(end))),
                style = txt(12, days in 0..7, if (days in 0..7) K.Accent else K.Text2), maxLines = 1
            )
            Spacer(Modifier.width(12.dp))
        }
        BarIcon(R.drawable.ic_search, Modifier.focusRequester(spots[sections.size]), current == Screen.Search) { if (current != Screen.Search) nav.go(Screen.Search) }
        BarIcon(R.drawable.ic_settings, Modifier.focusRequester(spots[sections.size + 1]), current == Screen.Settings) { nav.tab(Screen.Settings) }
        Spacer(Modifier.width(12.dp))
        Text(clock.format(Date(now)), style = txt(19, true))
    }
}

@Composable
private fun BarTab(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Column(
        modifier
            .clip(CARD)
            .background(if (focused) K.Accent else Color.Transparent)
            .clickable(source, null, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = head(14, if (focused) K.OnAccent else if (on) K.Text else K.Text2), maxLines = 1)
        Box(Modifier.width(22.dp).height(3.dp).background(if (on && !focused) K.Accent else Color.Transparent))
    }
}

@Composable
private fun BarIcon(icon: Int, modifier: Modifier, on: Boolean = false, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Box(
        modifier
            .size(38.dp)
            .clip(CARD)
            .background(if (focused) K.Accent else Color.Transparent)
            .clickable(source, null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { AppIcon(icon, if (focused) K.OnAccent else if (on) K.Accent else K.Text, 21.dp) }
}

/** A newer version: one press downloads and installs it (nothing shown while the app is up to date). */
@Composable
private fun UpdateButton() {
    val update by Updater.available.collectAsState()
    val progress by Updater.progress.collectAsState()
    val v = update ?: return
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    TvBtn(progress?.let { S.Downloading.f(it) } ?: S.NewVersion.t, R.drawable.ic_download, small = true) {
        if (progress == null) scope.launch {
            // Anything in the way (the permission, no internet) is explained on the settings page.
            val done = runCatching { Updater.install(context, v) }.getOrNull()
            if (done == null || done == Updater.Result.NEEDS_PERMISSION) nav.tab(Screen.Settings)
        }
    }
    Spacer(Modifier.width(14.dp))
}

// ------------------------------------------------------------------ parts

/** A button: soft white when it is the page's main one, quiet otherwise, gold where the viewer is. */
@Composable
fun TvBtn(
    label: String, icon: Int? = null, main: Boolean = false, modifier: Modifier = Modifier, small: Boolean = false, onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val ink = if (focused) K.OnAccent else if (main) Color(0xFF15171C) else K.Text
    Row(
        modifier
            .clip(CARD)
            .background(if (focused) K.Accent else if (main) K.Text else Color(0x33FFFFFF))
            .clickable(source, null, onClick = onClick)
            .padding(horizontal = if (small) 12.dp else 18.dp, vertical = if (small) 5.dp else 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            AppIcon(icon, ink, if (small) 16.dp else 20.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = head(if (small) 12 else 15, ink), maxLines = 1)
    }
}

/** A choice in a row (a category, a season): gold where the viewer is, underlined when it is the one open. */
@Composable
fun TvChip(label: String, on: Boolean, modifier: Modifier = Modifier, icon: Int? = null, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val ink = if (focused) K.OnAccent else if (on) K.Text else K.Text2
    Row(
        modifier
            .clip(CARD)
            .background(if (focused) K.Accent else if (on) K.Surface2 else Color.Transparent)
            .clickable(source, null, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            AppIcon(icon, ink, 17.dp)
            Spacer(Modifier.width(7.dp))
        }
        Text(label, style = txt(14, true, ink), maxLines = 1)
    }
}

/** The red "live" mark: its dot blinks slowly (still when the viewer turned movement down). */
@Composable
fun LiveMark(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(4.dp)).background(K.Live).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (Ui.motion == Motion.FULL) {
            val a by rememberInfiniteTransition(label = "live").animateFloat(
                1f, 0.2f, infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse), label = "dot"
            )
            Box(Modifier.size(6.dp).graphicsLayer { alpha = a }.clip(CircleShape).background(Color.White))
        } else Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
        Spacer(Modifier.width(6.dp))
        Text(text, style = head(11, Color.White), maxLines = 1)
    }
}

/** How far something has gone. */
@Composable
fun Track(done: Float, modifier: Modifier = Modifier, color: Color = K.Accent) {
    Box(modifier.fillMaxWidth().height(4.dp).background(Color(0x40FFFFFF))) {
        Box(Modifier.fillMaxWidth(done.coerceIn(0f, 1f)).fillMaxHeight().background(color))
    }
}

/** A few short facts on one line, apart from each other. */
@Composable
fun Facts(rating: String?, facts: List<String?>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        rating?.takeIf { it.isNotBlank() && it != "0" }?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(R.drawable.ic_star, K.Accent, 15.dp)
                Spacer(Modifier.width(4.dp))
                Text(it.take(4), style = txt(15, true, K.Accent))
            }
        }
        facts.filterNotNull().filter { it.isNotBlank() }.forEach { Text(it, style = txt(15, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

/** A name as the server spells it, without its country tag ("AR - ", "|AR| ", "[AR] "). */
fun plainName(name: String): String =
    name.replace(EDGES, "").replace(TAG, "").replace(EDGES, "").trim().ifBlank { name }

private val TAG = Regex("^\\s*(?:\\[[^]]{1,6}]|\\|[^|]{1,6}\\||[A-Z]{2,3}\\s*[-:|])\\s*")

/** Decoration around a name ("#### SPORTS ####", "★ افلام ★"). */
private val EDGES = Regex("^[\\s#*=~•●★☆✦▬━─_]+|[\\s#*=~•●★☆✦▬━─_]+$")

/** The subscription's categories with plain names; two that would read the same keep the server's own spelling. */
fun plainCats(cats: List<com.raja.tv.data.Category>): List<com.raja.tv.data.Category> {
    val plain = cats.map { plainName(it.name) }
    val twice = plain.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    return cats.mapIndexed { i, c -> if (plain[i] in twice) c else c.copy(name = plain[i]) }
}

/**
 * A film or series: its poster, the name under it (running when it is long and selected). Posters come with
 * their own lettering, so nothing is written over them.
 */
@Composable
fun PosterCard(
    title: String, url: String?, width: Dp, modifier: Modifier = Modifier, note: String? = null, onFocus: () -> Unit = {}, onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.width(width)) {
        Box(
            modifier
                .fillMaxWidth()
                .height(width * 1.5f)
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onFocus()
                }
                .tvClick(CARD, onClick = onClick)
                .background(K.Surface2)
        ) {
            Text(
                plainName(title), style = head(13, K.Text2), textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(8.dp)
            )
            if (!url.isNullOrBlank()) AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (note != null) Text(
                note, style = head(10, K.OnAccent),
                modifier = Modifier.align(Alignment.TopStart).background(K.Accent, RoundedCornerShape(bottomEnd = 6.dp)).padding(horizontal = 7.dp, vertical = 1.dp)
            )
        }
        CardName(plainName(title), focused)
    }
}

@Composable
private fun CardName(name: String, focused: Boolean) {
    Text(
        name, style = txt(13, focused, if (focused) K.Text else K.Text2), maxLines = 1,
        overflow = if (focused) TextOverflow.Clip else TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 7.dp).then(if (focused && Ui.motion != Motion.OFF) Modifier.basicMarquee(initialDelayMillis = 900) else Modifier)
    )
}

/** Something being watched, or an episode: a wide picture with how far it went. */
@Composable
fun WideCard(
    title: String, sub: String?, url: String?, width: Dp, done: Float?, modifier: Modifier = Modifier, onFocus: () -> Unit = {}, onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.width(width)) {
        Box(
            modifier
                .fillMaxWidth()
                .height(width * 9f / 16f)
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onFocus()
                }
                .tvClick(CARD, onClick = onClick)
                .background(K.Surface2)
        ) {
            // A poster cut to a wide card keeps its upper part, where the faces are.
            if (!url.isNullOrBlank()) AsyncImage(url, null, contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, -0.45f), modifier = Modifier.fillMaxSize())
            if (focused) Box(Modifier.align(Alignment.Center).size(38.dp).clip(CircleShape).background(K.Accent), contentAlignment = Alignment.Center) {
                AppIcon(R.drawable.ic_play, K.OnAccent, 24.dp)
            }
            if (done != null) Track(done, Modifier.align(Alignment.BottomCenter))
        }
        CardName(title, focused)
        if (sub != null) Text(sub, style = txt(12, color = K.Text3), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A channel: its own logo, as the subscription sends it. */
@Composable
fun ChannelTile(name: String, logo: String?, modifier: Modifier = Modifier, onFocus: () -> Unit = {}, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val color = logoColor(logo)
    Column(Modifier.width(132.dp)) {
        Box(
            modifier
                .fillMaxWidth()
                .height(80.dp)
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onFocus()
                }
                .tvClick(CARD, onClick = onClick)
                .background(color ?: K.Surface2),
            contentAlignment = Alignment.Center
        ) { Logo(logo, 62.dp, name, bare = color != null) }
        CardName(plainName(name), focused)
    }
}

/** Logos' colours already worked out (a colour, or none for a grey or white logo). */
private val logoColors = java.util.concurrent.ConcurrentHashMap<String, Int>()

/** The logo's own main colour, deep enough to stand behind it; null for a grey logo, or until it is read. */
@Composable
private fun logoColor(url: String?): Color? {
    if (url.isNullOrBlank()) return null
    val context = LocalContext.current
    val c by produceState(logoColors[url] ?: 0, url) {
        if (logoColors.containsKey(url)) return@produceState
        val r = coil.Coil.imageLoader(context).execute(ImageRequest.Builder(context).data(url).size(32).allowHardware(false).memoryCacheKey("tint:$url").build())
        val b = (r.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap ?: return@produceState
        value = withContext(Dispatchers.Default) { runCatching { mainColor(b) }.getOrDefault(0) }
        logoColors[url] = value
    }
    return if (c == 0) null else Color(c)
}

/** The strongest hue of a small picture, darkened; 0 when it has none to speak of. */
private fun mainColor(b: android.graphics.Bitmap): Int {
    val weight = FloatArray(12)
    val hue = FloatArray(12)
    val hsv = FloatArray(3)
    var seen = 0
    for (y in 0 until b.height) for (x in 0 until b.width) {
        val p = b.getPixel(x, y)
        if (p ushr 24 < 128) continue
        seen++
        android.graphics.Color.colorToHSV(p, hsv)
        if (hsv[1] < 0.35f || hsv[2] < 0.25f) continue
        val i = (hsv[0] / 30f).toInt().coerceIn(0, 11)
        weight[i] += hsv[1] * hsv[2]
        hue[i] += hsv[0] * hsv[1] * hsv[2]
    }
    val i = weight.indices.maxBy { weight[it] }
    if (seen == 0 || weight[i] < seen * 0.06f) return 0
    return android.graphics.Color.HSVToColor(floatArrayOf(hue[i] / weight[i], 0.62f, 0.30f))
}

/**
 * The page's light: the selected title's own picture, read very small so it spreads into plain colour (cheap:
 * no blur, no drawing), under the page's charcoal. Changes once the selection rests.
 */
@Composable
fun PictureLight(url: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var shown by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(url) {
        delay(350)
        shown = url
    }
    Box(modifier.fillMaxSize()) {
        Crossfade(shown, animationSpec = tween(if (Ui.motion == Motion.FULL) 600 else 0), label = "light") { u ->
            if (!u.isNullOrBlank()) AsyncImage(
                remember(u) { ImageRequest.Builder(context).data(u).size(24).allowHardware(false).memoryCacheKey("light:$u").build() },
                null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(K.Bg.copy(alpha = 0.55f), K.Bg.copy(alpha = 0.93f)))))
    }
}

/** A wide picture behind a page's text: dark on the text's side and at the bottom, clear elsewhere. */
@Composable
fun PageScrim(modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val side = listOf(K.Bg.copy(alpha = 0.96f), K.Bg.copy(alpha = 0.78f), Color.Transparent)
    Box(modifier.fillMaxSize().background(Brush.horizontalGradient(*(if (rtl) arrayOf(0.34f to side[2], 0.66f to side[1], 1f to side[0]) else arrayOf(0f to side[0], 0.34f to side[1], 0.66f to side[2])))))
    Box(modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to K.Bg)))
}

// ------------------------------------------------------------------ matches

private val riyadh: TimeZone = TimeZone.getTimeZone("Asia/Riyadh")

/** A team's own colour, kept away from black and white so its side always reads as a colour. */
private fun teamColor(hex: String, other: Boolean): Color {
    val c = runCatching { Color(0xFF000000 or hex.removePrefix("#").toLong(16)) }.getOrNull()?.takeIf { hex.removePrefix("#").length == 6 }
        ?: return if (other) Color(0xFF394150) else Color(0xFF2E3A52)
    val l = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
    return if (l > 0.82f) Color(0xFF8E94A3) else if (l < 0.07f) Color(0xFF353A45) else c
}

private fun inkOn(c: Color) = if (0.299f * c.red + 0.587f * c.green + 0.114f * c.blue > 0.6f) Color(0xFF15171C) else Color.White

/** "8:45 م", Saudi time. */
fun matchTime(t: Long): String = SimpleDateFormat("h:mm a", Lang.locale).apply { timeZone = riyadh }.format(Date(t))

/** The sides' two colours meeting the middle on a slant, like a broadcast's score strip. */
@Composable
private fun Modifier.sides(m: Panel.Fixture): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val home = teamColor(m.home.color, false)
    val away = teamColor(m.away.color, true)
    return background(K.Surface).drawBehind {
        val w = size.width
        val h = size.height
        val cut = h * 0.16f
        fun slab(c: Color, left: Boolean) {
            val x = if (left) w * 0.335f else w * 0.665f
            val s = if (left) cut else -cut
            drawPath(Path().apply {
                moveTo(if (left) 0f else w, 0f)
                lineTo(x + s, 0f)
                lineTo(x - s, h)
                lineTo(if (left) 0f else w, h)
                close()
            }, c)
        }
        slab(if (rtl) away else home, true)
        slab(if (rtl) home else away, false)
    }
}

@Composable
private fun Team(t: Panel.Side, other: Boolean, badge: Dp, size: Int, modifier: Modifier) {
    Column(modifier.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Badge(t, badge, onColor = true)
        Spacer(Modifier.height(5.dp))
        Text(t.name.ifBlank { S.NotAvailable.t }, style = head(size, inkOn(teamColor(t.color, other))), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The score as read on the page: the home side's number next to the home side, in both directions. */
@Composable
private fun Score(m: Panel.Fixture, size: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy((size / 4).dp), verticalAlignment = Alignment.CenterVertically) {
        Text(m.home.score.ifBlank { "0" }, style = head(size))
        Box(Modifier.width((size / 3).dp).height(3.dp).background(K.Text3))
        Text(m.away.score.ifBlank { "0" }, style = head(size))
    }
}

/** One match in a row of them. */
@Composable
fun MatchCard(m: Panel.Fixture, modifier: Modifier = Modifier, onFocus: () -> Unit = {}, onClick: () -> Unit) {
    val live = m.state == "in"
    Column(
        modifier
            .width(272.dp)
            .onFocusChanged { if (it.isFocused) onFocus() }
            .tvClick(CARD, onClick = onClick)
            .background(K.Surface2)
    ) {
        Row(Modifier.fillMaxWidth().height(92.dp).sides(m), verticalAlignment = Alignment.CenterVertically) {
            Team(m.home, false, 42.dp, 12, Modifier.weight(1f))
            Column(Modifier.width(84.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (m.state == "pre") Text(matchTime(m.time), style = head(17), maxLines = 1) else Score(m, 24)
                if (live) LiveMark(m.detail.ifBlank { S.ScheduleLive.t }.take(8))
                else if (m.state == "post") Text(S.ScheduleEnded.t, style = txt(12, color = K.Text2))
            }
            Team(m.away, true, 42.dp, 12, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp)) {
            Text(m.competition, style = txt(12, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            (channelOf(m)?.name ?: m.channels.firstOrNull())?.let {
                Spacer(Modifier.width(8.dp))
                Text(plainName(it), style = txt(12, true), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            }
        }
    }
}

/** The day's main match, across the page. */
@Composable
fun MatchStage(m: Panel.Fixture, modifier: Modifier = Modifier, buttons: @Composable () -> Unit) {
    Row(modifier.clip(CARD).sides(m), verticalAlignment = Alignment.CenterVertically) {
        Team(m.home, false, 88.dp, 22, Modifier.weight(1f))
        Column(Modifier.width(388.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (m.state == "in") LiveMark(m.detail.ifBlank { S.ScheduleLive.t })
            else Text(if (m.state == "post") S.ScheduleEnded.t else m.competition, style = txt(13, color = K.Text2), maxLines = 1)
            if (m.state == "pre") Text(matchTime(m.time), style = head(38), maxLines = 1) else Score(m, 50)
            val line = listOf((channelOf(m)?.name ?: m.channels.firstOrNull())?.let { plainName(it) }, m.commentator.takeIf { it.isNotBlank() }?.let { S.ScheduleCommentator.f(it).removePrefix("🎙️ ") })
                .filterNotNull().joinToString("، ".takeIf { !Lang.en } ?: ", ")
            if (line.isNotBlank()) Text(line, style = txt(14, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { buttons() }
        }
        Team(m.away, true, 88.dp, 22, Modifier.weight(1f))
    }
}

/** The day's matches: at once from what is kept, then from the panel, again every [every] ms while on the screen. */
@Composable
fun rememberMatches(every: Long = 300_000L): List<Panel.Fixture>? {
    val list by produceState<List<Panel.Fixture>?>(Panel.lastFixtures) {
        MatchPlace.ready()
        Panel.keptFixtures()?.let { value = withOwnChannels(it) }
        while (true) {
            MatchPlace.ready()
            runCatching { value = withOwnChannels(Panel.fixtures()) }.onFailure { if (value == null) value = emptyList() }
            delay(every)
        }
    }
    return list?.let { l -> remember(l) { inOrder(l) } }
}

private val BIG = listOf("fifa.world", "ksa.1", "uefa.champions", "ksa.kings", "eng.1", "esp.1", "uefa.europa", "afc", "caf", "uefa", "conmebol.america", "ita.1", "ger.1", "fra.1", "ksa", "fifa", "eng.league_cup", "eng.fa", "esp.copa")

/** How widely a competition is followed here: 0 the most. */
private fun rank(m: Panel.Fixture) = BIG.indexOfFirst { m.code.startsWith(it) }.let { if (it < 0) BIG.size else it }

/** Live first, then those to come, then the finished; in each, those this subscription shows, and the big competitions, before the rest. */
private fun inOrder(l: List<Panel.Fixture>): List<Panel.Fixture> {
    val shown = l.filter { channelOf(it) != null }.mapTo(HashSet()) { it.id }
    return l.sortedWith(compareBy({ when (it.state) { "in" -> 0; "pre" -> 1; else -> 2 } }, { if (it.id in shown) 0 else 1 }, { rank(it) }, { it.time }))
}

/** The home's row: what is on and coming that people follow, a dozen at most (the whole day is on its own page). */
fun homeMatches(l: List<Panel.Fixture>): List<Panel.Fixture> {
    val on = l.filter { it.state != "post" }
    val known = on.filter { rank(it) < BIG.size || channelOf(it) != null }
    return known.ifEmpty { on }.ifEmpty { l }.take(12)
}

/** A match across the banner's far side: both teams' colours on a slant, with their badges large. */
@Composable
fun MatchColours(m: Panel.Fixture, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val home = teamColor(m.home.color, false)
    val away = teamColor(m.away.color, true)
    Row(
        modifier.drawBehind {
            val cut = size.height * 0.2f
            val mid = size.width / 2f
            fun slab(from: Float, to: Float, c: Color) = drawPath(Path().apply {
                moveTo(from + cut, 0f); lineTo(to + cut, 0f); lineTo(to - cut, size.height); lineTo(from - cut, size.height); close()
            }, c)
            // The home side stands next to the text.
            slab(if (rtl) mid else cut, if (rtl) size.width - cut else mid, home)
            slab(if (rtl) -cut * 2 else mid, if (rtl) mid else size.width + cut * 2, away)
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Badge(m.home, 104.dp, onColor = true) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Badge(m.away, 104.dp, onColor = true) }
    }
}

/** The match's channel in this subscription, found once for each loading of its list (see [MatchFinder]). */
object MatchPlace {
    @Volatile private var finder: MatchFinder? = null
    @Volatile private var of: List<Channel>? = null

    /** Reads the subscription's names (off the screen's thread: the list can be very long). */
    suspend fun ready() = withContext(Dispatchers.Default) {
        val all = Repo.catalog.value.channels
        if (of !== all) {
            finder = MatchFinder(all)
            of = all
        }
    }

    fun find(names: List<String>): Channel? = finder?.find(names)

    /** The channel the viewer picked for a match nobody names a channel for: kept for that match. */
    fun picked(m: Panel.Fixture): Channel? {
        val id = kept().firstOrNull { it.first == m.id }?.second ?: return null
        return Repo.catalog.value.channels.firstOrNull { it.id == id }
    }

    fun pick(m: Panel.Fixture, ch: Channel) {
        val list = (listOf(m.id to ch.id) + kept().filter { it.first != m.id }).take(12)
        Repo.store.sp.edit().putString("match_picks", list.joinToString("\n") { it.first + "\t" + it.second }).apply()
    }

    private fun kept() = Repo.store.sp.getString("match_picks", "").orEmpty().split("\n").mapNotNull { l ->
        l.split("\t").takeIf { it.size == 2 }?.let { it[0] to it[1] }
    }
}

/** The match's channel: the one the viewer picked for it, else the one named for it, as this subscription has it. */
fun channelOf(m: Panel.Fixture): Channel? = MatchPlace.picked(m) ?: MatchPlace.find(m.channels)

/**
 * For a match whose channel is not known (or not in this subscription): the sports channels, with what each shows
 * now, to pick from. Those that usually show the competition come first; the one picked is kept for the match.
 */
@Composable
fun MatchChannelPicker(m: Panel.Fixture, onPick: (Channel) -> Unit, onClose: () -> Unit) {
    val list by produceState<List<Channel>?>(null, m.id) {
        value = withContext(Dispatchers.Default) {
            val home = m.code.startsWith("ksa.")
            fun near(c: Channel) = MatchFinder.family(c.name).orEmpty().let {
                if (MatchFinder.foreign(c.name).isNotEmpty()) 3
                else if (it.startsWith(if (home) "thmanyah" else "bein")) 0
                else if (it.startsWith(if (home) "ssc" else "thmanyah") || it.startsWith("ksa")) 1 else 2
            }
            runCatching { MatchChannel.pictureChoices().sortedBy { near(it) } }.getOrDefault(emptyList())
        }
    }
    // A window of its own: above the top bar, and the selection cannot leave it. Back closes it.
    androidx.compose.ui.window.Dialog(onClose, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember { FocusRequester() }
        LaunchedEffect(list) { settle(first) }
        Row(Modifier.fillMaxSize().background(Color(0xB3101116))) {
            Column(Modifier.width(440.dp).fillMaxHeight().background(K.Bg).padding(start = SIDE, end = 20.dp, top = 28.dp)) {
                Text(S.PickChannel.t, style = head(20))
                Text(m.home.name + " × " + m.away.name, style = txt(15, true, K.Accent), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(S.PickChannelWhy.t, style = txt(13, color = K.Text2), modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
                val l = list
                if (l == null) Text(S.Loading.t, style = txt(15, color = K.Text2))
                else if (l.isEmpty()) TvBtn(S.LiveTv.t, modifier = Modifier.focusRequester(first), onClick = onClose)
                else androidx.compose.foundation.lazy.LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 30.dp)
                ) {
                    items(l.size, key = { l[it].id }) { i ->
                        val c = l[i]
                        val on = remember(c.id) { com.raja.tv.data.Guide.nowAndNext(Repo.programmes(c), System.currentTimeMillis()).first }
                        ChannelLine(c, on, System.currentTimeMillis(), false, if (i == 0) Modifier.focusRequester(first) else Modifier, {}) { onPick(c) }
                    }
                }
            }
        }
    }
}

/** Opens a channel among those of its category (the up and down keys go on from there). */
fun playChannel(nav: Nav, ch: com.raja.tv.data.Channel) {
    val list = Repo.catalog.value.channels.filter { it.categoryId == ch.categoryId }
    nav.go(Screen.Player(com.raja.tv.player.LivePlay(list, list.indexOfFirst { it.id == ch.id }.coerceAtLeast(0))))
}
