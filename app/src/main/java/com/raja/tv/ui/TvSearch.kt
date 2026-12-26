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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class Found(val channels: List<Channel>, val movies: List<Movie>, val shows: List<Show>) {
    val none get() = channels.isEmpty() && movies.isEmpty() && shows.isEmpty()
}

/** Search across the subscription: the newest titles until something is typed, then what matches, row by row. */
@Composable
fun TvSearch(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val q = state.query.trim()
    val box = remember { FocusRequester() }
    LaunchedEffect(Unit) { settle(box) }
    // Typed letters are gathered for a moment, and the long lists are read off the screen's thread.
    val found by produceState<Found?>(null, q, catalog) {
        if (q.isNotEmpty()) delay(250)
        value = withContext(Dispatchers.Default) {
            val live = Repo.hiddenCategoryIds(catalog.liveCats)
            val films = Repo.hiddenCategoryIds(catalog.movieCats)
            val shows = Repo.hiddenCategoryIds(catalog.showCats)
            if (q.length < 2) Found(
                emptyList(), newestFirst(catalog.movies.filter { it.categoryId !in films }, { it.added }, 20).first,
                newestFirst(catalog.shows.filter { it.categoryId !in shows }, { it.added }, 20).first
            ) else {
                val k = sortName(q)
                // Names that start with what was typed come first.
                fun <T> pick(l: List<T>, hidden: Set<String>, cat: (T) -> String, name: (T) -> String) = l.asSequence()
                    .filter { cat(it) !in hidden }.map { it to sortName(name(it)) }.filter { k in it.second }
                    .take(200).sortedBy { if (it.second.startsWith(k)) 0 else 1 }.map { it.first }.take(40).toList()
                Found(
                    pick(catalog.channels, live, { it.categoryId }, { it.name }), pick(catalog.movies, films, { it.categoryId }, { it.name }),
                    pick(catalog.shows, shows, { it.categoryId }, { it.name })
                )
            }
        }
    }
    var light by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        PictureLight(light ?: found?.movies?.firstOrNull()?.poster)
        Column(Modifier.fillMaxSize().padding(top = BAR + 6.dp)) {
            OutlinedTextField(
                value = state.query, onValueChange = { state.query = it }, singleLine = true, colors = fieldColors(),
                placeholder = { Text(S.SearchStart.t, style = txt(16, color = K.Text3)) }, textStyle = txt(19, true),
                leadingIcon = { AppIcon(R.drawable.ic_search, K.Text2, 22.dp) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), shape = CARD,
                modifier = Modifier.padding(horizontal = SIDE).width(560.dp).focusRequester(box).remoteField(state.query)
            )
            val f = found
            if (f == null) return@Column
            if (f.none) {
                Column(Modifier.padding(horizontal = SIDE, vertical = 26.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(S.NothingFound.t, style = head(18))
                    // Not there: ask for it in one press.
                    if (Repo.store.account?.panel == true) TvBtn(S.RequestFor.f(q), R.drawable.ic_movie, main = true) { nav.go(Screen.Request("movie", q)) }
                }
                return@Column
            }
            val density = LocalDensity.current
            val typed = q.length >= 2
            CompositionLocalProvider(LocalBringIntoViewSpec provides remember(density) { PinRow(with(density) { 46.dp.toPx() }) }) {
                LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp), contentPadding = PaddingValues(bottom = 170.dp)) {
                    if (f.channels.isNotEmpty()) item(key = "live") {
                        Shelf(S.LiveTv.t, f.channels.size.takeIf { typed }) {
                            items(f.channels.size, key = { f.channels[it].id }) { i ->
                                val c = f.channels[i]
                                ChannelTile(c.name, c.logo) { nav.go(Screen.Player(LivePlay(f.channels, i))) }
                            }
                        }
                    }
                    if (f.movies.isNotEmpty()) item(key = "films") {
                        Shelf(if (typed) S.MoviesTitle.t else S.FilmsRow.t, f.movies.size.takeIf { typed }) {
                            items(f.movies, key = { it.id }) { m -> PosterCard(m.name, m.poster, 112.dp, onFocus = { light = m.poster }) { nav.go(Screen.MovieDetail(m)) } }
                        }
                    }
                    if (f.shows.isNotEmpty()) item(key = "shows") {
                        Shelf(if (typed) S.SeriesTitle.t else S.ShowsRow.t, f.shows.size.takeIf { typed }) {
                            items(f.shows, key = { it.id }) { s -> PosterCard(s.name, s.poster, 112.dp, onFocus = { light = s.poster }) { nav.go(Screen.ShowDetail(s)) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Shelf(title: String, count: Int?, cards: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Row(Modifier.padding(start = SIDE, end = SIDE, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = head(16))
        if (count != null) {
            Spacer(Modifier.width(10.dp))
            Text("$count", style = txt(14, true, K.Text3))
        }
    }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalBringIntoViewSpec provides remember(density) { KeepNext(with(density) { 150.dp.toPx() }) }) {
        LazyRow(contentPadding = PaddingValues(horizontal = SIDE), horizontalArrangement = Arrangement.spacedBy(14.dp), content = cards)
    }
}
