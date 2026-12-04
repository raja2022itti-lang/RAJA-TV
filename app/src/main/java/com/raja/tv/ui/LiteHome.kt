package com.raja.tv.ui

import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.data.Repo
import com.raja.tv.data.Resume
import com.raja.tv.data.newestFirst
import kotlinx.coroutines.delay

/**
 * RAJA TV LITE (v3.0) home: a top bar of sections, a large featured title with «شاهد الآن»,
 * and «تابع المشاهدة» along the bottom. Same RAJA Panel sign-in and content as RAJA TV.
 */
private fun l(ar: String, en: String) = if (Lang.en) en else ar

private class Hero(val title: String, val image: String?, val open: () -> Unit)

@Composable
fun LiteHomeScreen() {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val resumes by Repo.resumes.collectAsState()

    val heroes = remember(catalog) {
        val hm = Repo.hiddenCategoryIds(catalog.movieCats)
        val hs = Repo.hiddenCategoryIds(catalog.showCats)
        val m = newestFirst(catalog.movies.filter { it.categoryId !in hm }, { it.added }, 4).first
        val s = newestFirst(catalog.shows.filter { it.categoryId !in hs }, { it.added }, 3).first
        (m.map { Hero(it.name, it.poster) { nav.go(Screen.MovieDetail(it)) } } +
            s.map { Hero(it.name, it.poster) { nav.go(Screen.ShowDetail(it)) } }).take(6)
    }
    var heroIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(heroes.size) {
        while (heroes.size > 1) {
            delay(9000)
            heroIndex = (heroIndex + 1) % heroes.size
        }
    }
    val hero = heroes.getOrNull(heroIndex.coerceAtMost((heroes.size - 1).coerceAtLeast(0)))

    val watchFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(5) { delay(120); runCatching { watchFocus.requestFocus() } }
    }

    Box(Modifier.fillMaxSize().background(K.Bg)) {
        // Featured picture across the screen, darkened toward the text and the bottom row.
        Crossfade(hero, label = "hero") { h ->
            Picture(h?.image, Modifier.fillMaxSize())
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(Color(0xF2070708), Color(0x99070708), Color(0x33070708)))
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xFA070708))
            )
        )

        Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 22.dp)) {
            TopBar()
            Spacer(Modifier.weight(1f))
            // Big title and the gold watch button (on the reading side: right in Arabic).
            Column(Modifier.width(520.dp)) {
                Text(
                    hero?.title ?: l("مرحباً بك", "Welcome"),
                    style = txt(48, true, Color(0xFFF3E6C8)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    Modifier.padding(top = 6.dp, bottom = 18.dp).width(260.dp).height(2.dp)
                        .background(Brush.horizontalGradient(listOf(K.Gold, Color.Transparent)))
                )
                Text(
                    "▶  " + l("شاهد الآن", "Watch now"),
                    style = txt(22, true, K.OnAccent),
                    modifier = Modifier
                        .focusRequester(watchFocus)
                        .tvClick(RoundedCornerShape(18.dp)) { hero?.open?.invoke() ?: nav.go(Screen.Channels) }
                        .background(Brush.verticalGradient(listOf(Color(0xFFF5D27A), Color(0xFFC9962E))))
                        .padding(horizontal = 40.dp, vertical = 14.dp)
                )
            }
            Spacer(Modifier.height(22.dp))
            ContinueRow(resumes)
        }
    }
}

@Composable
private fun TopBar() {
    val nav = LocalNav.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark(Modifier.size(56.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("RAJA TV", style = txt(24, true, K.Gold))
                Text("LITE  V3.0", style = txt(12, true, K.Text2))
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Tab(l("الرئيسية", "Home"), selected = true) { }
            Tab(l("مباشر", "Live")) { nav.go(Screen.Channels) }
            Tab(l("أفلام", "Movies")) { nav.go(Screen.Movies) }
            Tab(l("مسلسلات", "Series")) { nav.go(Screen.Series) }
            Tab(l("مدرّج", "Matches")) { nav.go(Screen.Matches) }
            Tab(l("بحث", "Search")) { nav.go(Screen.Search) }
            Tab(l("الإعدادات", "Settings")) { nav.go(Screen.Settings) }
        }
    }
}

@Composable
private fun Tab(label: String, selected: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Text(
        label,
        style = txt(18, selected, if (selected) K.Gold else K.Text),
        modifier = Modifier
            .tvClick(shape, onClick = onClick)
            .then(if (selected) Modifier.border(1.5.dp, K.Gold, shape) else Modifier)
            .background(if (selected) Color(0x33000000) else Color.Transparent)
            .padding(horizontal = 18.dp, vertical = 8.dp)
    )
}

@Composable
private fun ContinueRow(resumes: List<Resume>) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val list = resumes.take(12)
    Text(
        if (list.isEmpty()) l("جديد الأفلام", "New movies") else l("تابع المشاهدة", "Continue watching"),
        style = txt(22, true)
    )
    Spacer(Modifier.height(10.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(4.dp)) {
        if (list.isNotEmpty()) {
            items(list, key = { it.key }) { r ->
                val left = ((r.durationMs - r.positionMs) / 60000).coerceAtLeast(0)
                val part = if (r.durationMs > 0) (r.positionMs.toFloat() / r.durationMs).coerceIn(0f, 1f) else 0f
                WideCard(r.title, r.poster, l("متبقي $left دقيقة", "$left min left"), part) {
                    val movie = if (r.key.startsWith("movie:")) catalog.movies.firstOrNull { it.id == r.key.removePrefix("movie:") } else null
                    val show = r.showId?.let { id -> catalog.shows.firstOrNull { it.id == id } }
                    when {
                        movie != null -> nav.go(Screen.MovieDetail(movie))
                        show != null -> nav.go(Screen.ShowDetail(show))
                        else -> nav.go(Screen.Movies)
                    }
                }
            }
        } else {
            val movies = newestFirst(catalog.movies, { it.added }, 12).first
            items(movies, key = { it.id }) { m ->
                WideCard(m.name, m.poster, null, null) { nav.go(Screen.MovieDetail(m)) }
            }
        }
    }
}

@Composable
private fun WideCard(title: String, image: String?, note: String?, part: Float?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.width(300.dp).height(168.dp)
            .tvClick(shape, onClick = onClick)
            .background(K.Surface)
    ) {
        Picture(image, Modifier.fillMaxSize())
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE000000))))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(title, style = txt(18, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (note != null) Text(note, style = txt(12, color = K.Text2))
            if (part != null) {
                Box(
                    Modifier.padding(top = 6.dp).fillMaxWidth().height(4.dp)
                        .clip(RoundedCornerShape(2.dp)).background(Color(0x55FFFFFF))
                ) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(part).background(K.Gold))
                }
            }
        }
    }
}
