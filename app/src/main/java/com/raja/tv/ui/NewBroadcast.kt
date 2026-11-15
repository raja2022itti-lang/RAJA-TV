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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.shape.CircleShape
import com.raja.tv.data.MovieInfo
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

    fun channel() = Channel(ID, S.NewArrivals.t, APP_LOGO, "*", URL, null, 0)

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
        // With something on screen, the first check of the server's big lists waits a little, so the pictures
        // of the first titles load first.
        if (NewFeed.entries.value.isNotEmpty()) Checks.nextAt = maxOf(Checks.nextAt, System.currentTimeMillis() + 30_000)
        while (true) {
            val wait = Checks.nextAt - System.currentTimeMillis()
            if (wait > 0) delay(wait)
            if (System.currentTimeMillis() < Checks.nextAt) continue
            Checks.nextAt = System.currentTimeMillis() + NewFeed.POLL_MS
            try {
                NewFeed.check()
            } catch (e: Exception) {
                // A check that fails while the show is there is tried again quietly (a big library can be slow to
                // answer); the notice is only for when there is nothing to show.
                Checks.nextAt = System.currentTimeMillis() + NewFeed.RETRY_MS
                if (NewFeed.entries.value.isEmpty()) {
                    runCatching { NewFeed.build() }
                    if (NewFeed.entries.value.isEmpty()) NewFeed.error.value = com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t }
                }
            }
        }
    }
}

/**
 * How much movement this TV can take: the viewer's own setting first, then the device (a TV with little
 * memory or an old Android gets the light version: no 3D turn, no moving light, plain fades).
 */
@Composable
internal fun rememberLite(): Boolean {
    val context = LocalContext.current
    val weak = remember {
        val am = context.getSystemService(ActivityManager::class.java)
        am == null || am.isLowRamDevice || am.memoryClass < 192 || Build.VERSION.SDK_INT < Build.VERSION_CODES.O
    }
    return weak || Ui.motion != Motion.FULL
}

/** One title's time on screen. */
private const val HOLD_MS = 10_000L

private val GoldText = Brush.verticalGradient(listOf(Color(0xFFFFE9A0), Color(0xFFFFD000), Color(0xFFB8860B)))

/**
 * The channel's picture: the films and series of the customer's own subscription one after another, each with
 * a picture over the whole screen (the server's wide picture; without one, the poster large and soft with the
 * poster itself beside the text), its name in gold, what the server says about it (kind, genre, year, rating,
 * season and episode, category, story: only what is there), a gold line that fills while it stays, and a soft
 * change to the next every [HOLD_MS]. Black and gold; RAJA TV's mark stays in the corner.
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
        val at = i.coerceIn(0, (order.size - 1).coerceAtLeast(0))
        val current = order.getOrNull(at)
        // The next one's details are asked for ahead, so its picture is there when its turn comes.
        LaunchedEffect(at, order) { order.getOrNull((at + 1) % order.size.coerceAtLeast(1))?.let { runCatching { NewFeed.detailsOf(it) } } }
        when {
            !dated -> Message("🎬", S.NewNoDates.t, ::t)
            current == null && error != null -> Message("⚠️", S.NewOffline.t, ::t)
            current == null -> Message("🎬", S.Loading.t, ::t)
            else -> AnimatedContent(
                targetState = current,
                transitionSpec = { fadeIn(tween(if (lite) 500 else 1200)) togetherWith fadeOut(tween(if (lite) 400 else 900)) },
                label = "title"
            ) { e -> Scene(e, e.key in arrived, now, lite, at, order.size, ::d, ::t) }
        }
        // The channel's mark, still, in the corner.
        Row(
            Modifier.align(AbsoluteAlignment.TopLeft).padding(d(24f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(painterResource(R.mipmap.ic_launcher), null, Modifier.size(d(34f)).clip(RoundedCornerShape(d(8f))))
            Spacer(Modifier.width(d(10f)))
            Text("RAJA TV", style = txt(t(17f), true, K.Accent), maxLines = 1)
            Box(Modifier.padding(horizontal = d(12f)).size(d(1.5f), d(18f)).background(Color(0x99FFFFFF)))
            Text(S.NewArrivals.t, style = txt(t(14f), color = Color(0xFFE8E8E8)), maxLines = 1)
            if (error != null) Text("  ·  " + S.NewOffline.t, style = txt(t(11f), color = Color(0xFFFF8A8A)), maxLines = 1)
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

/** One title over the whole screen. */
@Composable
private fun Scene(e: NewFeed.Entry, justIn: Boolean, now: Long, lite: Boolean, at: Int, count: Int, d: (Float) -> Dp, t: (Float) -> Int) {
    val context = LocalContext.current
    val info by produceState<MovieInfo?>(null, e.key) { value = runCatching { NewFeed.detailsOf(e) }.getOrNull() }
    var wide by remember(e.key) { mutableStateOf(false) }
    // The picture drifts very slowly while it stays, so the screen is never still.
    val drift = rememberInfiniteTransition(label = "drift")
    val zoom by drift.animateFloat(1.0f, if (lite) 1.0f else 1.07f, infiniteRepeatable(tween(HOLD_MS.toInt(), easing = LinearEasing), RepeatMode.Reverse), label = "zoom")

    // Behind everything: the poster that loaded in the frame (the chosen one, the server's, or one found),
    // loaded tiny and stretched (soft on every Android).
    var shown by remember(e.key) { mutableStateOf(e.poster) }
    AsyncImage(
        model = remember(shown) { ImageRequest.Builder(context).data(shown).size(36, 54).build() },
        contentDescription = null, contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom * 1.1f; scaleY = zoom * 1.1f; alpha = 0.6f }
    )
    // The server's wide picture over the whole screen, when it has one.
    val backdrop = info?.backdrop
    if (!backdrop.isNullOrBlank()) AsyncImage(
        model = backdrop, contentDescription = null, contentScale = ContentScale.Crop,
        onSuccess = { wide = true }, onError = { wide = false },
        modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom }
    )
    // Dark on the text's side and along the foot, so the words read on any picture.
    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xE6050506), Color(0x99050506), Color.Transparent))))
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x66050506), Color.Transparent, Color(0xF2050506)))))

    val stay = remember { Animatable(0f) }
    val text = remember { Animatable(if (lite) 1f else 0f) }
    LaunchedEffect(Unit) {
        launch { stay.animateTo(1f, tween(HOLD_MS.toInt(), easing = LinearEasing)) }
        if (!lite) {
            delay(350)
            text.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
    }
    // Words on the left, as on the reference; the left-to-right frame keeps them there in Arabic too.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxSize().padding(start = d(44f), end = d(44f), bottom = d(34f), top = d(70f)), verticalAlignment = Alignment.Bottom) {
            Column(
                Modifier.weight(1f).graphicsLayer { alpha = text.value; translationY = (1f - text.value) * 36f },
                verticalArrangement = Arrangement.spacedBy(d(10f))
            ) {
                if (justIn) Tag(S.NewArrived.t, Color(0xFFE5484D), Color.White, t, d)
                Text(
                    e.title, style = txt(t(60f), true).copy(brush = GoldText), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Left, modifier = Modifier.fillMaxWidth(0.92f)
                )
                // Only what the server gives: kind, season and episode, genre, year, rating, length.
                val facts = listOfNotNull(
                    if (e.kind == "movie") S.KindMovie.t else S.KindSeries.t,
                    info?.country?.let { countryLabel(it) },
                    if (e.kind == "episode" && e.season != null && e.episode != null) S.NewEpisode.t + "  " + S.NewSeasonEpisode.f(e.season, e.episode) else null,
                    info?.genre?.split(',', '/', '،')?.take(2)?.joinToString(" · ") { it.trim() }?.takeIf { it.isNotBlank() },
                    info?.year,
                    (info?.rating)?.let { "★ $it" },
                    info?.duration,
                )
                Text(facts.joinToString("   •   "), style = txt(t(19f), true, Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Left)
                info?.plot?.let {
                    Text(
                        it, style = txt(t(17f), color = Color(0xFFE2E2E2)), maxLines = 3, overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Left, modifier = Modifier.fillMaxWidth(0.9f)
                    )
                }
                Text(
                    listOfNotNull(e.category.takeIf { it.isNotBlank() }?.let { S.NewCategory.f(it) }, ago(e.added, now)).joinToString("   •   "),
                    style = txt(t(14f), color = Color(0xFFE6D8A8)), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Left
                )
                Spacer(Modifier.height(d(4f)))
                // The gold line fills while this title stays; the dots show where it is among the others.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(d(250f)).height(d(3f)).clip(RoundedCornerShape(2.dp)).background(Color(0x55FFFFFF))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(stay.value.coerceIn(0f, 1f)).background(K.Accent))
                    }
                    Spacer(Modifier.width(d(16f)))
                    val dots = minOf(count, 5)
                    for (k in 0 until dots) {
                        val on = k == at % dots
                        Box(Modifier.padding(horizontal = d(3f)).size(d(if (on) 8f else 6f)).clip(CircleShape).background(if (on) K.Accent else Color(0x66FFFFFF)))
                    }
                }
            }
            // The poster in its frame beside the words, always (over the wide picture when there is one).
            run {
                Spacer(Modifier.width(d(30f)))
                SmallPoster(
                    e, info, t, { shown = it },
                    Modifier
                        .fillMaxHeight(if (wide) 0.78f else 0.86f)
                        .aspectRatio(2f / 3f)
                        .graphicsLayer { alpha = text.value }
                        .clip(RoundedCornerShape(d(14f)))
                        .border(d(2f), Brush.linearGradient(listOf(K.Accent, Color(0xFF7A5A00), K.Accent)), RoundedCornerShape(d(14f)))
                )
            }
        }
    }
}

@Composable
private fun Tag(text: String, bg: Color, fg: Color, t: (Float) -> Int, d: (Float) -> Dp) {
    Text(
        text, style = txt(t(15f), true, fg),
        modifier = Modifier.clip(RoundedCornerShape(d(7f))).background(bg).padding(horizontal = d(12f), vertical = d(4f))
    )
}

/**
 * The poster in the frame: the list's picture, else the poster in the server's details, else its wide picture;
 * the next one is tried when one fails to load. With none, RAJA TV's mark and the title, neatly.
 */
@Composable
private fun SmallPoster(e: NewFeed.Entry, info: MovieInfo?, t: (Float) -> Int, onShown: (String) -> Unit, modifier: Modifier) {
    val urls = remember(e.key, info) { listOfNotNull(info?.chosen, e.poster, info?.poster, info?.alt, info?.backdrop).filter { it.startsWith("http") }.distinct() }
    var n by remember(e.key, urls) { mutableStateOf(0) }
    Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFF1C1A12), Color(0xFF0B0B0D)))), contentAlignment = Alignment.Center) {
        val u = urls.getOrNull(n)
        if (u != null) {
            AsyncImage(model = u, contentDescription = null, contentScale = ContentScale.Crop, onError = { n++ }, onSuccess = { onShown(u) }, modifier = Modifier.fillMaxSize())
            // Every poster in RAJA TV's look (one chosen in the panel already has it): dark at the top and the
            // foot, the mark at the top, a gold line and the name RAJA TV at the foot.
            if (u != info?.chosen) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xB3070708), 0.18f to Color.Transparent, 0.78f to Color.Transparent, 1f to Color(0xE6070708))))
                Row(Modifier.align(Alignment.TopStart).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(Modifier.height(t(30f).dp))
                }
                Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(40.dp).height(3.dp).background(K.Accent))
                    Spacer(Modifier.height(6.dp))
                    Text("RAJA TV", style = txt(t(15f), true).copy(brush = GoldText))
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                Text("RAJA TV", style = txt(t(26f), true).copy(brush = GoldText))
                Text(e.title, style = txt(t(18f), true, Color.White), textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** The country as an Arabic adjective for the common ones («تركي»), else as the server writes it; English as given. */
internal fun countryLabel(raw: String): String? {
    val first = raw.split(',', '/', '،', '|').map { it.trim() }.firstOrNull { it.isNotBlank() } ?: return null
    if (Lang.en) return first
    return countryKnown(first) ?: first
}

private val COUNTRIES = mapOf(
        "saudi" to "سعودي", "kuwait" to "كويتي", "turk" to "تركي", "egypt" to "مصري", "emirates" to "إماراتي", "uae" to "إماراتي",
        "qatar" to "قطري", "bahrain" to "بحريني", "oman" to "عماني", "jordan" to "أردني", "syria" to "سوري", "leban" to "لبناني",
        "iraq" to "عراقي", "morocc" to "مغربي", "alger" to "جزائري", "tunis" to "تونسي", "palestin" to "فلسطيني", "yemen" to "يمني",
        "united states" to "أمريكي", "usa" to "أمريكي", "america" to "أمريكي", "united kingdom" to "بريطاني", "uk" to "بريطاني",
        "britain" to "بريطاني", "england" to "بريطاني", "france" to "فرنسي", "spain" to "إسباني", "germany" to "ألماني", "ital" to "إيطالي",
        "india" to "هندي", "korea" to "كوري", "japan" to "ياباني", "china" to "صيني", "canada" to "كندي", "mexic" to "مكسيكي",
        "brazil" to "برازيلي", "russia" to "روسي", "iran" to "إيراني", "pakistan" to "باكستاني", "australia" to "أسترالي",
        "سعود" to "سعودي", "كويت" to "كويتي", "ترك" to "تركي", "مصر" to "مصري", "إمارات" to "إماراتي", "امارات" to "إماراتي",
        "خليج" to "خليجي", "سوري" to "سوري", "لبنان" to "لبناني", "عراق" to "عراقي", "هند" to "هندي", "كوري" to "كوري",
        "ياباني" to "ياباني", "صين" to "صيني", "اسبان" to "إسباني", "إسبان" to "إسباني", "مغرب" to "مغربي", "اردن" to "أردني", "أردن" to "أردني",
    )

/** The Arabic adjective when [raw] names a country in the list («Turkey», «مسلسلات تركية» → «تركي»), else null. */
internal fun countryKnown(raw: String): String? {
    val k = raw.trim().lowercase()
    if (k.isEmpty()) return null
    // A key counts only at the start of a word (or after «ال»): «romance» is not Oman, «مشتركة» is not Turkish.
    return COUNTRIES.entries.firstOrNull { (key, _) ->
        if (key in setOf("uk", "usa", "uae")) k == key || Regex("(^|[^\\p{L}])$key([^\\p{L}]|$)").containsMatchIn(k)
        else Regex("(^|[^\\p{L}]|ال)$key").containsMatchIn(k)
    }?.value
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
