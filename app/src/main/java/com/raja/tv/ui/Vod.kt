package com.raja.tv.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.R
import com.raja.tv.data.Episode
import com.raja.tv.data.Movie
import com.raja.tv.data.MovieInfo
import com.raja.tv.data.Repo
import com.raja.tv.data.Show
import com.raja.tv.player.VodItem
import com.raja.tv.player.VodPlay
import kotlinx.coroutines.delay

private fun minutes(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) String.format(java.util.Locale.US, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
    else String.format(java.util.Locale.US, "%d:%02d", s / 60, s % 60)
}

/** A small framed label (year, quality, rating…). */
@Composable
private fun Badge(text: String, color: androidx.compose.ui.graphics.Color = K.Accent) {
    Text(
        text,
        style = txt(13, true, color),
        modifier = Modifier
            .border(1.dp, color, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

// ----------------------------------------------------------------- movies

@Composable
fun MoviesScreen(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    val cats = remember(catalog) { Repo.visible(catalog.movieCats) }
    val dated = remember(catalog) { catalog.movies.any { it.added > 0L } }
    val hasResume = resumes.any { it.key.startsWith("movie:") }
    val items = remember(cats, Lang.code, dated, hasResume) {
        catItems(
            buildList {
                add(CatItem(HomeState.ALL, S.AllMovies.t, R.drawable.ic_grid))
                if (dated) add(CatItem(HomeState.RECENT, S.RecentMovies.t, R.drawable.ic_clock))
                if (hasResume) add(CatItem(HomeState.RESUME, S.ContinueWatching.t, R.drawable.ic_play))
                add(CatItem(HomeState.FAVORITES, S.Favorites.t, R.drawable.ic_star))
                add(CatItem(HomeState.SEARCH, S.Search.t, R.drawable.ic_search))
                if (Repo.store.account?.panel == true) add(CatItem(HomeState.REQUEST, S.RequestMovie.t, R.drawable.ic_movie))
            },
            cats
        )
    }
    val movies = remember(catalog, state.movieCat, favorites, resumes) {
        val hidden = Repo.hiddenCategoryIds(catalog.movieCats)
        val shown = catalog.movies.filter { it.categoryId !in hidden }
        when (state.movieCat) {
            HomeState.RECENT -> shown.sortedByDescending { it.added }.take(120)
            HomeState.RESUME -> {
                val byId = catalog.movies.associateBy { it.id }
                resumes.filter { it.key.startsWith("movie:") }.mapNotNull { byId[it.key.removePrefix("movie:")] }
            }
            HomeState.FAVORITES -> catalog.movies.filter { "movie:${it.id}" in favorites }
            HomeState.ALL -> shown
            else -> catalog.movies.filter { it.categoryId == state.movieCat }
        }
    }
    val listed = remember(movies, state.movieSort, state.movieFind) {
        arrange(movies, { it.name }, { it.added }, state.movieSort, state.movieFind)
    }
    var focused by remember { mutableStateOf<Movie?>(null) }
    val current = focused?.takeIf { f -> listed.any { it.id == f.id } } ?: listed.firstOrNull()

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(S.MoviesTitle.t)
        AccentLine()
        Row(Modifier.fillMaxSize()) {
            CategoryColumn(
                items, state.movieCat,
                onSelect = { state.movieCat = it },
                onOpen = {
                    when (it) {
                        HomeState.SEARCH -> nav.go(Screen.Search)
                        HomeState.REQUEST -> nav.go(Screen.Request("movie"))
                        else -> state.movieCat = it
                    }
                }
            )
            AccentDivider()
            Column(Modifier.weight(1f)) {
                // Search inside the list, and the order: newest, oldest, A→Z, أ→ي.
                ListTools(state.movieSort, { state.movieSort = it }, state.movieFind, { state.movieFind = it }, dated)
                if (listed.isEmpty()) Empty(if (movies.isEmpty()) S.NoMoviesHere.t else S.NothingFound.t)
                else LazyVerticalGrid(
                    GridCells.Adaptive(112.dp),
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(listed, key = { it.id }) { m ->
                        Box(contentAlignment = Alignment.Center) {
                            TitleCard(m.name, m.poster, 104.dp, onFocus = { focused = m }) { nav.go(Screen.MovieDetail(m)) }
                        }
                    }
                }
            }
            AccentDivider()
            MovieDetails(
                current,
                Modifier
                    .width(250.dp)
                    .fillMaxHeight()
            )
        }
    }
}

/** The selected film: title, year and kind, rating, story, and the buttons to watch it or open its page. */
@Composable
private fun MovieDetails(m: Movie?, modifier: Modifier) {
    val nav = LocalNav.current
    val resumes by Repo.resumes.collectAsState()
    if (m == null) {
        Box(modifier.padding(18.dp), contentAlignment = Alignment.Center) { Text(S.SelectItem.t, style = txt(15, color = K.Text2)) }
        return
    }
    // The film's details come from the server: asked once the selection rests on it.
    val info by produceState<MovieInfo?>(null, m.id) {
        delay(450)
        value = runCatching { Repo.movieInfo(m) }.getOrNull()
    }
    val key = "movie:${m.id}"
    val resume = resumes.firstOrNull { it.key == key }
    Column(
        modifier
            .padding(16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(K.Surface)
            .border(1.dp, K.Accent.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(m.name, style = txt(19, true), maxLines = 2, overflow = TextOverflow.Ellipsis)
        val i = info
        val meta = listOfNotNull(i?.year, i?.genre).filter { it.isNotBlank() }
        if (meta.isNotEmpty()) Text(meta.joinToString("  |  "), style = txt(13, color = K.Text2), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (i?.rating ?: m.rating)?.takeIf { it.isNotBlank() && it != "0" }?.let { Badge("★ $it", K.Gold) }
            i?.duration?.takeIf { it.isNotBlank() }?.let { Badge(it) }
        }
        i?.plot?.let { Text(it, style = txt(13, color = K.Text2), maxLines = 7, overflow = TextOverflow.Ellipsis) }
        Spacer(Modifier.weight(1f))
        Btn(if (resume != null) S.ResumeFrom.f(minutes(resume.positionMs)) else S.Watch.t, primary = true, modifier = Modifier.fillMaxWidth()) {
            nav.go(Screen.Player(VodPlay(listOf(VodItem(key, m.name, m.url, m.poster)), 0)))
        }
        Btn(S.Details.t, modifier = Modifier.fillMaxWidth()) { nav.go(Screen.MovieDetail(m)) }
    }
}

// ----------------------------------------------------------------- series

@Composable
fun SeriesScreen(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    val cats = remember(catalog) { Repo.visible(catalog.showCats) }
    val dated = remember(catalog) { catalog.shows.any { it.added > 0L } }
    val resumeShows = remember(resumes) { resumes.mapNotNull { it.showId }.distinct() }
    val items = remember(cats, Lang.code, dated, resumeShows.isNotEmpty()) {
        catItems(
            buildList {
                add(CatItem(HomeState.ALL, S.AllSeries.t, R.drawable.ic_grid))
                if (dated) add(CatItem(HomeState.RECENT, S.RecentSeries.t, R.drawable.ic_clock))
                if (resumeShows.isNotEmpty()) add(CatItem(HomeState.RESUME, S.ContinueWatching.t, R.drawable.ic_play))
                add(CatItem(HomeState.FAVORITES, S.Favorites.t, R.drawable.ic_star))
                add(CatItem(HomeState.SEARCH, S.Search.t, R.drawable.ic_search))
                if (Repo.store.account?.panel == true) add(CatItem(HomeState.REQUEST, S.RequestShow.t, R.drawable.ic_series))
            },
            cats
        )
    }
    val shows = remember(catalog, state.showCat, favorites, resumeShows) {
        val hidden = Repo.hiddenCategoryIds(catalog.showCats)
        val shown = catalog.shows.filter { it.categoryId !in hidden }
        when (state.showCat) {
            HomeState.RECENT -> shown.sortedByDescending { it.added }.take(120)
            HomeState.RESUME -> {
                val byId = catalog.shows.associateBy { it.id }
                resumeShows.mapNotNull { byId[it] }
            }
            HomeState.FAVORITES -> catalog.shows.filter { "show:${it.id}" in favorites }
            HomeState.ALL -> shown
            else -> catalog.shows.filter { it.categoryId == state.showCat }
        }
    }
    val listed = remember(shows, state.showSort, state.showFind) {
        arrange(shows, { it.name }, { it.added }, state.showSort, state.showFind)
    }
    var focused by remember { mutableStateOf<Show?>(null) }
    val current = focused?.takeIf { f -> listed.any { it.id == f.id } } ?: listed.firstOrNull()

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(S.SeriesTitle.t)
        AccentLine()
        Row(Modifier.fillMaxSize()) {
            CategoryColumn(
                items, state.showCat,
                onSelect = { state.showCat = it },
                onOpen = {
                    when (it) {
                        HomeState.SEARCH -> nav.go(Screen.Search)
                        HomeState.REQUEST -> nav.go(Screen.Request("series"))
                        else -> state.showCat = it
                    }
                }
            )
            AccentDivider()
            Column(Modifier.weight(1f)) {
                // Search inside the list, and the order: newest, oldest, A→Z, أ→ي.
                ListTools(state.showSort, { state.showSort = it }, state.showFind, { state.showFind = it }, dated)
                if (listed.isEmpty()) Empty(if (shows.isEmpty()) S.NoSeriesHere.t else S.NothingFound.t)
                else LazyVerticalGrid(
                    GridCells.Adaptive(112.dp),
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(listed, key = { it.id }) { s ->
                        Box(contentAlignment = Alignment.Center) {
                            TitleCard(s.name, s.poster, 104.dp, onFocus = { focused = s }) { nav.go(Screen.ShowDetail(s)) }
                        }
                    }
                }
            }
            AccentDivider()
            ShowDetails(
                current, favorites,
                Modifier
                    .width(250.dp)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun ShowDetails(s: Show?, favorites: Set<String>, modifier: Modifier) {
    val nav = LocalNav.current
    if (s == null) {
        Box(modifier.padding(18.dp), contentAlignment = Alignment.Center) { Text(S.SelectItem.t, style = txt(15, color = K.Text2)) }
        return
    }
    val key = "show:${s.id}"
    Column(
        modifier
            .padding(16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(K.Surface)
            .border(1.dp, K.Accent.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(s.name, style = txt(19, true), maxLines = 2, overflow = TextOverflow.Ellipsis)
        s.rating?.takeIf { it.isNotBlank() && it != "0" }?.let { Badge("★ $it", K.Gold) }
        s.plot?.let { Text(it, style = txt(13, color = K.Text2), maxLines = 8, overflow = TextOverflow.Ellipsis) }
        Spacer(Modifier.weight(1f))
        Btn(S.Episodes.t, primary = true, modifier = Modifier.fillMaxWidth()) { nav.go(Screen.ShowDetail(s)) }
        Btn(if (key in favorites) S.InFavorites.t else S.AddFavorite.t, modifier = Modifier.fillMaxWidth()) { Repo.toggleFavorite(key) }
    }
}
