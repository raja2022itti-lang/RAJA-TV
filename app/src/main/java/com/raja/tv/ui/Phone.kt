package com.raja.tv.ui

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.view.KeyEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.R
import com.raja.tv.data.Channel
import com.raja.tv.data.Episode
import com.raja.tv.data.Guide
import com.raja.tv.data.Movie
import com.raja.tv.data.MovieInfo
import com.raja.tv.data.Repo
import com.raja.tv.data.Show
import com.raja.tv.data.newestFirst
import com.raja.tv.player.LiveHandoff
import com.raja.tv.player.LivePlay
import com.raja.tv.player.VodItem
import com.raja.tv.player.VodPlay
import com.raja.tv.player.buildPlayer
import kotlinx.coroutines.delay

/**
 * Which kind of device this is. A phone (touch, held upright) gets its own screens: tabs along the bottom,
 * lists for a finger. A TV (or a tablet) keeps the screens made for the remote, untouched.
 */
object Device {
    var phone = false
        private set

    fun init(context: Context) {
        val tv = (context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager)?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            !context.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
        phone = !tv && context.resources.configuration.smallestScreenWidthDp < 600
    }

    /** The phone is held upright on its own screens, and turns on its side for the video and the older screens. */
    fun orient(activity: Activity, screen: Screen) {
        if (!phone) return
        val upright = screen is Screen.Home || screen is Screen.Splash || screen is Screen.MovieDetail || screen is Screen.ShowDetail || screen is Screen.Downloads
        val want = if (upright) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        if (activity.requestedOrientation != want) activity.requestedOrientation = want
    }
}

/** A press of the finger, without the remote's focus ring. */
@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)

// ------------------------------------------------------------------ the shell and its tabs

/** The phone's screens: الرئيسية, القنوات, أفلام, مسلسلات, and the settings, on tabs along the bottom. */
@Composable
fun PhoneShell(state: HomeState) {
    val nav = LocalNav.current
    Column(Modifier.fillMaxSize().background(K.Bg).systemBarsPadding()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (state.phoneTab) {
                0 -> PhoneHome(state)
                1 -> PhoneChannels(state)
                2 -> PhoneTitles(state, series = false)
                else -> PhoneTitles(state, series = true)
            }
        }
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF111113)).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            Tab(R.drawable.ic_home, S.PhoneHome.t, state.phoneTab == 0) { state.phoneTab = 0 }
            Tab(R.drawable.ic_tv, S.Channels.t, state.phoneTab == 1) { state.phoneTab = 1 }
            Tab(R.drawable.ic_movie, S.Movies.t, state.phoneTab == 2) { state.phoneTab = 2 }
            Tab(R.drawable.ic_series, S.Series.t, state.phoneTab == 3) { state.phoneTab = 3 }
            Tab(R.drawable.ic_settings, S.Settings.t, false) { nav.go(Screen.Settings) }
        }
    }
}

@Composable
private fun Tab(icon: Int, label: String, on: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.width(68.dp).tap(onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(icon, if (on) K.Accent else K.Text3, 22.dp)
        Spacer(Modifier.height(3.dp))
        Text(label, style = txt(11, on, if (on) K.Accent else K.Text3), maxLines = 1)
    }
}

@Composable
private fun PhoneTop(title: String) {
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.mipmap.ic_launcher), null, Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)))
            Spacer(Modifier.width(10.dp))
            Text(title, style = txt(20, true), maxLines = 1)
        }
        Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(2.dp).background(Brush.horizontalGradient(listOf(K.Accent, Color.Transparent))))
    }
}

@Composable
private fun Heading(text: String) {
    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(4.dp, 16.dp).clip(RoundedCornerShape(2.dp)).background(K.Accent))
        Spacer(Modifier.width(8.dp))
        Text(text, style = txt(15, true))
    }
}

@Composable
private fun Chip(text: String, on: Boolean, onClick: () -> Unit) {
    Text(
        text, style = txt(13, on, if (on) K.OnAccent else K.Text), maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (on) K.Accent else Color(0xFF111112))
            .border(1.dp, K.Accent.copy(alpha = if (on) 1f else 0.35f), RoundedCornerShape(18.dp))
            .tap(onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun PosterCard(title: String, poster: String?, note: String?, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.tap(onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp))) {
            Picture(poster, Modifier.fillMaxSize())
            if (note != null) Text(
                note, style = txt(10, true, K.OnAccent),
                modifier = Modifier.align(Alignment.TopStart).padding(5.dp).clip(RoundedCornerShape(5.dp)).background(K.Accent).padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        Text(title, style = txt(12), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

// ------------------------------------------------------------------ الرئيسية

@Composable
private fun PhoneHome(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val movies = remember(catalog) {
        val hidden = Repo.hiddenCategoryIds(catalog.movieCats)
        newestFirst(catalog.movies.filter { it.categoryId !in hidden }, { it.added }, 15).first
    }
    val shows = remember(catalog) {
        val hidden = Repo.hiddenCategoryIds(catalog.showCats)
        newestFirst(catalog.shows.filter { it.categoryId !in hidden }, { it.added }, 15).first
    }
    val favChannels = remember(catalog, favorites) { catalog.channels.filter { "live:${it.id}" in favorites }.take(12) }
    val own = remember { listOf(ScheduleChannel.channel(), NewChannel.channel()) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { PhoneTop("RAJA TV") }
        // RAJA TV's own two channels.
        item {
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OwnCard("⚽", S.Schedule.t, S.ScheduleRowSub.t, Modifier.weight(1f)) { nav.go(Screen.Player(LivePlay(own, 0))) }
                OwnCard("🎬", S.NewArrivals.t, S.PhoneNewSub.t, Modifier.weight(1f)) { nav.go(Screen.Player(LivePlay(own, 1))) }
            }
        }
        item {
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(K.Surface)
                    .tap { nav.go(Screen.Downloads) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(R.drawable.ic_download, K.Accent, 22.dp)
                Spacer(Modifier.width(10.dp))
                Text(S.MyDownloads.t, style = txt(15, true), modifier = Modifier.weight(1f))
                val dl by com.raja.tv.data.Downloads.items.collectAsState()
                Text("${dl.count { it.state == com.raja.tv.data.Downloads.State.DONE }}", style = txt(14, true, K.Accent))
            }
        }
        if (favChannels.isNotEmpty()) {
            item { Heading(S.Favorites.t) }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    itemsIndexed(favChannels, key = { _, c -> c.id }) { i, ch ->
                        Box(Modifier.tap { nav.go(Screen.Player(LivePlay(favChannels, i))) }) { Logo(ch.logo, 72.dp, ch.name) }
                    }
                }
            }
        }
        if (movies.isNotEmpty()) {
            item { Heading(S.LatestMovies.t) }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(movies, key = { it.id }) { m -> PosterCard(m.name, m.poster, null, Modifier.width(104.dp)) { nav.go(Screen.MovieDetail(m)) } }
                }
            }
        }
        if (shows.isNotEmpty()) {
            item { Heading(S.LatestSeries.t) }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(shows, key = { it.id }) { s -> PosterCard(s.name, s.poster, null, Modifier.width(104.dp)) { nav.go(Screen.ShowDetail(s)) } }
                }
            }
        }
    }
}

@Composable
private fun OwnCard(icon: String, title: String, sub: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(108.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF2A2208), Color(0xFF0D0D10))))
            .border(1.5.dp, K.Accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .tap(onClick)
            .padding(12.dp)
    ) {
        Text("$icon  $title", style = txt(14, true, K.Accent), maxLines = 2)
        Spacer(Modifier.height(5.dp))
        Text(sub, style = txt(11, color = K.Text2), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// ------------------------------------------------------------------ القنوات

@Composable
private fun PhoneChannels(state: HomeState) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val guide by Repo.guide.collectAsState()
    val now = rememberNow()
    val cats = remember(catalog) { Repo.visible(catalog.liveCats) }
    val channels = remember(catalog, state.liveCat, favorites) { channelsOf(catalog, state.liveCat, favorites) }
    // The one player of the screen: handed to the full screen and taken back, so the line keeps one connection.
    val handed = remember { LiveHandoff.take() }
    val player = remember { handed?.first ?: buildPlayer(context, live = true) }
    val handedOff = remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { if (!handedOff.value) player.release() } }
    var index by remember(state.liveCat) {
        mutableIntStateOf(handed?.second?.let { u -> channels.indexOfFirst { it.url == u } }?.takeIf { it >= 0 } ?: state.liveIndex.coerceIn(0, (channels.size - 1).coerceAtLeast(0)))
    }
    val ch = channels.getOrNull(index)

    fun fullScreen() {
        if (ch == null) return
        state.liveIndex = index
        handedOff.value = true
        LiveHandoff.give(player, ch.url)
        nav.go(Screen.Player(LivePlay(channels, index)))
    }

    Column(Modifier.fillMaxSize()) {
        // The picture on top; a touch opens it full screen.
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            PreviewVideo(player, ch, handed?.second, Modifier.fillMaxSize())
            if (ScheduleChannel.isIt(ch)) ScheduleBroadcast(Modifier.fillMaxSize())
            if (NewChannel.isIt(ch)) NewBroadcast(Modifier.fillMaxSize())
            // Over the video view, so the touch is not lost in it.
            Box(Modifier.fillMaxSize().tap { fullScreen() })
        }
        if (ch != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(ch.name, style = txt(15, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val (on, next) = remember(guide, ch, now) { Guide.nowAndNext(Repo.programmes(ch), now) }
                    if (on != null) Text(
                        S.NowLabel.t + " " + on.title + (next?.let { "  ·  " + S.NextLabel.f(it.title) } ?: ""),
                        style = txt(12, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    S.FullScreen.t, style = txt(13, true, K.OnAccent),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(K.Accent).tap { fullScreen() }.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            item { Chip("RAJA TV", state.liveCat == HomeState.RAJA) { state.liveCat = HomeState.RAJA } }
            item { Chip(S.AllChannels.t, state.liveCat == HomeState.ALL) { state.liveCat = HomeState.ALL } }
            item { Chip(S.Favorites.t, state.liveCat == HomeState.FAVORITES) { state.liveCat = HomeState.FAVORITES } }
            items(cats, key = { it.id }) { c -> Chip(catLabel(c.name), state.liveCat == c.id) { state.liveCat = c.id } }
        }
        if (channels.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(30.dp), contentAlignment = Alignment.Center) {
                Text(if (state.liveCat == HomeState.FAVORITES) S.NoFavChannels.t else S.NoChannels.t, style = txt(15, color = K.Text2))
            }
        } else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            itemsIndexed(channels, key = { i, c -> "$i:${c.id}" }) { i, c ->
                val on = remember(guide, c, now) { Guide.nowAndNext(Repo.programmes(c), now).first }
                val fav = "live:${c.id}" in favorites
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(K.Surface)
                        .then(if (i == index) Modifier.border(1.5.dp, K.Accent, RoundedCornerShape(12.dp)) else Modifier)
                        // First touch shows it on top; a touch on the one showing opens it full screen.
                        .tap { if (i == index) fullScreen() else { index = i; state.liveIndex = i } }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Logo(c.logo, 42.dp, c.name)
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, style = txt(14, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        on?.let { Text(it.title, style = txt(11, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    Text(
                        if (fav) "★" else "☆", style = txt(20, color = if (fav) K.Accent else K.Text3),
                        modifier = Modifier.clip(CircleShape).tap { Repo.toggleFavorite("live:${c.id}") }.padding(8.dp)
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ أفلام / مسلسلات

@Composable
private fun PhoneTitles(state: HomeState, series: Boolean) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val cats = remember(catalog, series) { Repo.visible(if (series) catalog.showCats else catalog.movieCats) }
    val cat = if (series) state.showCat else state.movieCat
    val find = if (series) state.showFind else state.movieFind
    fun setCat(c: String) { if (series) state.showCat = c else state.movieCat = c }
    val hidden = remember(catalog, series) { Repo.hiddenCategoryIds(if (series) catalog.showCats else catalog.movieCats) }
    // One list of (id, name, poster, added, open) for both kinds.
    val all = remember(catalog, series, hidden) {
        if (series) catalog.shows.filter { it.categoryId !in hidden }.map { Card(it.id, it.name, it.poster, it.categoryId, it.added, null, it) }
        else catalog.movies.filter { it.categoryId !in hidden }.map { Card(it.id, it.name, it.poster, it.categoryId, it.added, it, null) }
    }
    val dated = remember(all) { all.any { it.added > 0 } }
    val listed = remember(all, cat, find) {
        val q = normalize(find)
        val base = when (cat) {
            HomeState.ALL -> all
            HomeState.RECENT -> all.filter { it.added > 0 }.sortedByDescending { it.added }.take(120)
            else -> all.filter { it.cat == cat }
        }
        if (q.isBlank()) base else base.filter { normalize(it.name).contains(q) }
    }
    Column(Modifier.fillMaxSize()) {
        PhoneTop(if (series) S.Series.t else S.Movies.t)
        // Search by name, as it is typed.
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(K.Surface).padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🔍", style = txt(14))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (find.isEmpty()) Text(S.Search.t, style = txt(14, color = K.Text3))
                BasicTextField(
                    value = find,
                    onValueChange = { v -> if (v.length <= 60) { if (series) state.showFind = v else state.movieFind = v } },
                    singleLine = true, textStyle = txt(14), cursorBrush = SolidColor(K.Accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (find.isNotEmpty()) Text("✕", style = txt(15, color = K.Text2), modifier = Modifier.tap { if (series) state.showFind = "" else state.movieFind = "" }.padding(horizontal = 4.dp))
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            item { Chip(if (series) S.AllSeries.t else S.AllMovies.t, cat == HomeState.ALL) { setCat(HomeState.ALL) } }
            if (dated) item { Chip(if (series) S.RecentSeries.t else S.RecentMovies.t, cat == HomeState.RECENT) { setCat(HomeState.RECENT) } }
            items(cats, key = { it.id }) { c -> Chip(catLabel(c.name), cat == c.id) { setCat(c.id) } }
        }
        if (listed.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(30.dp), contentAlignment = Alignment.Center) {
                Text(if (series) S.NoSeries.t else S.NoMovies.t, style = txt(15, color = K.Text2))
            }
        } else LazyVerticalGrid(
            GridCells.Fixed(3), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(listed, key = { it.id }) { c ->
                PosterCard(c.name, c.poster, null, Modifier) {
                    c.movie?.let { nav.go(Screen.MovieDetail(it)) }
                    c.show?.let { nav.go(Screen.ShowDetail(it)) }
                }
            }
        }
    }
}

private class Card(val id: String, val name: String, val poster: String?, val cat: String, val added: Long, val movie: Movie?, val show: Show?)

private fun normalize(s: String) = s.trim().lowercase().replace(Regex("[أإآ]"), "ا").replace('ة', 'ه').replace('ى', 'ي')

// ------------------------------------------------------------------ a film's page, a series' page

private fun minutesOf(ms: Long): String {
    val m = ms / 60_000
    return if (m >= 60) "${m / 60}:${(m % 60).toString().padStart(2, '0')}" else "$m د"
}

@Composable
private fun BigButton(text: String, primary: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        text, style = txt(15, true, if (primary) K.OnAccent else K.Text), maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (primary) K.Accent else K.Surface2)
            .tap(onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

@Composable
fun PhoneMovieScreen(movie: Movie) {
    val nav = LocalNav.current
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    val info by produceState<MovieInfo?>(null, movie.id) { value = Repo.movieInfo(movie) }
    val key = "movie:${movie.id}"
    val resume = resumes.firstOrNull { it.key == key }
    fun play() = nav.go(Screen.Player(VodPlay(listOf(VodItem(key, movie.name, playUrl(key, movie.url), movie.poster)), 0)))
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).systemBarsPadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row {
                Picture(movie.poster, Modifier.width(130.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(movie.name, style = txt(19, true), maxLines = 4, overflow = TextOverflow.Ellipsis)
                    val i = info
                    listOfNotNull(i?.year, i?.duration, (i?.rating ?: movie.rating)?.let { "★ $it" }).joinToString("  ·  ").takeIf { it.isNotBlank() }
                        ?.let { Text(it, style = txt(13, color = K.Accent)) }
                    i?.genre?.let { Text(it, style = txt(12, color = K.Text2), maxLines = 2) }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton(if (resume != null) S.ResumeFrom.f(minutesOf(resume.positionMs)) else S.Play.t, true, Modifier.weight(1f)) { play() }
                BigButton(if (key in favorites) "★" else "☆", false) { Repo.toggleFavorite(key) }
            }
        }
        if (resume != null) item { BigButton(S.FromStart.t, false) { Repo.clearResume(key); play() } }
        item { DownloadButton(com.raja.tv.data.Downloads.Item(key, movie.name, movie.poster, movie.url), Modifier.fillMaxWidth()) }
        info?.plot?.let { p -> item { Text(p, style = txt(14, color = K.Text2)) } }
        info?.cast?.let { c -> item { Text(c, style = txt(12, color = K.Text3), maxLines = 3, overflow = TextOverflow.Ellipsis) } }
    }
}

@Composable
fun PhoneShowScreen(show: Show) {
    val nav = LocalNav.current
    val favorites by Repo.favorites.collectAsState()
    var failed by remember { mutableStateOf(false) }
    val episodes by produceState<List<Episode>?>(null, show.id) {
        value = try {
            Repo.episodes(show)
        } catch (e: Exception) {
            failed = true
            emptyList()
        }
    }
    val seasons = remember(episodes) { episodes.orEmpty().map { it.season }.distinct().sorted() }
    var season by remember { mutableIntStateOf(-1) }
    val current = if (season in seasons) season else seasons.firstOrNull() ?: 1
    val inSeason = remember(episodes, current) { episodes.orEmpty().filter { it.season == current } }
    val key = "show:${show.id}"
    fun play(i: Int) {
        val items = inSeason.map { e -> VodItem("ep:${e.id}", S.EpisodeTitle.f(show.name, e.season, e.number), playUrl("ep:${e.id}", e.url), e.image ?: show.poster, show.id) }
        nav.go(Screen.Player(VodPlay(items, i)))
    }
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).systemBarsPadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row {
                Picture(show.poster, Modifier.width(120.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(show.name, style = txt(19, true), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    show.rating?.let { Text("★ $it", style = txt(13, color = K.Accent)) }
                    BigButton(if (key in favorites) S.InFavorites.t else S.AddFavorite.t, false) { Repo.toggleFavorite(key) }
                }
            }
        }
        show.plot?.let { p -> item { Text(p, style = txt(13, color = K.Text2), maxLines = 6, overflow = TextOverflow.Ellipsis) } }
        when {
            episodes == null -> item { Text(S.Loading.t, style = txt(14, color = K.Text2)) }
            failed || episodes.orEmpty().isEmpty() -> item { Text(S.PhoneNoEpisodes.t, style = txt(14, color = K.Text2)) }
            else -> {
                if (seasons.size > 1) item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(seasons, key = { it }) { s -> Chip(S.PhoneSeason.f(s), s == current) { season = s } }
                    }
                }
                item { BigButton(S.DlSeason.f(current), false) { com.raja.tv.data.Downloads.add(inSeason.map { e -> episodeDownload(show, e) }) } }
                itemsIndexed(inSeason, key = { _, e -> e.id }) { i, e ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(K.Surface).tap { play(i) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("▶", style = txt(16, true, K.Accent), modifier = Modifier.padding(horizontal = 8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(S.PhoneEpisode.f(e.number) + if (e.title.isNotBlank()) "  ·  ${e.title}" else "", style = txt(14, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            e.plot?.let { Text(it, style = txt(11, color = K.Text2), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                        }
                        DownloadButton(episodeDownload(show, e), small = true)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ the video, by touch

/**
 * The video on a phone: a touch anywhere shows, for a few seconds, buttons for what the remote does (play and
 * pause, back and forward, the channel before and after, the list, the options, leave). Each presses the
 * remote's own key, so the player itself is not changed, and its lists stay touchable underneath.
 */
@Composable
fun PhonePlayerFrame(live: Boolean, onExit: () -> Unit, content: @Composable () -> Unit) {
    val activity = LocalContext.current as? Activity
    var shown by remember { mutableStateOf(false) }
    var touches by remember { mutableIntStateOf(0) }
    LaunchedEffect(touches) {
        if (touches == 0) return@LaunchedEffect
        delay(4_000)
        shown = false
    }
    fun key(code: Int) {
        activity?.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        activity?.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            // Seen on the way down to the player, and left for it: nothing is taken from what is underneath.
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (waitForUpOrCancellation(PointerEventPass.Initial) != null) {
                    shown = true
                    touches++
                }
            }
        }
    ) {
        content()
        if (shown) Row(
            Modifier.align(Alignment.TopCenter).padding(top = 14.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xB3000000)).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Round("✕") { onExit() }
            if (live) {
                Round("▲") { key(KeyEvent.KEYCODE_CHANNEL_UP) }
                Round("☰") { key(KeyEvent.KEYCODE_DPAD_CENTER) }
                Round("▼") { key(KeyEvent.KEYCODE_CHANNEL_DOWN) }
            } else {
                Round("⏪") { key(KeyEvent.KEYCODE_MEDIA_REWIND) }
                Round("⏯") { key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
                Round("⏩") { key(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD) }
            }
            Round("⚙") { key(KeyEvent.KEYCODE_MENU) }
        }
    }
}

@Composable
private fun Round(label: String, onClick: () -> Unit) {
    Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFF1B1B1F)).border(1.dp, K.Accent.copy(alpha = 0.5f), CircleShape).tap(onClick), contentAlignment = Alignment.Center) {
        Text(label, style = txt(20, true, K.Accent))
    }
}
