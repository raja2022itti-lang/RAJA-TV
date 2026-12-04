package com.raja.tv.ui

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.raja.tv.R
import com.raja.tv.data.Category
import com.raja.tv.data.Channel
import com.raja.tv.data.Movie
import com.raja.tv.data.Repo
import com.raja.tv.data.Show
import com.raja.tv.data.newestFirst
import com.raja.tv.player.LivePlay
import kotlinx.coroutines.delay

/*
 * RAJA TV V3.0 (LITE) — the approved design: black and gold, a top bar of sections, a side rail,
 * a large banner, «أقسامنا» tiles, rows of channels and posters. Everything comes from the customer's
 * subscription through RAJA Panel, as in RAJA TV.
 *
 * Sizes are in dp, so the same layout is drawn at the screen's own pixels: a 4K TV renders every line,
 * letter and icon at 4K (not a 1080p picture stretched). Posters keep their proportions (cropped, never
 * stretched), and nothing sits inside the TV's overscan edge (SAFE_H / SAFE_V).
 */
private fun l(ar: String, en: String) = if (Lang.en) en else ar

private val SAFE_H = 48.dp
private val SAFE_V = 22.dp
private val Line = Color(0x1FFFFFFF)

private enum class Tab { HOME, CHANNELS, MOVIES, SERIES, SPORTS, KIDS }

/** Categories whose name has one of these words (Arabic or English, any case). */
private fun List<Category>.matching(vararg words: String): List<Category> =
    filter { c -> words.any { w -> c.name.contains(w, ignoreCase = true) } }

private val SPORT = arrayOf("sport", "رياض", "bein", "ssc", "كأس", "دوري")
private val KIDS = arrayOf("kid", "أطفال", "اطفال", "cartoon", "كرتون", "spacetoon")

private fun openLive(nav: Nav, state: HomeState, cat: Category?) {
    state.liveCat = cat?.id ?: HomeState.ALL
    state.liveOpen = cat != null
    nav.go(Screen.Channels)
}

// ------------------------------------------------------------------ frame: top bar + side rail

@Composable
private fun LiteFrame(tab: Tab, state: HomeState, content: @Composable () -> Unit) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    fun go(t: Tab) {
        if (t == tab) return
        when (t) {
            Tab.HOME -> nav.reset(Screen.Home)
            Tab.CHANNELS -> openLive(nav, state, null)
            Tab.MOVIES -> nav.go(Screen.Movies)
            Tab.SERIES -> nav.go(Screen.Series)
            Tab.SPORTS -> openLive(nav, state, catalog.liveCats.matching(*SPORT).firstOrNull())
            Tab.KIDS -> openLive(nav, state, catalog.liveCats.matching(*KIDS).firstOrNull())
        }
    }
    Row(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF111522), K.Bg, Color(0xFF07080C))))
            .background(Brush.radialGradient(listOf(Color(0x26F2C14E), Color.Transparent), center = androidx.compose.ui.geometry.Offset(1600f, 0f), radius = 1400f))
    ) {
        // Side rail (on the right in Arabic).
        Column(
            Modifier.width(132.dp).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color(0xFF05060A), Color(0xEE0B0D14)))).padding(vertical = SAFE_V, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(76.dp))
            RailItem(R.drawable.ic_home, l("الرئيسية", "Home"), tab == Tab.HOME) { go(Tab.HOME) }
            RailItem(R.drawable.ic_tv, l("القنوات", "Channels"), tab == Tab.CHANNELS) { go(Tab.CHANNELS) }
            RailItem(R.drawable.ic_guide, l("الرياضة", "Sports"), tab == Tab.SPORTS) { go(Tab.SPORTS) }
            RailItem(R.drawable.ic_movie, l("أفلام", "Movies"), tab == Tab.MOVIES) { go(Tab.MOVIES) }
            RailItem(R.drawable.ic_series, l("مسلسلات", "Series"), tab == Tab.SERIES) { go(Tab.SERIES) }
            RailItem(R.drawable.ic_star, l("المفضلة", "Favorites"), false) {
                state.liveCat = HomeState.FAVORITES; state.liveOpen = true; nav.go(Screen.Channels)
            }
            Spacer(Modifier.weight(1f))
            Text("RAJA TV\nV3.0", style = txt(15, true, K.Gold), textAlign = TextAlign.Center)
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            // Top bar.
            Row(
                Modifier.fillMaxWidth().padding(start = 28.dp, end = SAFE_H, top = SAFE_V, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrandMark(Modifier.size(52.dp))
                Column {
                    Text(l("رجا", "RAJA"), style = txt(20, true, K.Gold))
                    Text("RAJA TV", style = txt(14, true, K.Gold))
                }
                Spacer(Modifier.width(18.dp))
                TopTab(R.drawable.ic_home, l("الرئيسية", "Home"), tab == Tab.HOME) { go(Tab.HOME) }
                TopTab(R.drawable.ic_tv, l("القنوات", "Channels"), tab == Tab.CHANNELS) { go(Tab.CHANNELS) }
                TopTab(R.drawable.ic_movie, l("الأفلام", "Movies"), tab == Tab.MOVIES) { go(Tab.MOVIES) }
                TopTab(R.drawable.ic_series, l("المسلسلات", "Series"), tab == Tab.SERIES) { go(Tab.SERIES) }
                TopTab(R.drawable.ic_guide, l("الرياضة", "Sports"), tab == Tab.SPORTS) { go(Tab.SPORTS) }
                TopTab(R.drawable.ic_grid, l("المزيد", "More"), false) { nav.go(Screen.Matches) }
                Spacer(Modifier.weight(1f))
                IconBtn(R.drawable.ic_account) { nav.go(Screen.Settings) }
                IconBtn(R.drawable.ic_search) { nav.go(Screen.Search) }
                IconBtn(R.drawable.ic_settings) { nav.go(Screen.Settings) }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}

@Composable
private fun RailItem(icon: Int, label: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth()
            .tvClick(shape, lift = false, onClick = onClick)
            .then(if (on) Modifier.border(2.dp, K.GoldFill, shape).background(Brush.verticalGradient(listOf(Color(0x40F2C14E), Color(0x14F2C14E)))) else Modifier)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(icon, K.Gold, 30.dp)
        Spacer(Modifier.height(6.dp))
        Text(label, style = txt(15, on, K.Text), maxLines = 1)
    }
}

@Composable
private fun TopTab(icon: Int, label: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier
            .tvClick(shape, lift = false, onClick = onClick)
            .then(if (on) Modifier.background(K.GoldFill) else Modifier)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon, if (on) K.OnAccent else K.Gold, 22.dp)
        Spacer(Modifier.width(8.dp))
        Text(label, style = txt(18, true, if (on) K.OnAccent else K.Text), maxLines = 1)
    }
}

@Composable
private fun IconBtn(icon: Int, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp).tvClick(RoundedCornerShape(23.dp), onClick = onClick).background(K.Surface),
        contentAlignment = Alignment.Center
    ) { AppIcon(icon, K.Text, 22.dp) }
}

// ------------------------------------------------------------------ shared pieces

private class Feature(val title: String, val sub: String?, val image: String?, val open: () -> Unit)

/** The large banner: the newest works, turning every 8 seconds; its button opens the one shown. */
@Composable
private fun Banner(items: List<Feature>, focus: FocusRequester? = null) {
    if (items.isEmpty()) return
    var i by remember { mutableIntStateOf(0) }
    LaunchedEffect(items.size) { while (items.size > 1) { delay(8000); i = (i + 1) % items.size } }
    val f = items[i.coerceIn(0, items.lastIndex)]
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.fillMaxWidth().height(330.dp).clip(shape).border(1.5.dp, Color(0x80F2C14E), shape).background(K.Surface)
    ) {
        Picture(f.image, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color(0xE60B0D12), 0.38f to Color(0x990B0D12), 0.62f to Color.Transparent)))
        Column(Modifier.align(Alignment.CenterStart).padding(horizontal = 44.dp).width(560.dp)) {
            Text(f.title, style = txt(46, true, Color.White), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!f.sub.isNullOrBlank()) {
                Text(f.sub, style = txt(20, true, K.Gold), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
            }
            Text(
                "▶  " + l("شاهد الآن", "Watch now"),
                style = txt(19, true, K.OnAccent),
                modifier = Modifier.padding(top = 18.dp)
                    .then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
                    .tvClick(RoundedCornerShape(26.dp), onClick = f.open)
                    .background(K.GoldFill)
                    .padding(horizontal = 30.dp, vertical = 11.dp)
            )
        }
        Row(Modifier.align(Alignment.BottomStart).padding(start = 44.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items.indices.forEach { k ->
                Box(Modifier.size(if (k == i) 22.dp else 10.dp, 8.dp).clip(RoundedCornerShape(4.dp)).background(if (k == i) K.Gold else Color(0x66FFFFFF)))
            }
        }
    }
}

/** A movie's wide picture for the banner (the server's backdrop, else its poster). */
@Composable
private fun movieFeature(m: Movie, open: () -> Unit): Feature {
    val info by produceState<com.raja.tv.data.MovieInfo?>(null, m.id) { value = runCatching { Repo.movieInfo(m) }.getOrNull() }
    return Feature(m.name, info?.genre ?: info?.plot, info?.backdrop ?: info?.chosen ?: m.poster, open)
}

@Composable
private fun SectionTitle(title: String, onAll: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(4.dp, 22.dp).clip(RoundedCornerShape(2.dp)).background(K.Gold))
        Spacer(Modifier.width(10.dp))
        Text(title, style = txt(24, true, Color.White), modifier = Modifier.weight(1f))
        if (onAll != null) {
            Text(
                l("عرض الكل  ←", "See all  →"), style = txt(15, color = K.Text2),
                modifier = Modifier.tvClick(RoundedCornerShape(10.dp), lift = false, onClick = onAll).padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/** A tile of «أقسامنا» or a category chip: icon over its name. */
@Composable
private fun SectionTile(icon: Int, label: String, on: Boolean, width: Dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.width(width).height(92.dp)
            .tvClick(shape, onClick = onClick)
            .background(Brush.verticalGradient(if (on) listOf(Color(0xFF3A2F14), Color(0xFF1A160C)) else listOf(Color(0xFF262C3D), Color(0xFF141824))))
            .border(if (on) 2.dp else 1.dp, if (on) K.GoldFill else Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x10FFFFFF))), shape),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AppIcon(icon, K.Gold, 34.dp)
        Spacer(Modifier.height(8.dp))
        Text(label, style = txt(17, true, Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A poster card: the picture is cropped to the card, never stretched. */
@Composable
private fun PosterCard(title: String, image: String?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.width(184.dp).height(250.dp).tvClick(shape, onClick = onClick).background(K.Surface).border(1.dp, Line, shape)
    ) {
        Picture(image, Modifier.fillMaxSize())
        Text(
            title, style = txt(14, true), maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000))))
                .padding(8.dp)
        )
    }
}

@Composable
private fun ChannelLogoCard(ch: Channel, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.width(214.dp).height(112.dp).tvClick(shape, onClick = onClick).background(Brush.verticalGradient(listOf(Color(0xFF2A3145), Color(0xFF161A26)))).border(1.dp, Brush.verticalGradient(listOf(Color(0x50FFFFFF), Color(0x10FFFFFF))), shape).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Picture(ch.logo, Modifier.fillMaxSize().background(Color.Transparent), crop = false)
        }
        Text(ch.name, style = txt(15, true, Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ------------------------------------------------------------------ home

@Composable
fun LiteHomeScreen(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { repeat(5) { delay(150); runCatching { first.requestFocus() } } }

    val hiddenLive = remember(catalog) { Repo.hiddenCategoryIds(catalog.liveCats) }
    val sportCats = remember(catalog) { catalog.liveCats.filter { it.id !in hiddenLive }.matching(*SPORT) }
    val sportChannels = remember(catalog) {
        val ids = sportCats.map { it.id }.toSet()
        catalog.channels.filter { it.categoryId in ids }.take(30)
    }
    val movies = remember(catalog) {
        val h = Repo.hiddenCategoryIds(catalog.movieCats)
        newestFirst(catalog.movies.filter { it.categoryId !in h }, { it.added }, 20).first
    }
    val shows = remember(catalog) {
        val h = Repo.hiddenCategoryIds(catalog.showCats)
        newestFirst(catalog.shows.filter { it.categoryId !in h }, { it.added }, 20).first
    }
    val features = movies.take(4).map { m -> movieFeature(m) { nav.go(Screen.MovieDetail(m)) } }

    LiteFrame(Tab.HOME, state) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 28.dp, end = SAFE_H, bottom = SAFE_V)) {
            item { Banner(features, first) }
            item {
                SectionTitle(l("أقسامنا", "Sections"))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(4.dp)) {
                    item { SectionTile(R.drawable.ic_tv, l("القنوات العامة", "Channels"), false, 196.dp) { openLive(nav, state, null) } }
                    item { SectionTile(R.drawable.ic_guide, l("الرياضة", "Sports"), false, 196.dp) { openLive(nav, state, sportCats.firstOrNull()) } }
                    item { SectionTile(R.drawable.ic_series, l("المسلسلات", "Series"), false, 196.dp) { nav.go(Screen.Series) } }
                    item { SectionTile(R.drawable.ic_movie, l("الأفلام", "Movies"), false, 196.dp) { nav.go(Screen.Movies) } }
                    item {
                        SectionTile(R.drawable.ic_series, l("الدراما العربية", "Arabic drama"), false, 196.dp) {
                            catalog.showCats.matching("عرب", "arab", "خليج").firstOrNull()?.let { state.showCat = it.id }; nav.go(Screen.Series)
                        }
                    }
                    item {
                        SectionTile(R.drawable.ic_series, l("الدراما التركية", "Turkish drama"), false, 196.dp) {
                            catalog.showCats.matching("ترك", "turk").firstOrNull()?.let { state.showCat = it.id }; nav.go(Screen.Series)
                        }
                    }
                    item { SectionTile(R.drawable.ic_grid, l("أخرى", "More"), false, 196.dp) { nav.go(Screen.Matches) } }
                }
            }
            if (sportChannels.isNotEmpty()) item {
                SectionTitle(l("القنوات الرياضية", "Sports channels")) { openLive(nav, state, sportCats.firstOrNull()) }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(4.dp)) {
                    itemsIndexed(sportChannels, key = { _, c -> c.id }) { i, ch ->
                        ChannelLogoCard(ch) { nav.go(Screen.Player(LivePlay(sportChannels, i))) }
                    }
                }
            }
            if (movies.isNotEmpty()) item {
                SectionTitle(l("أحدث الأفلام", "New movies")) { nav.go(Screen.Movies) }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(4.dp)) {
                    items(movies, key = { it.id }) { m -> PosterCard(m.name, m.poster) { nav.go(Screen.MovieDetail(m)) } }
                }
            }
            if (shows.isNotEmpty()) item {
                SectionTitle(l("أحدث المسلسلات", "New series")) { nav.go(Screen.Series) }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(4.dp)) {
                    items(shows, key = { it.id }) { s -> PosterCard(s.name, s.poster) { nav.go(Screen.ShowDetail(s)) } }
                }
            }
            if (catalog.channels.isEmpty() && catalog.movies.isEmpty()) item {
                Text(S.NoContent.t, style = txt(18, color = K.Text2), modifier = Modifier.padding(32.dp))
            }
        }
    }
}

// ------------------------------------------------------------------ movies and series (Shahid-style)

private class Chip(val icon: Int, val label: String, val cats: List<Category>?)

@Composable
fun LiteVodScreen(state: HomeState, series: Boolean) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { repeat(5) { delay(150); runCatching { first.requestFocus() } } }

    val cats = remember(catalog, series) {
        val all = if (series) catalog.showCats else catalog.movieCats
        val h = Repo.hiddenCategoryIds(all)
        all.filter { it.id !in h }
    }
    val chips = remember(cats, Lang.code) {
        fun c(icon: Int, ar: String, en: String, vararg w: String) = cats.matching(*w).takeIf { it.isNotEmpty() }?.let { Chip(icon, l(ar, en), it) }
        listOfNotNull(
            Chip(R.drawable.ic_grid, if (series) l("جميع المسلسلات", "All series") else l("جميع الأفلام", "All movies"), null),
            c(R.drawable.ic_movie, if (series) "مسلسلات عربية" else "أفلام عربية", "Arabic", "عرب", "arab", "خليج", "مصر"),
            c(R.drawable.ic_movie, if (series) "مسلسلات تركية" else "أفلام أجنبية", if (series) "Turkish" else "Foreign",
                *(if (series) arrayOf("ترك", "turk") else arrayOf("أجنب", "اجنب", "english", "foreign", "netflix"))),
            c(R.drawable.ic_star, if (series) "مسلسلات أجنبية" else "أفلام الأكشن", if (series) "Foreign" else "Action",
                *(if (series) arrayOf("أجنب", "اجنب", "english", "foreign", "netflix") else arrayOf("أكشن", "اكشن", "action"))),
            c(R.drawable.ic_movie, if (series) "كوميدي" else "أفلام كوميدية", "Comedy", "كوميد", "comedy"),
            c(R.drawable.ic_movie, if (series) "رعب" else "أفلام رعب", "Horror", "رعب", "horror"),
            c(R.drawable.ic_movie, if (series) "أطفال وعائلة" else "أفلام عائلية", "Family", "عائل", "family", "أطفال", "kids", "انمي", "anime")
        )
    }
    var chip by remember { mutableIntStateOf(0) }
    val pick = chips.getOrNull(chip)?.cats
    val ids = pick?.map { it.id }?.toSet()

    val movies = remember(catalog, ids) {
        val h = Repo.hiddenCategoryIds(catalog.movieCats)
        catalog.movies.filter { it.categoryId !in h && (ids == null || it.categoryId in ids) }
    }
    val shows = remember(catalog, ids) {
        val h = Repo.hiddenCategoryIds(catalog.showCats)
        catalog.shows.filter { it.categoryId !in h && (ids == null || it.categoryId in ids) }
    }
    val newest = remember(movies, shows, series) {
        if (series) newestFirst(shows, { it.added }, 24).first.map { it as Any } else newestFirst(movies, { it.added }, 24).first.map { it as Any }
    }
    val rows = remember(pick, cats, movies, shows, series) {
        (pick ?: cats).take(14).mapNotNull { c ->
            val list: List<Any> = if (series) shows.filter { it.categoryId == c.id }.take(24) else movies.filter { it.categoryId == c.id }.take(24)
            if (list.isEmpty()) null else c to list
        }
    }
    val features: List<Feature> = if (series) {
        newest.take(4).map { s -> s as Show; Feature(s.name, s.plot, s.poster) { nav.go(Screen.ShowDetail(s)) } }
    } else newest.take(4).map { m -> m as Movie; movieFeature(m) { nav.go(Screen.MovieDetail(m)) } }

    fun open(x: Any) = when (x) {
        is Movie -> nav.go(Screen.MovieDetail(x))
        is Show -> nav.go(Screen.ShowDetail(x))
        else -> Unit
    }
    @Composable
    fun Shelf(title: String, list: List<Any>, onAll: (() -> Unit)?) {
        SectionTitle(title, onAll)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(4.dp)) {
            items(list, key = { (it as? Movie)?.id ?: (it as Show).id }) { x ->
                when (x) {
                    is Movie -> PosterCard(x.name, x.poster) { open(x) }
                    is Show -> PosterCard(x.name, x.poster) { open(x) }
                }
            }
        }
    }

    LiteFrame(if (series) Tab.SERIES else Tab.MOVIES, state) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 28.dp, end = SAFE_H, bottom = SAFE_V)) {
            item { Banner(features, first) }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 4.dp)
                ) {
                    itemsIndexed(chips) { k, c -> SectionTile(c.icon, c.label, k == chip, 178.dp) { chip = k } }
                    item {
                        // The full list with search, sorting and every category (the existing screen).
                        SectionTile(R.drawable.ic_search, l("المزيد", "More"), false, 150.dp) {
                            nav.go(if (series) Screen.AllSeries else Screen.AllMovies)
                        }
                    }
                }
            }
            if (newest.isNotEmpty()) item { Shelf(if (series) l("أحدث المسلسلات", "New series") else l("أحدث الأفلام", "New movies"), newest, null) }
            items(rows, key = { it.first.id }) { (c, list) -> Shelf(c.name, list, null) }
            if (newest.isEmpty()) item {
                Text(if (series) S.NoSeries.t else S.NoMovies.t, style = txt(18, color = K.Text2), modifier = Modifier.padding(32.dp))
            }
        }
    }
}
