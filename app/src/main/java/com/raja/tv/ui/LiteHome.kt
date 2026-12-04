package com.raja.tv.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.R
import com.raja.tv.data.Channel
import com.raja.tv.data.Guide
import com.raja.tv.data.Repo
import com.raja.tv.player.LivePlay
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date

/**
 * RAJA TV LITE (v3.0) home, live TV first: a side menu that opens when the remote reaches it,
 * a preview at the top that follows the channel the remote stands on (name, number, programme, time bar, quality),
 * and one row of channels per category. Signs in with RAJA Panel like RAJA TV.
 */
private fun l(ar: String, en: String) = if (Lang.en) en else ar

private class MenuItem(val icon: Int, val label: String, val onClick: () -> Unit)

@Composable
fun LiteHomeScreen(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val guide by Repo.guide.collectAsState()

    val rows = remember(catalog) {
        val hidden = Repo.hiddenCategoryIds(catalog.liveCats)
        val byCat = catalog.channels.groupBy { it.categoryId }
        catalog.liveCats.filter { it.id !in hidden }
            .mapNotNull { c -> byCat[c.id]?.takeIf { it.isNotEmpty() }?.let { c.name to it } }
            .take(40)
    }
    var focused by remember { mutableStateOf<Channel?>(null) }
    val shown = focused ?: rows.firstOrNull()?.second?.firstOrNull()

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() } }

    val firstCard = remember { FocusRequester() }
    LaunchedEffect(rows.isNotEmpty()) {
        if (rows.isNotEmpty()) repeat(5) { delay(150); runCatching { firstCard.requestFocus() } }
    }

    val menu = listOf(
        MenuItem(R.drawable.ic_home, l("الرئيسية", "Home")) { },
        MenuItem(R.drawable.ic_grid, l("التصنيفات", "Categories")) { state.liveCat = HomeState.ALL; nav.go(Screen.Channels) },
        MenuItem(R.drawable.ic_star, l("المفضلة", "Favorites")) { state.liveCat = HomeState.FAVORITES; nav.go(Screen.Channels) },
        MenuItem(R.drawable.ic_movie, l("أفلام", "Movies")) { nav.go(Screen.Movies) },
        MenuItem(R.drawable.ic_series, l("مسلسلات", "Series")) { nav.go(Screen.Series) },
        MenuItem(R.drawable.ic_guide, l("مدرّج", "Matches")) { nav.go(Screen.Matches) },
        MenuItem(R.drawable.ic_search, l("البحث", "Search")) { nav.go(Screen.Search) },
        MenuItem(R.drawable.ic_settings, l("الإعدادات", "Settings")) { nav.go(Screen.Settings) }
    )

    Row(Modifier.fillMaxSize().background(K.Bg)) {
        SideMenu(menu)
        Column(Modifier.weight(1f).fillMaxHeight()) {
            HeroPreview(shown, guide.isNotEmpty(), now)
            if (rows.isEmpty()) {
                Text(
                    if (catalog.channels.isEmpty()) S.NoContent.t else "",
                    style = txt(18, color = K.Text2),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(40.dp)
                )
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(rows, key = { i, r -> "$i:${r.first}" }) { ri, (name, channels) ->
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(4.dp, 18.dp).clip(RoundedCornerShape(2.dp)).background(K.Accent))
                            Spacer(Modifier.width(8.dp))
                            Text(name, style = txt(18, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(8.dp))
                            Text("${channels.size}", style = txt(13, color = K.Text3))
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
                        ) {
                            itemsIndexed(channels.take(60), key = { _, c -> c.id }) { ci, ch ->
                                ChannelTile(
                                    ch,
                                    Modifier.then(if (ri == 0 && ci == 0) Modifier.focusRequester(firstCard) else Modifier),
                                    onFocus = { focused = ch }
                                ) { nav.go(Screen.Player(LivePlay(channels, ci))) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The side menu: icons only, opening out with the names while the remote is on it. */
@Composable
private fun SideMenu(items: List<MenuItem>) {
    var open by remember { mutableStateOf(false) }
    val focusedIndex = remember { mutableStateOf(-1) }
    Column(
        Modifier
            .fillMaxHeight()
            .animateContentSize()
            .width(if (open) 220.dp else 76.dp)
            .background(Brush.horizontalGradient(listOf(Color(0xFF0E1016), K.Bg)))
            .padding(vertical = 20.dp, horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, bottom = 14.dp)) {
            BrandMark(Modifier.size(42.dp))
            if (open) {
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("RAJA TV", style = txt(18, true))
                    Text("LITE", style = txt(11, true, K.Accent))
                }
            }
        }
        items.forEachIndexed { i, m ->
            val on = focusedIndex.value == i
            Row(
                Modifier
                    .fillMaxWidth()
                    .onFocusChanged {
                        if (it.isFocused) focusedIndex.value = i else if (focusedIndex.value == i) focusedIndex.value = -1
                        open = focusedIndex.value >= 0
                    }
                    .tvClick(RoundedCornerShape(12.dp), lift = false, onClick = m.onClick)
                    .background(if (on) K.Accent.copy(alpha = 0.18f) else Color.Transparent)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(m.icon, if (on) K.Accent else K.Text2, 24.dp)
                if (open) {
                    Spacer(Modifier.width(14.dp))
                    Text(m.label, style = txt(17, on, if (on) K.Text else K.Text2), maxLines = 1)
                }
            }
        }
    }
}

/** The preview at the top: follows the channel the remote stands on. */
@Composable
private fun HeroPreview(ch: Channel?, hasGuide: Boolean, now: Long) {
    val (on, next) = remember(ch, hasGuide, now / 60_000) {
        if (ch == null) null to null else Guide.nowAndNext(Repo.programmes(ch), now)
    }
    val hm = remember { SimpleDateFormat("HH:mm", Lang.locale) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(250.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF12151D), K.Bg)))
            .padding(horizontal = 32.dp, vertical = 22.dp)
    ) {
        if (ch == null) return@Box
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Badge(l("مباشر", "LIVE"), K.Live)
                    quality(ch.name)?.let { Badge(it, Color(0xFF2A2F3D)) }
                    if (ch.num > 0) Text("#${ch.num}", style = txt(16, true, K.Text2))
                }
                Spacer(Modifier.height(10.dp))
                Text(ch.name, style = txt(38, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                if (on != null) {
                    Text(on.title, style = txt(20, color = K.Text), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val part = ((now - on.start).toFloat() / (on.end - on.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                        Text(hm.format(Date(on.start)), style = txt(13, color = K.Text3))
                        Box(
                            Modifier.padding(horizontal = 10.dp).width(320.dp).height(5.dp)
                                .clip(RoundedCornerShape(3.dp)).background(Color(0x33FFFFFF))
                        ) { Box(Modifier.fillMaxHeight().fillMaxWidth(part).background(K.Accent)) }
                        Text(hm.format(Date(on.end)), style = txt(13, color = K.Text3))
                    }
                    if (next != null) {
                        Text(l("التالي: ", "Next: ") + next.title, style = txt(14, color = K.Text3), maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                    }
                } else {
                    Text(l("لا يوجد دليل برامج لهذه القناة", "No programme guide for this channel"), style = txt(16, color = K.Text3))
                }
            }
            Box(
                Modifier.size(170.dp).clip(RoundedCornerShape(20.dp)).background(K.Surface).padding(18.dp),
                contentAlignment = Alignment.Center
            ) { Picture(ch.logo, Modifier.fillMaxSize().background(Color.Transparent), crop = false) }
        }
    }
}

@Composable
private fun Badge(label: String, color: Color) {
    Text(
        label,
        style = txt(13, true, Color.White),
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(color).padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

/** Quality as the channel's name gives it (servers write it in the name). */
private fun quality(name: String): String? {
    val n = name.uppercase()
    return when {
        "4K" in n || "UHD" in n -> "4K"
        "FHD" in n || "1080" in n -> "FHD"
        Regex("\\bHD\\b").containsMatchIn(n) -> "HD"
        Regex("\\bSD\\b").containsMatchIn(n) -> "SD"
        else -> null
    }
}

@Composable
private fun ChannelTile(ch: Channel, modifier: Modifier, onFocus: () -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .width(170.dp)
            .onFocusChanged { if (it.isFocused) onFocus() }
            .tvClick(shape, onClick = onClick)
            .background(K.Surface)
            .border(1.dp, Color(0x14FFFFFF), shape)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
            Picture(ch.logo, Modifier.fillMaxSize().background(Color.Transparent), crop = false)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            (if (ch.num > 0) "${ch.num}  " else "") + ch.name,
            style = txt(13, true),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
