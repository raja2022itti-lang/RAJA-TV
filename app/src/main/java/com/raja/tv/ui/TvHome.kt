@file:OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)

package com.raja.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.raja.tv.R
import com.raja.tv.data.*
import com.raja.tv.player.LivePlay
import com.raja.tv.player.VodItem
import com.raja.tv.player.VodPlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

/** A film or series for the home's banner, with its wide picture when the server has one. */
class Featured(val movie: Movie?, val show: Show?, val info: MovieInfo?) {
    val name get() = plainName(movie?.name ?: show?.name.orEmpty())
    val poster get() = movie?.poster ?: show?.poster
    val wide get() = info?.backdrop?.takeIf { it.startsWith("http") }
}

/** The banner's titles, asked from the server once for each loading of the subscription. */
private object Banner {
    val titles = MutableStateFlow<List<Featured>>(emptyList())
    private var done = 0L

    suspend fun load(c: Catalog) {
        if (c.loadedAt == done && titles.value.isNotEmpty()) return
        val hiddenM = Repo.hiddenCategoryIds(c.movieCats)
        val hiddenS = Repo.hiddenCategoryIds(c.showCats)
        val films = newestFirst(c.movies.filter { it.categoryId !in hiddenM }, { it.added }, 7).first.map { Featured(it, null, Repo.movieInfo(it)) }
        val shows = newestFirst(c.shows.filter { it.categoryId !in hiddenS }, { it.added }, 5).first.map { Featured(null, it, Repo.showInfo(it)) }
        // Those with a wide picture first; without any, their posters do.
        fun best(l: List<Featured>, n: Int) = l.sortedBy { if (it.wide != null) 0 else 1 }.take(n)
        val f = best(films, 3)
        val s = best(shows, 2)
        titles.value = (0 until maxOf(f.size, s.size)).flatMap { listOfNotNull(f.getOrNull(it), s.getOrNull(it)) }
        done = c.loadedAt
    }
}

/** What the banner shows at one moment: a match of the day, or a title. */
private class Slide(val match: Panel.Fixture?, val title: Featured?)

private class HomeRow(
    val id: String, val title: String, val size: Int, val picture: (Int) -> String?, val card: @Composable (Int, Modifier, () -> Unit) -> Unit
)

@Composable
fun TvHome(state: HomeState) {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    val titles by Banner.titles.collectAsState()
    val today = rememberMatches()
    val matches = remember(today) { today?.let { homeMatches(it) } }
    var asking by remember { mutableStateOf<Panel.Fixture?>(null) }
    LaunchedEffect(catalog.loadedAt) { runCatching { withContext(Dispatchers.IO) { Banner.load(catalog) } } }

    val films = remember(catalog) {
        val hidden = Repo.hiddenCategoryIds(catalog.movieCats)
        newestFirst(catalog.movies.filter { it.categoryId !in hidden }, { it.added }, 24)
    }
    val shows = remember(catalog) {
        val hidden = Repo.hiddenCategoryIds(catalog.showCats)
        newestFirst(catalog.shows.filter { it.categoryId !in hidden }, { it.added }, 24)
    }
    // One card for each film, and one for each series (its last episode).
    val going = remember(resumes) { resumes.distinctBy { it.showId ?: it.key }.take(15) }
    val kept = remember(catalog, favorites) { catalog.channels.filter { "live:${it.id}" in favorites }.take(30) }
    val sports by produceState(emptyList<Channel>(), catalog) {
        value = withContext(Dispatchers.Default) { runCatching { MatchChannel.pictureChoices().take(24) }.getOrDefault(emptyList()) }
    }

    fun openMatch(m: Panel.Fixture) {
        val ch = channelOf(m)
        if (ch != null) playChannel(nav, ch) else asking = m
    }

    fun goOn(r: Resume) {
        val show = r.showId?.let { id -> catalog.shows.firstOrNull { it.id == id } }
        if (show == null) {
            nav.go(Screen.Player(VodPlay(listOf(VodItem(r.key, r.title, playUrl(r.key, r.url), r.poster, r.showId)), 0)))
            return
        }
        scope.launch {
            // The whole season, so the next episode follows by itself.
            val all = runCatching { Repo.episodes(show) }.getOrDefault(emptyList())
            val e = all.firstOrNull { "ep:${it.id}" == r.key }
            if (e == null) nav.go(Screen.ShowDetail(show)) else {
                val season = all.filter { it.season == e.season }
                nav.go(Screen.Player(VodPlay(season.map {
                    VodItem("ep:${it.id}", S.EpisodeTitle.f(show.name, it.season, it.number), playUrl("ep:${it.id}", it.url), it.image ?: show.poster, show.id)
                }, season.indexOf(e))))
            }
        }
    }

    val rows = buildList {
        if (going.isNotEmpty()) add(HomeRow("going", S.ContinueWatching.t, going.size, { going.getOrNull(it)?.poster }) { i, mod, onFocus ->
            val r = going[i]
            WideCard(
                plainName(r.title), if (r.durationMs > r.positionMs) leftText(r.durationMs, r.positionMs) else null, r.poster, 206.dp,
                if (r.durationMs > 0) r.positionMs.toFloat() / r.durationMs else null, mod, onFocus
            ) { goOn(r) }
        })
        if (!matches.isNullOrEmpty()) add(HomeRow("matches", S.MatchesToday.t, matches.size, { null }) { i, mod, onFocus ->
            MatchCard(matches[i], mod, onFocus) { openMatch(matches[i]) }
        })
        val channels = kept.ifEmpty { sports }
        if (channels.isNotEmpty()) add(HomeRow("channels", if (kept.isNotEmpty()) S.FavChannels.t else S.MatchSports.t, channels.size, { channels.getOrNull(it)?.logo }) { i, mod, onFocus ->
            val c = channels[i]
            ChannelTile(c.name, c.logo, mod, onFocus) { nav.go(Screen.Player(LivePlay(channels, i))) }
        })
        if (films.first.isNotEmpty()) add(HomeRow("films", if (films.second) S.FilmsRow.t else S.MoviesFromList.t, films.first.size, { films.first.getOrNull(it)?.poster }) { i, mod, onFocus ->
            val m = films.first[i]
            PosterCard(m.name, m.poster, 118.dp, mod, onFocus = onFocus) { nav.go(Screen.MovieDetail(m)) }
        })
        if (shows.first.isNotEmpty()) add(HomeRow("shows", if (shows.second) S.ShowsRow.t else S.SeriesFromList.t, shows.first.size, { shows.first.getOrNull(it)?.poster }) { i, mod, onFocus ->
            val s = shows.first[i]
            PosterCard(s.name, s.poster, 118.dp, mod, onFocus = onFocus) { nav.go(Screen.ShowDetail(s)) }
        })
    }

    // The banner: a match on now (or the next one, when this subscription has its channel), then the new titles.
    val slides = remember(matches, titles) {
        val first = matches?.firstOrNull { it.state == "in" && channelOf(it) != null } ?: matches?.firstOrNull { it.state == "pre" && channelOf(it) != null }
        listOfNotNull(first?.let { Slide(it, null) }) + titles.map { Slide(null, it) }
    }
    var at by remember { mutableIntStateOf(0) }
    val slide = slides.getOrNull(at % slides.size.coerceAtLeast(1))
    val back = remember { state.homeRow }
    var down by remember { mutableStateOf(back != null && rows.any { it.id == back }) }
    var row by remember { mutableStateOf<String?>(null) }
    var light by remember { mutableStateOf<String?>(null) }
    val bannerFocus = remember { FocusRequester() }
    val cardFocus = remember { FocusRequester() }
    val step = remember { Animatable(0f) }
    LaunchedEffect(at, slides.size, down) {
        step.snapTo(0f)
        if (slides.size < 2 || down) return@LaunchedEffect
        // The next picture is fetched meanwhile, so it comes with its title.
        slides[(at + 1) % slides.size].title?.let { it.wide ?: it.poster }?.let { u -> coil.Coil.imageLoader(context).enqueue(coil.request.ImageRequest.Builder(context).data(u).build()) }
        // Timed by the clock: with the TV's animations turned off, the line fills at once and the banner still waits.
        val line = launch { step.animateTo(1f, tween(9_000, easing = LinearEasing)) }
        delay(9_000)
        line.cancel()
        at = (at + 1) % slides.size
    }
    fun atBanner() {
        down = false
        state.homeRow = null
    }
    LaunchedEffect(Unit) {
        if (down) settle(cardFocus) else settle(bannerFocus)
    }
    BackHandler(enabled = down) { runCatching { bannerFocus.requestFocus() } }

    val screenH = LocalConfiguration.current.screenHeightDp.dp
    val move = if (Ui.motion == Motion.FULL) tween<androidx.compose.ui.unit.Dp>(420, easing = FastOutSlowInEasing) else tween(0)
    val rowsTop by animateDpAsState(if (down) BAR else screenH - 192.dp, move, label = "rows")
    val bannerAlpha by animateFloatAsState(if (down) 0f else 1f, tween(260), label = "banner")

    Box(Modifier.fillMaxSize()) {
        if (down) PictureLight(light)
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = bannerAlpha }) {
            Crossfade(slide, animationSpec = tween(if (Ui.motion == Motion.OFF) 0 else 700), label = "banner") { s -> if (s != null) BannerPicture(s) }
            PageScrim()
            Column(
                Modifier.padding(start = SIDE, end = SIDE, bottom = 212.dp).fillMaxHeight().fillMaxWidth(0.62f),
                verticalArrangement = Arrangement.Bottom
            ) {
                if (slide != null) BannerText(slide)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val m = slide?.match
                    val f = slide?.title
                    TvBtn(
                        if (m != null) S.WatchMatch.t else if (f != null) S.WatchNow.t else S.LiveTv.t, R.drawable.ic_play, main = true,
                        modifier = Modifier.focusRequester(bannerFocus).onFocusChanged { if (it.isFocused) atBanner() }
                    ) {
                        when {
                            m != null -> openMatch(m)
                            f?.movie != null -> nav.go(Screen.Player(VodPlay(listOf(VodItem("movie:${f.movie.id}", f.movie.name, playUrl("movie:${f.movie.id}", f.movie.url), f.movie.poster)), 0)))
                            f?.show != null -> nav.go(Screen.ShowDetail(f.show))
                            else -> nav.tab(Screen.Channels)
                        }
                    }
                    if (slide != null) TvBtn(if (m != null) S.AllMatches.t else S.MoreInfo.t, modifier = Modifier.onFocusChanged { if (it.isFocused) atBanner() }) {
                        when {
                            m != null -> nav.tab(Screen.Matches)
                            f?.movie != null -> nav.go(Screen.MovieDetail(f.movie))
                            f?.show != null -> nav.go(Screen.ShowDetail(f.show))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (slides.size > 1) slides.indices.forEach { i ->
                        Box(Modifier.width(if (i == at) 30.dp else 12.dp).height(3.dp).background(Color(0x55FFFFFF))) {
                            if (i == at) Box(Modifier.fillMaxHeight().fillMaxWidth(step.value).background(K.Text))
                        }
                    }
                }
            }
        }

        val density = LocalDensity.current
        val pin = remember(density) { PinRow(with(density) { 46.dp.toPx() }) }
        val sideways = remember(density) { KeepNext(with(density) { 150.dp.toPx() }) }
        val list = rememberLazyListState(rows.indexOfFirst { it.id == back }.coerceAtLeast(0))
        // Under the banner it is always the first row that shows, also when one arrives later above it.
        LaunchedEffect(down, rows.map { it.id }) { if (!down) list.scrollToItem(0) }
        CompositionLocalProvider(LocalBringIntoViewSpec provides pin) {
            LazyColumn(
                Modifier
                    .offset { IntOffset(0, rowsTop.roundToPx()) }
                    .fillMaxWidth()
                    .height(screenH - BAR)
                    // Up from the first row goes back to the banner, wherever the selection stood in it.
                    .onPreviewKeyEvent { e ->
                        if (e.key == Key.DirectionUp && down && row == rows.firstOrNull()?.id) {
                            if (e.type == KeyEventType.KeyDown) runCatching { bannerFocus.requestFocus() }
                            true
                        } else false
                    }
                    .onFocusChanged { if (it.hasFocus) down = true },
                state = list,
                contentPadding = PaddingValues(bottom = 200.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(rows, key = { it.id }) { r ->
                    Column {
                        Text(r.title, style = head(17), modifier = Modifier.padding(start = SIDE, end = SIDE, top = 6.dp, bottom = 12.dp))
                        CompositionLocalProvider(LocalBringIntoViewSpec provides sideways) {
                            LazyRow(
                                state = rememberLazyListState(if (r.id == back) (state.homeCard - 1).coerceIn(0, r.size - 1) else 0),
                                contentPadding = PaddingValues(horizontal = SIDE),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(r.size) { i ->
                                    val mine = r.id == back && i == state.homeCard.coerceAtMost(r.size - 1)
                                    r.card(i, if (mine) Modifier.focusRequester(cardFocus) else Modifier) {
                                        row = r.id
                                        light = r.picture(i)
                                        state.homeRow = r.id
                                        state.homeCard = i
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (rows.isEmpty() && slide == null) Text(S.NoContent.t, style = txt(16, color = K.Text2), modifier = Modifier.align(Alignment.Center))
        Column(Modifier.align(Alignment.BottomCenter).padding(horizontal = SIDE, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // A film or series the customer asked for is in: opens it in the search.
            RequestReadyStrip { r ->
                if (r.status == "available") {
                    state.query = r.found.ifBlank { r.title }
                    scope.launch { runCatching { Repo.refresh() } }
                    nav.go(Screen.Search)
                } else nav.go(Screen.Request(r.kind, r.title))
            }
        }
        asking?.let { m ->
            MatchChannelPicker(m, { ch ->
                MatchPlace.pick(m, ch)
                playChannel(nav, ch)
            }) {
                asking = null
                runCatching { bannerFocus.requestFocus() }
            }
        }
    }
}

@Composable
private fun BannerPicture(s: Slide) {
    // Settles into place as it comes in.
    val grow = remember { Animatable(if (Ui.motion == Motion.FULL) 1.06f else 1f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(1_600, easing = FastOutSlowInEasing)) }
    Box(Modifier.fillMaxSize().padding(bottom = 90.dp).graphicsLayer { scaleX = grow.value; scaleY = grow.value }) {
        val wide = s.title?.wide
        when {
            s.match != null -> {
                androidx.compose.foundation.Image(painterResource(R.drawable.stadium), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                MatchColours(s.match, Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.46f))
            }
            wide != null -> AsyncImage(wide, null, contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, -0.4f), modifier = Modifier.fillMaxSize())
            else -> {
                // No wide picture on this server: its colours behind, and the poster itself on the far side.
                PictureLight(s.title?.poster)
                AsyncImage(
                    s.title?.poster, null, contentScale = ContentScale.Fit,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 70.dp, top = BAR).height(270.dp).clip(CARD)
                )
            }
        }
    }
}

@Composable
private fun BannerText(s: Slide) {
    val m = s.match
    if (m != null) {
        if (m.state == "in") LiveMark(S.LiveNow.t) else Text(matchTime(m.time) + "  " + S.ScheduleKsaTime.t, style = txt(15, true, K.Accent))
        Row(Modifier.padding(top = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(m.home.name, style = head(34), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (m.state == "in") {
                Text(m.home.score.ifBlank { "0" }, style = head(40, K.Accent))
                Box(Modifier.width(12.dp).height(3.dp).background(K.Text3))
                Text(m.away.score.ifBlank { "0" }, style = head(40, K.Accent))
            } else Text("×", style = head(26, K.Text3))
            Text(m.away.name, style = head(34), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        }
        Facts(null, listOf(m.detail.takeIf { m.state == "in" }, m.competition, channelOf(m)?.let { plainName(it.name) }, m.commentator))
        return
    }
    val t = s.title ?: return
    val i = t.info
    Text(if (t.movie != null) S.FilmAdded.t else S.ShowUpdated.t, style = txt(14, true, K.Accent))
    Text(t.name, style = head(36), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 4.dp))
    Facts(i?.rating ?: t.movie?.rating ?: t.show?.rating, listOf(i?.year, i?.duration, i?.genre?.take(40)))
    (i?.plot ?: t.show?.plot)?.let {
        Text(it, style = txt(15, color = K.Text2), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
    }
}
