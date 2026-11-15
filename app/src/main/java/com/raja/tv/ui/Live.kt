@file:OptIn(UnstableApi::class)

package com.raja.tv.ui

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.raja.tv.R
import com.raja.tv.data.Catalog
import com.raja.tv.data.Category
import com.raja.tv.data.Channel
import com.raja.tv.data.Guide
import com.raja.tv.data.Programme
import com.raja.tv.data.Repo
import androidx.media3.exoplayer.ExoPlayer
import com.raja.tv.player.LiveHandoff
import com.raja.tv.player.LivePlay
import com.raja.tv.player.buildPlayer
import com.raja.tv.player.item
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The channels of a category (or the favourites / all), without the hidden ones. */
fun channelsOf(catalog: Catalog, cat: String, favorites: Set<String>): List<Channel> {
    if (cat == HomeState.RAJA) return listOf(ScheduleChannel.channel(), MatchChannel.channel(), NewChannel.channel()) + (if (Repo.store.clockTest) listOf(ClockTestChannel.channel()) else emptyList())
    val hidden = Repo.hiddenCategoryIds(catalog.liveCats)
    val list = when (cat) {
        HomeState.FAVORITES -> catalog.channels.filter { "live:${it.id}" in favorites }
        HomeState.ALL -> catalog.channels.filter { it.categoryId !in hidden }
        else -> catalog.channels.filter { it.categoryId == cat }
    }
    // «جدول المباريات» first: in the whole list, the favourites when added there, and the sports categories.
    val schedule = when (cat) {
        HomeState.ALL -> true
        HomeState.FAVORITES -> "live:${ScheduleChannel.ID}" in favorites
        else -> ScheduleChannel.belongsIn(catalog.liveCats.firstOrNull { it.id == cat }?.name ?: "")
    }
    // «جديد الأفلام والمسلسلات» right after it, in the whole list (and the favourites when added there).
    val fresh = when (cat) {
        HomeState.ALL -> true
        HomeState.FAVORITES -> "live:${NewChannel.ID}" in favorites
        else -> false
    }
    if (list.isEmpty() && cat != HomeState.FAVORITES) return list
    // «مباراة اليوم» beside the schedule, wherever the schedule is.
    return (if (schedule) listOf(ScheduleChannel.channel(), MatchChannel.channel()) else emptyList()) +
        (if (fresh) listOf(NewChannel.channel()) else emptyList()) + list
}

/** One entry of a categories column: the app's own entries have an icon. */
class CatItem(val id: String, val name: String, val icon: Int? = null)

fun catItems(fixed: List<CatItem>, cats: List<Category>): List<CatItem> = fixed + cats.map { CatItem(it.id, catLabel(it.name)) }

/**
 * The categories column. Moving onto a category shows its items next to it ([onSelect]);
 * OK opens it ([onOpen]).
 */
@Composable
fun CategoryColumn(
    items: List<CatItem>,
    selected: String,
    modifier: Modifier = Modifier,
    focusSelected: Boolean = true,
    onSelect: (String) -> Unit,
    onOpen: (String) -> Unit
) {
    val start = items.indexOfFirst { it.id == selected }.coerceAtLeast(0)
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (start - 2).coerceAtLeast(0))
    val focus = remember { FocusRequester() }
    if (focusSelected) {
        LaunchedEffect(Unit) {
            repeat(5) {
                delay(120)
                runCatching { focus.requestFocus() }
            }
        }
    }
    LazyColumn(
        modifier
            .fillMaxHeight()
            .width(250.dp),
        state = state,
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        itemsIndexed(items, key = { _, c -> c.id }) { i, c ->
            val on = c.id == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(if (i == start) Modifier.focusRequester(focus) else Modifier)
                    .onFocusChanged { if (it.isFocused && c.id != HomeState.SEARCH && c.id != HomeState.REQUEST) onSelect(c.id) }
                    .tvClick(RoundedCornerShape(10.dp), lift = false) { onOpen(c.id) }
                    .background(if (on) K.Accent else Color(0xFF111112))
                    .border(1.dp, K.Accent.copy(alpha = if (on) 0f else 0.25f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (c.id == HomeState.RAJA) {
                    // The app's own channels: the app's logo in its colours.
                    androidx.compose.foundation.Image(
                        androidx.compose.ui.res.painterResource(R.mipmap.ic_launcher), null,
                        Modifier.size(24.dp).clip(RoundedCornerShape(6.dp))
                    )
                } else AppIcon(c.icon ?: R.drawable.ic_dot, if (on) K.OnAccent else K.Accent, if (c.icon != null) 20.dp else 10.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    c.name,
                    style = txt(15, true, if (on) K.OnAccent else K.Text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val hm = SimpleDateFormat("HH:mm", Locale.US)

// --------------------------------------------------------------- channels

@Composable
fun ChannelsScreen(state: HomeState) {
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val cats = remember(catalog) { Repo.visible(catalog.liveCats) }
    val items = remember(cats, Lang.code) {
        catItems(
            listOf(
                CatItem(HomeState.RAJA, "RAJA TV", R.drawable.ic_tv),
                CatItem(HomeState.FAVORITES, S.Favorites.t, R.drawable.ic_star),
                CatItem(HomeState.ALL, S.AllChannels.t, R.drawable.ic_grid),
                CatItem(HomeState.SEARCH, S.Search.t, R.drawable.ic_search)
            ),
            cats
        )
    }
    val channels = remember(catalog, state.liveCat, favorites) { channelsOf(catalog, state.liveCat, favorites) }
    val catName = items.firstOrNull { it.id == state.liveCat }?.name.orEmpty()

    BackHandler(enabled = state.liveOpen) { state.liveOpen = false }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(if (state.liveOpen && catName.isNotBlank()) "${S.Channels.t} · $catName" else S.Channels.t)
        AccentLine()
        if (!state.liveOpen) {
            BrowseChannels(state, items, channels)
        } else if (channels.isEmpty()) {
            Empty(if (state.liveCat == HomeState.FAVORITES) S.NoFavChannels.t else S.NoChannels.t)
        } else {
            PreviewChannels(state, channels, favorites)
        }
    }
}

/** Step one: the categories, and the channels of the one selected (number, logo, name). */
@Composable
private fun BrowseChannels(state: HomeState, items: List<CatItem>, channels: List<Channel>) {
    val nav = LocalNav.current
    val guide by Repo.guide.collectAsState()
    val now = rememberNow()
    Row(Modifier.fillMaxSize()) {
        CategoryColumn(
            items, state.liveCat,
            onSelect = {
                if (it != state.liveCat) {
                    state.liveCat = it
                    state.liveIndex = 0
                }
            },
            onOpen = {
                if (it == HomeState.SEARCH) nav.go(Screen.Search)
                else {
                    state.liveCat = it
                    state.liveIndex = 0
                    state.liveOpen = true
                }
            }
        )
        AccentDivider()
        Box(Modifier.weight(1f)) {
            if (channels.isEmpty()) {
                Empty(if (state.liveCat == HomeState.FAVORITES) S.NoFavChannels.t else S.NoChannels.t)
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(channels, key = { i, c -> "$i:${c.id}" }) { i, ch ->
                        val on = remember(guide, ch, now) { Guide.nowAndNext(Repo.programmes(ch), now).first }
                        ChannelRow(ch, on?.let { "${it.title}  ·  ${leftText(it.end, now)}" }, playing = false) {
                            state.liveIndex = i
                            state.liveOpen = true
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelRow(ch: Channel, sub: String?, playing: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .tvClick(RoundedCornerShape(12.dp), lift = false, onClick = onClick)
            .background(if (playing) K.Surface2 else K.Surface)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("${ch.num}", style = txt(15, true, K.Text2), modifier = Modifier.width(52.dp))
        Logo(ch.logo, 42.dp, ch.name)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(ch.name, style = txt(16, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) Text(sub, style = txt(13, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (playing) Text("●", style = txt(14, true, K.Live))
    }
}

/**
 * Step two: the live preview with the TV guide under it, and the category's channels beside it
 * (preview on the right in Arabic, on the left in English). OK on the channel playing opens full screen.
 */
@Composable
private fun PreviewChannels(state: HomeState, channels: List<Channel>, favorites: Set<String>) {
    val nav = LocalNav.current
    // Back from full screen: its player comes back still playing, on the channel it was showing.
    val context = LocalContext.current
    val handed = remember { LiveHandoff.take() }
    val player = remember { handed?.first ?: buildPlayer(context, live = true, clean = true) }
    val handedIndex = remember { handed?.second?.let { u -> channels.indexOfFirst { it.url == u } }?.takeIf { it >= 0 } }
    val start = (handedIndex ?: state.liveIndex).coerceIn(0, channels.lastIndex)
    var previewIndex by remember { mutableIntStateOf(start) }
    LaunchedEffect(Unit) { if (handedIndex != null) state.liveIndex = handedIndex }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (start - 3).coerceAtLeast(0))
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(5) {
            delay(120)
            runCatching { focus.requestFocus() }
        }
    }
    // Moving through the list: the preview follows once the selection rests (quick scrolling stays smooth).
    LaunchedEffect(state.liveIndex) {
        delay(400)
        previewIndex = state.liveIndex.coerceIn(0, channels.lastIndex)
    }
    val ch = channels.getOrNull(previewIndex)
    com.raja.tv.player.PlayStats.Track(player) { channels.getOrNull(previewIndex)?.name.orEmpty() }
    // The preview's player: handed to full screen on OK, so the line's single connection carries on.
    val handedOff = remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose { if (!handedOff.value) player.release() }
    }

    fun fullScreen(i: Int) {
        state.liveIndex = i
        if (i == previewIndex && ch != null) {
            handedOff.value = true
            LiveHandoff.give(player, ch.url)
        }
        nav.go(Screen.Player(LivePlay(channels, i)))
    }

    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                PreviewVideo(player, ch, handed?.second, Modifier.fillMaxSize())
                // The app's own channel: its picture is drawn here, the player stays stopped.
                if (ScheduleChannel.isIt(ch)) ScheduleBroadcast(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
                if (NewChannel.isIt(ch)) NewBroadcast(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
                if (ClockTestChannel.isIt(ch)) ClockTestPreview(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
            }
            if (ch != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Logo(ch.logo, 34.dp, ch.name)
                    Spacer(Modifier.width(10.dp))
                    Text("${ch.num}  ${ch.name}", style = txt(17, true), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Btn(S.FullScreen.t, primary = true) { fullScreen(previewIndex) }
                    Spacer(Modifier.width(8.dp))
                    val key = "live:${ch.id}"
                    Btn(if (key in favorites) S.InFavorites.t else S.AddFavorite.t) { Repo.toggleFavorite(key) }
                }
            }
            EpgPanel(ch, Modifier.fillMaxWidth())
        }
        AccentDivider()
        LazyColumn(
            Modifier
                .width(380.dp)
                .fillMaxHeight(),
            state = listState,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(channels, key = { i, c -> "$i:${c.id}" }) { i, c ->
                ChannelRow(
                    c, null, playing = i == previewIndex,
                    modifier = Modifier
                        .then(if (i == start) Modifier.focusRequester(focus) else Modifier)
                        .onFocusChanged { if (it.isFocused) state.liveIndex = i }
                ) {
                    if (i == previewIndex) fullScreen(i) else {
                        state.liveIndex = i
                        previewIndex = i
                    }
                }
            }
            item(key = "hint") {
                Text(S.PreviewHint.t, style = txt(12, color = K.Text3), modifier = Modifier.padding(8.dp))
            }
        }
    }
}

/** The small live picture (the screen's one player; tries again if the server refuses for a moment). */
@Composable
internal fun PreviewVideo(player: ExoPlayer, ch: Channel?, playingUrl: String?, modifier: Modifier) {
    var loading by remember { mutableStateOf(true) }
    var adopted by remember { mutableStateOf(playingUrl) }
    var failed by remember { mutableStateOf(false) }
    var errors by remember { mutableIntStateOf(0) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                loading = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    failed = false
                    errors = 0
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                loading = false
                errors++
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(ch?.url) {
        failed = false
        errors = 0
        if (ch == null || isAppChannel(ch)) {
            player.stop()
            player.clearMediaItems() // nothing comes back on play/pause
            loading = false
            return@LaunchedEffect
        }
        if (adopted != null && adopted == ch.url) {
            // Already playing this channel (back from full screen): it just carries on.
            adopted = null
            loading = player.playbackState != Player.STATE_READY
            player.playWhenReady = true
            return@LaunchedEffect
        }
        adopted = null
        loading = true
        player.setMediaItem(item(ch.url))
        player.prepare()
        player.playWhenReady = true
    }
    // A stream refused (the line's connection still counted for the one before): again, a few times.
    LaunchedEffect(errors) {
        if (errors == 0) return@LaunchedEffect
        if (errors > 3) {
            failed = true
            return@LaunchedEffect
        }
        delay(2_000L * errors)
        loading = true
        player.prepare()
        player.playWhenReady = true
    }
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black)
            .border(1.5.dp, K.Accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    useController = false
                    this.player = player
                    keepScreenOn = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        val cover = com.raja.tv.player.rememberStartCover(player)
        if (cover) Box(Modifier.fillMaxSize().background(Color.Black))
        if (failed) {
            Text(S.PreviewFailed.t, style = txt(15, true), modifier = Modifier.align(Alignment.Center))
        } else if ((loading || cover) && ch != null && !isAppChannel(ch)) {
            // Not a dead black box while the server opens the channel: its name, and that it is opening.
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = K.Accent, modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(10.dp))
                Text(ch.name, style = txt(15, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(S.OpeningChannel.t, style = txt(12, color = K.Text2))
            }
        }
    }
}

/** The TV guide of a channel: what is on now and next. Nothing is made up when the source has no guide. */
@Composable
private fun EpgPanel(ch: Channel?, modifier: Modifier) {
    val guide by Repo.guide.collectAsState()
    val now = rememberNow()
    // Only what is on now (with the time left) and what comes next.
    val (current, next) = remember(ch, guide, now) { Guide.nowAndNext(ch?.let { Repo.programmes(it) }, now) }
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(K.Surface)
            .border(1.dp, K.Accent.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(R.drawable.ic_guide, K.Accent, 18.dp)
            Spacer(Modifier.width(8.dp))
            Text(S.Guide.t, style = txt(15, true))
        }
        when {
            guide.isEmpty() -> Text(S.NoGuideAtAll.t, style = txt(14, color = K.Text2))
            current == null && next == null -> Text(S.NoGuideChannel.t, style = txt(14, color = K.Text2))
            else -> {
                current?.let { EpgNow(it, now) }
                next?.let { EpgNext(it) }
            }
        }
    }
}

/** What is on now: its title, the time left, and how far it has gone. */
@Composable
private fun EpgNow(p: Programme, now: Long) {
    val done = ((now - p.start).toFloat() / (p.end - p.start).coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(K.Accent)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                S.LiveNow.t,
                style = txt(11, true, Color.White),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFD7263D))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(p.title, style = txt(15, true, K.OnAccent), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(leftText(p.end, now), style = txt(13, true, K.OnAccent))
        }
        Box(
            Modifier
                .padding(top = 5.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(2.dp))
                .background(K.OnAccent.copy(alpha = 0.2f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(done)
                    .padding(vertical = 2.dp)
                    .background(K.OnAccent)
            )
        }
    }
}

/** What comes next: its time and title. */
@Composable
private fun EpgNext(p: Programme) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(K.Surface2)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(S.NextUp.t, style = txt(12, true, K.Accent))
        Spacer(Modifier.width(8.dp))
        Text(hm.format(Date(p.start)), style = txt(13, true, K.Text2))
        Spacer(Modifier.width(8.dp))
        Text(p.title, style = txt(14), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}

@Composable
fun Star(on: Boolean, onClick: () -> Unit) {
    Text(
        if (on) "★" else "☆",
        style = txt(22, true, if (on) K.Gold else K.Text3),
        modifier = Modifier
            .tvClick(RoundedCornerShape(10.dp), onClick = onClick)
            .background(K.Surface)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    )
}
