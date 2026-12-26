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
import android.content.Intent
import android.net.Uri

// ------------------------------------------------------------------ films and series

/** The films, every category along the top and the posters under it. */
@Composable
fun TvFilms(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    val cats = remember(catalog) { plainCats(Repo.visible(catalog.movieCats)) }
    val dated = remember(catalog) { catalog.movies.any { it.added > 0L } }
    val going = resumes.any { it.key.startsWith("movie:") }
    val items = remember(cats, Lang.code, dated, going) {
        catItems(buildList {
            if (dated) add(CatItem(HomeState.RECENT, S.RecentMovies.t))
            add(CatItem(HomeState.ALL, S.AllMovies.t))
            if (going) add(CatItem(HomeState.RESUME, S.ContinueWatching.t))
            add(CatItem(HomeState.FAVORITES, S.FavShort.t))
        }, cats)
    }
    val movies = remember(catalog, state.movieCat, favorites, resumes) {
        val hidden = Repo.hiddenCategoryIds(catalog.movieCats)
        val shown = catalog.movies.filter { it.categoryId !in hidden }
        when (state.movieCat) {
            HomeState.RECENT -> shown.sortedByDescending { it.added }.take(150)
            HomeState.RESUME -> {
                val byId = catalog.movies.associateBy { it.id }
                resumes.filter { it.key.startsWith("movie:") }.mapNotNull { byId[it.key.removePrefix("movie:")] }
            }
            HomeState.FAVORITES -> catalog.movies.filter { "movie:${it.id}" in favorites }
            HomeState.ALL -> shown
            else -> catalog.movies.filter { it.categoryId == state.movieCat }
        }
    }
    val listed = remember(movies, state.movieSort) { arrange(movies, { it.name }, { it.added }, state.movieSort, "") }
    Titles(
        items, state.movieCat, { state.movieCat = it; state.movieAt = -1 }, state.movieSort, { state.movieSort = it; state.movieAt = -1 }, dated,
        if (Repo.store.account?.panel == true) S.RequestMovie.t else null, { nav.go(Screen.Request("movie")) },
        listed, S.NoMoviesHere.t, state.movieAt, { it.name }, { it.poster }
    ) { i, m ->
        state.movieAt = i
        nav.go(Screen.MovieDetail(m))
    }
}

@Composable
fun TvShows(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    val cats = remember(catalog) { plainCats(Repo.visible(catalog.showCats)) }
    val dated = remember(catalog) { catalog.shows.any { it.added > 0L } }
    val going = remember(resumes) { resumes.mapNotNull { it.showId }.distinct() }
    val items = remember(cats, Lang.code, dated, going.isNotEmpty()) {
        catItems(buildList {
            if (dated) add(CatItem(HomeState.RECENT, S.RecentSeries.t))
            add(CatItem(HomeState.ALL, S.AllSeries.t))
            if (going.isNotEmpty()) add(CatItem(HomeState.RESUME, S.ContinueWatching.t))
            add(CatItem(HomeState.FAVORITES, S.FavShort.t))
        }, cats)
    }
    val shows = remember(catalog, state.showCat, favorites, going) {
        val hidden = Repo.hiddenCategoryIds(catalog.showCats)
        val shown = catalog.shows.filter { it.categoryId !in hidden }
        when (state.showCat) {
            HomeState.RECENT -> shown.sortedByDescending { it.added }.take(150)
            HomeState.RESUME -> {
                val byId = catalog.shows.associateBy { it.id }
                going.mapNotNull { byId[it] }
            }
            HomeState.FAVORITES -> catalog.shows.filter { "show:${it.id}" in favorites }
            HomeState.ALL -> shown
            else -> catalog.shows.filter { it.categoryId == state.showCat }
        }
    }
    val listed = remember(shows, state.showSort) { arrange(shows, { it.name }, { it.added }, state.showSort, "") }
    Titles(
        items, state.showCat, { state.showCat = it; state.showAt = -1 }, state.showSort, { state.showSort = it; state.showAt = -1 }, dated,
        if (Repo.store.account?.panel == true) S.RequestShow.t else null, { nav.go(Screen.Request("series")) },
        listed, S.NoSeriesHere.t, state.showAt, { it.name }, { it.poster }
    ) { i, s ->
        state.showAt = i
        nav.go(Screen.ShowDetail(s))
    }
}

private const val ACROSS = 7

@Composable
private fun <T> Titles(
    cats: List<CatItem>, cat: String, onCat: (String) -> Unit, sort: Sort, onSort: (Sort) -> Unit, dated: Boolean,
    ask: String?, onAsk: () -> Unit,
    list: List<T>, empty: String, last: Int, name: (T) -> String, poster: (T) -> String?, onOpen: (Int, T) -> Unit
) {
    val scope = rememberCoroutineScope()
    val chip = remember { FocusRequester() }
    val card = remember { FocusRequester() }
    val back = remember { last.takeIf { it in list.indices } }
    var inGrid by remember { mutableStateOf(false) }
    var light by remember { mutableStateOf<String?>(null) }
    var wanted by remember { mutableStateOf(cat) }
    val grid = rememberLazyGridState(((back ?: 0) / ACROSS * ACROSS))
    LaunchedEffect(Unit) { settle(if (back != null) card else chip) }
    // The category follows the selection once it rests, so running along them stays quick.
    LaunchedEffect(wanted) {
        if (wanted == cat) return@LaunchedEffect
        delay(280)
        onCat(wanted)
        grid.scrollToItem(0)
    }
    BackHandler(enabled = inGrid) {
        scope.launch {
            grid.scrollToItem(0)
            runCatching { chip.requestFocus() }
        }
    }
    val open = cats.indexOfFirst { it.id == wanted }.coerceAtLeast(0)
    Box(Modifier.fillMaxSize()) {
        PictureLight(light ?: list.firstOrNull()?.let(poster))
        Column(Modifier.fillMaxSize().padding(top = BAR + 4.dp)) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalBringIntoViewSpec provides remember(density) { KeepNext(with(density) { 160.dp.toPx() }) }) {
                LazyRow(
                    Modifier.fillMaxWidth().focusProperties { enter = { chip } }.focusGroup().onFocusChanged { if (it.hasFocus) inGrid = false },
                    state = rememberLazyListState((open - 2).coerceAtLeast(0)),
                    contentPadding = PaddingValues(horizontal = SIDE), horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(cats, key = { _, c -> c.id }) { i, c ->
                        TvChip(c.name, c.id == wanted, (if (i == open) Modifier.focusRequester(chip) else Modifier).onFocusChanged { if (it.isFocused) wanted = c.id }) {
                            wanted = c.id
                        }
                    }
                    item(key = "*order") {
                        val orders = if (dated) listOf(Sort.SOURCE, Sort.NEW, Sort.OLD, Sort.ARABIC, Sort.AZ) else listOf(Sort.SOURCE, Sort.ARABIC, Sort.AZ)
                        val label = when (sort) { Sort.SOURCE -> S.OrderServer; Sort.NEW -> S.SortNew; Sort.OLD -> S.SortOld; Sort.AZ -> S.OrderLatin; Sort.ARABIC -> S.OrderArabic }
                        TvChip(S.OrderBy.f(label.t), false, icon = R.drawable.ic_grid) { onSort(orders[(orders.indexOf(sort) + 1) % orders.size]) }
                    }
                    if (ask != null) item(key = "*ask") { TvChip(ask, false, icon = R.drawable.ic_movie, onClick = onAsk) }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (list.isEmpty()) Empty(empty)
            else {
                CompositionLocalProvider(LocalBringIntoViewSpec provides remember(density) { PinRow(with(density) { 14.dp.toPx() }) }) {
                    LazyVerticalGrid(
                        GridCells.Fixed(ACROSS), Modifier.fillMaxSize().onFocusChanged { if (it.hasFocus) inGrid = true }, state = grid,
                        contentPadding = PaddingValues(start = SIDE, end = SIDE, top = 8.dp, bottom = 180.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        gridItems(list) { i, t ->
                            PosterCard(name(t), poster(t), 114.dp, if (i == back) Modifier.focusRequester(card) else Modifier, onFocus = { light = poster(t) }) { onOpen(i, t) }
                        }
                    }
                }
            }
        }
    }
}

private fun mark(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) String.format(java.util.Locale.US, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
    else String.format(java.util.Locale.US, "%d:%02d", s / 60, s % 60)
}

/** A title's page: its wide picture across the screen (or its poster and colours), its story, what can be done with it. */
@Composable
private fun TitlePage(
    name: String, poster: String?, info: MovieInfo?, rating: String?, facts: List<String?>, plot: String?, people: String?,
    below: androidx.compose.ui.unit.Dp, buttons: @Composable RowScope.() -> Unit, under: @Composable ColumnScope.() -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        val wide = info?.backdrop?.takeIf { it.startsWith("http") }
        PictureLight(poster)
        if (wide != null) {
            var shown by remember(wide) { mutableStateOf(false) }
            val a by animateFloatAsState(if (shown) 1f else 0f, tween(if (Ui.motion == Motion.OFF) 0 else 500), label = "wide")
            AsyncImage(wide, null, contentScale = ContentScale.Crop, onSuccess = { shown = true }, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = a })
        } else if (!poster.isNullOrBlank()) {
            AsyncImage(poster, null, contentScale = ContentScale.Fit, modifier = Modifier.align(Alignment.TopEnd).padding(end = 64.dp, top = 34.dp).height(260.dp).clip(CARD))
        }
        PageScrim()
        Column(Modifier.fillMaxSize().padding(top = 26.dp)) {
            Column(Modifier.padding(horizontal = SIDE).fillMaxWidth(0.62f).height(196.dp), verticalArrangement = Arrangement.Bottom) {
                Text(name, style = head(32), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Facts(rating, facts, Modifier.padding(top = 2.dp, bottom = 8.dp))
                plot?.let { Text(it, style = txt(15, color = K.Text2), maxLines = 3, overflow = TextOverflow.Ellipsis) }
                people?.let { Text(it, style = txt(13, color = K.Text3), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)) }
            }
            Row(Modifier.padding(start = SIDE, end = SIDE, top = 14.dp, bottom = below), horizontalArrangement = Arrangement.spacedBy(10.dp), content = buttons)
            under()
        }
    }
}

@Composable
fun TvMoviePage(movie: Movie) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    val info by produceState<MovieInfo?>(null, movie.id) { value = Repo.movieInfo(movie) }
    val key = "movie:${movie.id}"
    val resume = resumes.firstOrNull { it.key == key }
    val similar = remember(catalog, movie) { catalog.movies.filter { it.categoryId == movie.categoryId && it.id != movie.id }.take(20) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { settle(first) }
    fun play() = nav.go(Screen.Player(VodPlay(listOf(VodItem(key, movie.name, playUrl(key, movie.url), movie.poster)), 0)))
    val i = info
    TitlePage(
        plainName(movie.name), movie.poster, i, i?.rating ?: movie.rating, listOf(i?.year, i?.duration, i?.genre?.take(40)), i?.plot, i?.cast?.let { S.Cast.f(it) }, 34.dp,
        buttons = {
            TvBtn(if (resume != null) S.ResumeAt.f(mark(resume.positionMs)) else S.WatchFilm.t, R.drawable.ic_play, main = true, modifier = Modifier.focusRequester(first)) { play() }
            if (resume != null) TvBtn(S.FromStart.t) {
                Repo.clearResume(key)
                play()
            }
            i?.trailer?.let { t ->
                TvBtn(S.Trailer.t) {
                    val url = if (t.startsWith("http")) t else "https://www.youtube.com/watch?v=$t"
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                }
            }
            TvBtn(if (key in favorites) S.Kept.t else S.KeepIt.t, R.drawable.ic_star) { Repo.toggleFavorite(key) }
            TvDownload(Downloads.Item(key, movie.name, movie.poster, movie.url))
        }
    ) {
        if (similar.isNotEmpty()) {
            Text(S.Similar.t, style = head(16), modifier = Modifier.padding(start = SIDE, end = SIDE, bottom = 10.dp))
            val density = LocalDensity.current
            CompositionLocalProvider(LocalBringIntoViewSpec provides remember(density) { KeepNext(with(density) { 130.dp.toPx() }) }) {
                LazyRow(contentPadding = PaddingValues(horizontal = SIDE), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(similar, key = { it.id }) { m -> PosterCard(m.name, m.poster, 104.dp) { nav.go(Screen.MovieDetail(m)) } }
                }
            }
        }
    }
}

/** The download button in the TV's look: download, its progress (a press pauses), go on, or done. */
@Composable
private fun TvDownload(item: Downloads.Item, small: Boolean = false, modifier: Modifier = Modifier) {
    val all by Downloads.items.collectAsState()
    val now = all.firstOrNull { it.key == item.key }
    val bare = Regex("^[^\\p{L}\\d]+")
    val label = when (now?.state) {
        null -> S.DlStart.t.replace(bare, "")
        Downloads.State.QUEUED -> S.DlQueuedShort.t.replace(bare, "")
        Downloads.State.RUNNING -> if (now.total > 0) "${(now.progress * 100).toInt()}%" else sizeText(now.done)
        Downloads.State.PAUSED, Downloads.State.WAITING -> S.DlGoOn.t
        Downloads.State.DONE -> S.DlDoneShort.t.replace(bare, "")
        Downloads.State.FAILED -> S.DlRetry.t.replace(bare, "")
    }
    TvBtn(label, R.drawable.ic_download, modifier = modifier, small = small) {
        when (now?.state) {
            null, Downloads.State.FAILED -> Downloads.add(listOf(item))
            Downloads.State.QUEUED, Downloads.State.RUNNING -> Downloads.pause(item.key)
            Downloads.State.PAUSED, Downloads.State.WAITING -> Downloads.resume(item.key)
            Downloads.State.DONE -> {}
        }
    }
}

@Composable
fun TvShowPage(show: Show) {
    val nav = LocalNav.current
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    var failed by remember { mutableStateOf(false) }
    val info by produceState<MovieInfo?>(null, show.id) { value = Repo.showInfo(show) }
    val episodes by produceState<List<Episode>?>(null, show.id) {
        value = try {
            Repo.episodes(show)
        } catch (e: Exception) {
            failed = true
            emptyList()
        }
    }
    val all = episodes.orEmpty()
    val seasons = remember(episodes) { all.map { it.season }.distinct().sorted() }
    // The episode watched last, to go on from it.
    val last = remember(resumes, episodes) {
        val ids = all.mapTo(HashSet()) { "ep:${it.id}" }
        resumes.firstOrNull { it.key in ids }?.let { r -> all.firstOrNull { "ep:${it.id}" == r.key } }
    }
    var season by remember { mutableIntStateOf(-1) }
    val now = if (season in seasons) season else last?.season ?: seasons.firstOrNull() ?: 1
    val list = remember(episodes, now) { all.filter { it.season == now } }
    var on by remember(now) { mutableStateOf<Episode?>(null) }
    val showKey = "show:${show.id}"
    val first = remember { FocusRequester() }
    LaunchedEffect(episodes != null) { settle(first) }

    fun play(l: List<Episode>, i: Int) = nav.go(Screen.Player(VodPlay(l.map { e ->
        VodItem("ep:${e.id}", S.EpisodeTitle.f(show.name, e.season, e.number), playUrl("ep:${e.id}", e.url), e.image ?: show.poster, show.id)
    }, i)))

    val i = info
    TitlePage(
        plainName(show.name), show.poster, i, i?.rating ?: show.rating,
        listOf(i?.year, if (seasons.isNotEmpty()) S.SeasonsCount.f(seasons.size) else null, episodes?.let { S.EpisodesCount.f(it.size) }, i?.genre?.take(30)),
        i?.plot ?: show.plot, null, 14.dp,
        buttons = {
            if (last != null) TvBtn(S.GoOnEpisode.f(last.season, last.number), R.drawable.ic_play, main = true, modifier = Modifier.focusRequester(first)) {
                val l = all.filter { it.season == last.season }
                play(l, l.indexOf(last).coerceAtLeast(0))
            } else if (all.isNotEmpty()) TvBtn(S.FirstEpisode.t, R.drawable.ic_play, main = true, modifier = Modifier.focusRequester(first)) {
                play(all.filter { it.season == all.first().season }, 0)
            }
            TvBtn(if (showKey in favorites) S.Kept.t else S.KeepIt.t, R.drawable.ic_star, modifier = if (all.isEmpty()) Modifier.focusRequester(first) else Modifier) { Repo.toggleFavorite(showKey) }
            if (list.isNotEmpty()) TvBtn(S.DlSeason.f(now).replace(Regex("^[^\\p{L}]+"), ""), R.drawable.ic_download) { Downloads.add(list.map { episodeDownload(show, it) }) }
        }
    ) {
        if (episodes == null || list.isEmpty()) {
            Text(
                if (episodes == null) S.Loading.t else if (failed) S.EpisodesFailed.t else S.NoEpisodes.t,
                style = txt(15, color = K.Text2), modifier = Modifier.padding(horizontal = SIDE)
            )
            return@TitlePage
        }
        // Coming down to the seasons lands on the one that is open.
        val open = remember { FocusRequester() }
        if (seasons.size > 1) LazyRow(
            Modifier.padding(bottom = 10.dp).focusProperties { enter = { open } }.focusGroup(), state = rememberLazyListState((seasons.indexOf(now) - 1).coerceAtLeast(0)),
            contentPadding = PaddingValues(horizontal = SIDE), horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(seasons) { s -> TvChip(S.SeasonN.f(s), s == now, if (s == now) Modifier.focusRequester(open) else Modifier) { season = s } }
        }
        val density = LocalDensity.current
        key(now) {
            CompositionLocalProvider(LocalBringIntoViewSpec provides remember(density) { KeepNext(with(density) { 160.dp.toPx() }) }) {
                LazyRow(
                    state = rememberLazyListState((list.indexOf(last) - 1).coerceAtLeast(0)),
                    contentPadding = PaddingValues(horizontal = SIDE), horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(list, key = { _, e -> e.id }) { n, e ->
                        val r = resumes.firstOrNull { it.key == "ep:${e.id}" }
                        WideCard(
                            S.EpisodeN.f(e.number), if (r != null && r.durationMs > r.positionMs) leftText(r.durationMs, r.positionMs) else e.title.takeIf { it.isNotBlank() && !it.startsWith(show.name) },
                            e.image ?: show.poster, 176.dp, if (r != null && r.durationMs > 0) r.positionMs.toFloat() / r.durationMs else null, onFocus = { on = e }
                        ) { play(list, n) }
                    }
                }
            }
        }
        // The episode under the selection can be kept on the TV by itself.
        (on ?: last?.takeIf { it.season == now } ?: list.first()).let { e ->
            Row(Modifier.padding(horizontal = SIDE, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                TvDownload(episodeDownload(show, e), small = true)
                Spacer(Modifier.width(12.dp))
                Text(S.EpisodeN.f(e.number) + (e.plot?.let { "، $it".takeIf { !Lang.en } ?: ", $it" } ?: ""), style = txt(13, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
