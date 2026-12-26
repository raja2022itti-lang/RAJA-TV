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
import androidx.media3.common.util.UnstableApi
import com.raja.tv.player.LiveHandoff
import com.raja.tv.player.buildPlayer
import java.text.SimpleDateFormat
import java.util.Date

/** Live TV in one page: the categories, the channels of the one chosen, and the channel's picture with its guide. */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun TvLive(state: HomeState) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val guide by Repo.guide.collectAsState()
    val now = rememberNow()
    val cats = remember(catalog) { plainCats(Repo.visible(catalog.liveCats)) }
    val counts = remember(catalog) { catalog.channels.groupingBy { it.categoryId }.eachCount() }
    val items = remember(cats, Lang.code) {
        catItems(
            listOf(
                CatItem(HomeState.FAVORITES, S.FavShort.t, R.drawable.ic_star), CatItem(HomeState.ALL, S.AllChannels.t, R.drawable.ic_grid),
                CatItem(HomeState.RAJA, "RAJA TV", R.drawable.ic_tv)
            ), cats
        )
    }
    val channels = remember(catalog, state.liveCat, favorites) { channelsOf(catalog, state.liveCat, favorites) }

    // Back from full screen: its player comes back still playing, on the channel it was showing.
    val handed = remember { LiveHandoff.take() }
    val player = remember { handed?.first ?: buildPlayer(context, live = true, clean = true) }
    val start = remember { handed?.second?.let { u -> channels.indexOfFirst { it.url == u } }?.takeIf { it >= 0 } ?: state.liveIndex }
    var shown by remember { mutableStateOf(if (state.liveOpen) channels.getOrNull(start) else null) }
    val handedOff = remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { if (!handedOff.value) player.release() } }
    com.raja.tv.player.PlayStats.Track(player) { shown?.name.orEmpty() }

    val catFocus = remember { FocusRequester() }
    val listFocus = remember { FocusRequester() }
    var inList by remember { mutableStateOf(state.liveOpen) }
    var selected by remember { mutableStateOf(channels.getOrNull(start)) }
    LaunchedEffect(Unit) {
        if (state.liveOpen && channels.isNotEmpty()) {
            state.liveIndex = start
            settle(listFocus)
        } else settle(catFocus)
    }
    // The picture follows once the selection rests (going down the list stays quick, and opens no line for nothing).
    LaunchedEffect(selected, inList) {
        if (!inList || !com.raja.tv.player.Mine.preview) return@LaunchedEffect
        delay(550)
        shown = selected
    }
    BackHandler(enabled = inList) { runCatching { catFocus.requestFocus() } }

    fun full(ch: Channel) {
        state.liveOpen = true
        state.liveIndex = channels.indexOf(ch).coerceAtLeast(0)
        if (ch == shown && !isAppChannel(ch)) {
            handedOff.value = true
            LiveHandoff.give(player, ch.url)
        }
        nav.go(Screen.Player(LivePlay(channels, state.liveIndex)))
    }

    Row(Modifier.fillMaxSize().padding(top = BAR + 6.dp, start = SIDE - 10.dp, end = SIDE), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        val catList = rememberLazyListState((items.indexOfFirst { it.id == state.liveCat } - 3).coerceAtLeast(0))
        LazyColumn(
            Modifier.width(196.dp).fillMaxHeight()
                .focusProperties { enter = { catFocus } }.focusGroup()
                .onFocusChanged { if (it.hasFocus) { inList = false; state.liveOpen = false } },
            state = catList, contentPadding = PaddingValues(bottom = 30.dp)
        ) {
            items(items, key = { it.id }) { c ->
                CatRow(c, c.id == state.liveCat, counts[c.id], if (c.id == state.liveCat) Modifier.focusRequester(catFocus) else Modifier, {
                    if (state.liveCat != c.id) {
                        state.liveCat = c.id
                        state.liveIndex = 0
                    }
                }) { if (channels.isNotEmpty()) runCatching { listFocus.requestFocus() } }
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            if (channels.isEmpty()) Empty(if (state.liveCat == HomeState.FAVORITES) S.NoFavChannels.t else S.NoChannels.t)
            else key(state.liveCat) {
                val open = state.liveIndex.coerceIn(0, channels.lastIndex)
                LazyColumn(
                    Modifier.fillMaxSize().focusProperties { enter = { listFocus } }.focusGroup()
                        .onFocusChanged { if (it.hasFocus) { inList = true; state.liveOpen = true } },
                    state = rememberLazyListState((open - 3).coerceAtLeast(0)), contentPadding = PaddingValues(bottom = 40.dp)
                ) {
                    itemsIndexed(channels, key = { i, c -> "$i:${c.id}" }) { i, ch ->
                        val on = remember(guide, ch, now) { Guide.nowAndNext(Repo.programmes(ch), now).first }
                        ChannelLine(ch, on, now, ch == shown, if (i == state.liveIndex.coerceIn(0, channels.lastIndex)) Modifier.focusRequester(listFocus) else Modifier, {
                            state.liveIndex = i
                            selected = ch
                        }) { full(ch) }
                    }
                }
            }
        }
        Column(Modifier.width(392.dp).fillMaxHeight()) {
            val ch = shown
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(CARD).background(Color.Black)) {
                PreviewVideo(player, ch, handed?.second, Modifier.fillMaxSize())
                if (ScheduleChannel.isIt(ch)) ScheduleBroadcast(Modifier.fillMaxSize())
                if (NewChannel.isIt(ch)) NewBroadcast(Modifier.fillMaxSize())
                if (ClockTestChannel.isIt(ch)) ClockTestPreview(Modifier.fillMaxSize())
                if (ch == null) BrandMark(Modifier.align(Alignment.Center).size(width = 120.dp, height = 80.dp).graphicsLayer { alpha = 0.35f })
            }
            val about = ch ?: channels.getOrNull(state.liveIndex) ?: return@Column
            val (on, next) = remember(guide, about, now) { Guide.nowAndNext(Repo.programmes(about), now) }
            Spacer(Modifier.height(12.dp))
            Text(on?.title ?: plainName(about.name), style = head(19), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (on != null) {
                Text(plainName(about.name), style = txt(14, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Track((now - on.start).toFloat() / (on.end - on.start).coerceAtLeast(1))
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(hour(on.start), style = txt(12, color = K.Text3))
                    Text(leftText(on.end, now), style = txt(12, true, K.Text2))
                    Text(hour(on.end), style = txt(12, color = K.Text3))
                }
            } else if (!isAppChannel(about)) Text(S.NoGuideChannel.t, style = txt(13, color = K.Text3))
            if (next != null) Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(S.NextUp.t, style = txt(13, true, K.Accent))
                Spacer(Modifier.width(8.dp))
                Text(hour(next.start) + "  " + next.title, style = txt(14), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TvBtn(S.Full.t, R.drawable.ic_play, small = true) { full(about) }
                val key = "live:${about.id}"
                TvBtn(if (key in favorites) S.Kept.t else S.KeepIt.t, R.drawable.ic_star, small = true) { Repo.toggleFavorite(key) }
            }
        }
    }
}

private val hourFormat = SimpleDateFormat("h:mm", java.util.Locale.US)
private fun hour(t: Long): String = hourFormat.format(Date(t))

@Composable
private fun CatRow(c: CatItem, open: Boolean, count: Int?, modifier: Modifier, onFocus: () -> Unit, onOpen: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val ink = if (focused) K.OnAccent else if (open) K.Text else K.Text2
    Row(
        modifier.fillMaxWidth().height(42.dp).clip(CARD)
            .background(if (focused) K.Accent else if (open) K.Surface2 else Color.Transparent)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClick = onOpen)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (c.icon != null) {
            AppIcon(c.icon, ink, 18.dp)
            Spacer(Modifier.width(9.dp))
        }
        Text(c.name, style = txt(15, open || focused, ink), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (count != null) Text("$count", style = txt(12, color = if (focused) K.OnAccent else K.Text3))
    }
}

@Composable
internal fun ChannelLine(ch: Channel, on: Programme?, now: Long, playing: Boolean, modifier: Modifier, onFocus: () -> Unit, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().height(58.dp).clip(CARD)
            .background(if (focused) K.Accent else Color.Transparent)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Logo(ch.logo, 42.dp, ch.name)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(plainName(ch.name), style = txt(15, true, if (focused) K.OnAccent else K.Text), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (on != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(34.dp)) { Track((now - on.start).toFloat() / (on.end - on.start).coerceAtLeast(1), color = if (focused) K.OnAccent else K.Text2) }
                Spacer(Modifier.width(7.dp))
                Text(on.title, style = txt(12, color = if (focused) K.OnAccent else K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        if (playing) Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(K.Live))
        else if (ch.num > 0) Text("${ch.num}", style = txt(13, color = if (focused) K.OnAccent else K.Text3))
    }
}

// ------------------------------------------------------------------ matches

/** «المباريات»: the main match across the page, the others under it. OK opens the match's channel. */
@Composable
fun TvMatches() {
    val nav = LocalNav.current
    val all = rememberMatches(120_000L)
    var asking by remember { mutableStateOf<Panel.Fixture?>(null) }
    var picked by remember { mutableStateOf<String?>(null) }
    val watch = remember { FocusRequester() }
    val list = all.orEmpty()
    // The first live one this subscription can show, else the first of the day; or the one the viewer moved to.
    val main = list.firstOrNull { it.id == picked } ?: remember(list) { list.firstOrNull { it.state == "in" && channelOf(it) != null } } ?: list.firstOrNull()
    LaunchedEffect(list.isEmpty()) { settle(watch) }

    fun open(m: Panel.Fixture) {
        val ch = channelOf(m)
        if (ch != null) playChannel(nav, ch) else asking = m
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(top = BAR + 10.dp)) {
            if (main == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(if (all == null) S.Loading.t else S.ScheduleEmpty.t, style = head(20, K.Text2))
                        TvBtn(S.FourMatches.t, R.drawable.ic_grid, modifier = Modifier.focusRequester(watch)) { nav.go(Screen.Four) }
                    }
                }
                return@Column
            }
            val density = LocalDensity.current
            val rows = remember(list) {
                listOf(S.LiveNow to list.filter { it.state == "in" }, S.ComingUp to list.filter { it.state == "pre" }, S.Finished to list.filter { it.state == "post" }).filter { it.second.isNotEmpty() }
            }
            val state = rememberLazyListState()
            MatchStage(main, Modifier.fillMaxWidth().padding(horizontal = SIDE).height(218.dp)) {
                TvBtn(if (main.state == "in") S.WatchMatch.t else S.OpenChannel.t, R.drawable.ic_play, main = true, modifier = Modifier.focusRequester(watch)) { open(main) }
                TvBtn(S.FourMatches.t, R.drawable.ic_grid) { nav.go(Screen.Four) }
            }
            // The main match stays in sight; the rows move under it.
            CompositionLocalProvider(LocalBringIntoViewSpec provides remember(density) { PinRow(with(density) { 48.dp.toPx() }) }) {
                LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp), state = state, contentPadding = PaddingValues(bottom = 90.dp)) {
                    items(rows, key = { it.first.name }) { (title, of) ->
                        Row(Modifier.padding(start = SIDE, end = SIDE, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(title.t, style = head(16))
                            Spacer(Modifier.width(10.dp))
                            Text("${of.size}", style = txt(14, true, K.Text3))
                        }
                        CompositionLocalProvider(LocalBringIntoViewSpec provides remember(density) { KeepNext(with(density) { 150.dp.toPx() }) }) {
                            LazyRow(contentPadding = PaddingValues(horizontal = SIDE), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                items(of, key = { it.id }) { m -> MatchCard(m, onFocus = { picked = m.id }) { open(m) } }
                            }
                        }
                    }
                }
            }
        }
        asking?.let { m ->
            MatchChannelPicker(m, { ch ->
                MatchPlace.pick(m, ch)
                playChannel(nav, ch)
            }) {
                asking = null
                runCatching { watch.requestFocus() }
            }
        }
    }
}
