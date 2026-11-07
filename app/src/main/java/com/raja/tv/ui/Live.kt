package com.raja.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.data.Catalog
import com.raja.tv.data.Category
import com.raja.tv.data.Channel
import com.raja.tv.data.Guide
import com.raja.tv.data.Programme
import com.raja.tv.data.Repo
import com.raja.tv.player.LivePlay
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The channels of a category (or the favourites / all), without the hidden ones. */
fun channelsOf(catalog: Catalog, cat: String, favorites: Set<String>): List<Channel> {
    val hidden = Repo.hiddenCategoryIds(catalog.liveCats)
    return when (cat) {
        HomeState.FAVORITES -> catalog.channels.filter { "live:${it.id}" in favorites }
        HomeState.ALL -> catalog.channels.filter { it.categoryId !in hidden }
        else -> catalog.channels.filter { it.categoryId == cat }
    }
}

/** The categories column: fixed entries first, then the subscription's. */
@Composable
fun CategoryColumn(fixed: List<Pair<String, String>>, cats: List<Category>, selected: String, onSelect: (String) -> Unit) {
    val all = remember(fixed, cats) { fixed + cats.map { it.id to it.name } }
    LazyColumn(
        Modifier
            .fillMaxHeight()
            .width(250.dp)
            .background(K.Bg),
        contentPadding = PaddingValues(vertical = 20.dp, horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(all, key = { it.first }) { (id, name) ->
            val on = id == selected
            Text(
                name,
                style = txt(15, on, if (on) K.Accent else K.Text2),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onSelect(id) }
                    .tvClick(RoundedCornerShape(10.dp), lift = false) { onSelect(id) }
                    .background(if (on) K.Surface2 else K.Bg)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

private val hm = SimpleDateFormat("HH:mm", Locale.US)

@Composable
fun LiveTab(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val guide by Repo.guide.collectAsState()
    val cats = remember(catalog) { Repo.visible(catalog.liveCats) }
    val channels = remember(catalog, state.liveCat, favorites) { channelsOf(catalog, state.liveCat, favorites) }
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(60_000)
            value = System.currentTimeMillis()
        }
    }
    Row(Modifier.fillMaxSize()) {
        CategoryColumn(
            listOf(HomeState.FAVORITES to "★ المفضلة", HomeState.ALL to "كل القنوات"),
            cats, state.liveCat
        ) { state.liveCat = it }
        Box(Modifier.weight(1f)) {
            if (channels.isEmpty()) {
                Empty(
                    if (state.liveCat == HomeState.FAVORITES) "ما فيه قنوات مفضلة للحين.\nاضغط ☆ جنب أي قناة عشان تضيفها."
                    else "ما فيه قنوات هنا."
                )
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(channels, key = { _, c -> c.id }) { i, ch ->
                        val (on, _) = remember(guide, ch, now) { Guide.nowAndNext(Repo.programmes(ch), now) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                Modifier
                                    .weight(1f)
                                    .tvClick(RoundedCornerShape(12.dp), lift = false) {
                                        nav.go(Screen.Player(LivePlay(channels, i)))
                                    }
                                    .background(K.Surface)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${ch.num}", style = txt(14, color = K.Text3), modifier = Modifier.width(48.dp))
                                Logo(ch.logo, 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(ch.name, style = txt(17, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (on != null) {
                                        Text(
                                            "${hm.format(Date(on.start))}  ${on.title}",
                                            style = txt(14, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (on != null) ProgressBar(on, now)
                            }
                            Spacer(Modifier.width(8.dp))
                            Star("live:${ch.id}" in favorites) { Repo.toggleFavorite("live:${ch.id}") }
                        }
                    }
                }
            }
        }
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

@Composable
private fun ProgressBar(p: Programme, now: Long) {
    val done = ((now - p.start).toFloat() / (p.end - p.start).coerceAtLeast(1)).coerceIn(0f, 1f)
    Box(
        Modifier
            .width(90.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(K.Surface2)
    ) {
        Box(
            Modifier
                .fillMaxWidth(done)
                .padding(vertical = 3.dp)
                .background(K.Accent)
        )
    }
}

// ----------------------------------------------------------------- guide

@Composable
fun GuideTab(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val guide by Repo.guide.collectAsState()
    val cats = remember(catalog) { Repo.visible(catalog.liveCats) }
    val channels = remember(catalog, state.guideCat, favorites) {
        channelsOf(catalog, state.guideCat, favorites).filter { it.epgId != null }
    }
    var picked by remember { mutableStateOf<Channel?>(null) }
    val channel = picked?.takeIf { p -> channels.any { it.id == p.id } } ?: channels.firstOrNull()
    val now = remember(guide) { System.currentTimeMillis() }

    Row(Modifier.fillMaxSize()) {
        CategoryColumn(
            listOf(HomeState.FAVORITES to "★ المفضلة", HomeState.ALL to "كل القنوات"),
            cats, state.guideCat
        ) { state.guideCat = it }
        if (guide.isEmpty()) {
            Box(Modifier.weight(1f)) {
                Empty("ما فيه دليل برامج للحين.\nيتحمّل تلقائياً، أو حدّثه من «حسابي».")
            }
        } else {
            GuideBody(channels, channel, now, guide.isNotEmpty()) { picked = it }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.GuideBody(
    channels: List<Channel>,
    channel: Channel?,
    now: Long,
    @Suppress("UNUSED_PARAMETER") hasGuide: Boolean,
    onPick: (Channel) -> Unit
) {
    val nav = LocalNav.current
    val guide by Repo.guide.collectAsState()
    run {
        LazyColumn(
            Modifier
                .fillMaxHeight()
                .width(300.dp),
            contentPadding = PaddingValues(vertical = 20.dp, horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(channels, key = { _, c -> c.id }) { i, ch ->
                val on = ch.id == channel?.id
                Row(
                    Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) onPick(ch) }
                        .tvClick(RoundedCornerShape(10.dp), lift = false) { nav.go(Screen.Player(LivePlay(channels, i))) }
                        .background(if (on) K.Surface2 else K.Surface)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Logo(ch.logo, 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(ch.name, style = txt(15, on), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        val list = remember(channel, guide) { channel?.let { Repo.programmes(it) }.orEmpty().filter { it.end > now } }
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(20.dp)
        ) {
            if (channel != null) {
                Title(channel.name)
                Text("اضغط OK على القناة عشان تشغّلها", style = txt(13, color = K.Text3), modifier = Modifier.padding(bottom = 10.dp))
            }
            if (list.isEmpty()) {
                Text("ما فيه برامج لهذي القناة.", style = txt(16, color = K.Text2))
            } else {
                Schedule(list, now)
            }
        }
    }
}

@Composable
private fun Schedule(list: List<Programme>, now: Long) {
    val dayName = remember { SimpleDateFormat("EEEE d MMMM", Locale("ar")) }
    // Not focusable: read while the channel stays selected (it scrolls with the channel list).
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        var lastDay = -1
        list.take(14).forEach { p ->
            val cal = Calendar.getInstance().apply { timeInMillis = p.start }
            val day = cal.get(Calendar.DAY_OF_YEAR)
            if (day != lastDay) {
                lastDay = day
                Text(dayName.format(Date(p.start)), style = txt(14, true, K.Text3), modifier = Modifier.padding(top = 6.dp))
            }
            val live = p.start <= now && now < p.end
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (live) K.Surface2 else K.Surface)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(hm.format(Date(p.start)), style = txt(15, true, if (live) K.Accent else K.Text2), modifier = Modifier.width(64.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(p.title, style = txt(15, live), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                        if (live) Text("  الحين", style = txt(13, true, K.Live))
                    }
                    if (live && !p.desc.isNullOrBlank()) {
                        Text(p.desc, style = txt(13, color = K.Text2), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
