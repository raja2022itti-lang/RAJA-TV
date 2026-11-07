package com.raja.tv.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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

private val vodFixed = listOf(
    HomeState.RECENT to "أُضيف حديثاً",
    HomeState.FAVORITES to "★ المفضلة",
    HomeState.ALL to "الكل"
)

@Composable
fun MoviesTab(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val cats = remember(catalog) { Repo.visible(catalog.movieCats) }
    val movies = remember(catalog, state.movieCat, favorites) {
        val hidden = Repo.hiddenCategoryIds(catalog.movieCats)
        val shown = catalog.movies.filter { it.categoryId !in hidden }
        when (state.movieCat) {
            HomeState.RECENT -> shown.sortedByDescending { it.added }.take(120)
            HomeState.FAVORITES -> catalog.movies.filter { "movie:${it.id}" in favorites }
            HomeState.ALL -> shown
            else -> catalog.movies.filter { it.categoryId == state.movieCat }
        }
    }
    Row(Modifier.fillMaxSize()) {
        CategoryColumn(vodFixed, cats, state.movieCat) { state.movieCat = it }
        Box(Modifier.weight(1f)) {
            if (movies.isEmpty()) Empty("ما فيه أفلام هنا.")
            else LazyVerticalGrid(
                GridCells.Adaptive(150.dp),
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(24.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(movies, key = { it.id }) { m ->
                    Poster(m.name, m.poster, m.rating) { nav.go(Screen.MovieDetail(m)) }
                }
            }
        }
    }
}

@Composable
fun ShowsTab(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val cats = remember(catalog) { Repo.visible(catalog.showCats) }
    val shows = remember(catalog, state.showCat, favorites) {
        val hidden = Repo.hiddenCategoryIds(catalog.showCats)
        val shown = catalog.shows.filter { it.categoryId !in hidden }
        when (state.showCat) {
            HomeState.RECENT -> shown.sortedByDescending { it.added }.take(120)
            HomeState.FAVORITES -> catalog.shows.filter { "show:${it.id}" in favorites }
            HomeState.ALL -> shown
            else -> catalog.shows.filter { it.categoryId == state.showCat }
        }
    }
    Row(Modifier.fillMaxSize()) {
        CategoryColumn(vodFixed, cats, state.showCat) { state.showCat = it }
        Box(Modifier.weight(1f)) {
            if (shows.isEmpty()) Empty("ما فيه مسلسلات هنا.")
            else LazyVerticalGrid(
                GridCells.Adaptive(150.dp),
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(24.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(shows, key = { it.id }) { s ->
                    Poster(s.name, s.poster, s.rating) { nav.go(Screen.ShowDetail(s)) }
                }
            }
        }
    }
}

// ------------------------------------------------------------- film page

@Composable
fun MovieScreen(movie: Movie) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    val info by produceState<MovieInfo?>(null, movie.id) { value = Repo.movieInfo(movie) }
    val key = "movie:${movie.id}"
    val resume = resumes.firstOrNull { it.key == key }
    val similar = remember(catalog, movie) { catalog.movies.filter { it.categoryId == movie.categoryId && it.id != movie.id }.take(15) }
    val playFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(5) {
            delay(120)
            runCatching { playFocus.requestFocus() }
        }
    }

    fun play() {
        nav.go(Screen.Player(VodPlay(listOf(VodItem(key, movie.name, movie.url, movie.poster)), 0)))
    }

    Box(Modifier.fillMaxSize()) {
        val backdrop = info?.backdrop
        if (backdrop != null) {
            Picture(backdrop, Modifier.fillMaxSize())
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xD90A0D1F))
            )
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(40.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            item(key = "head") {
                Row {
                    Picture(
                        movie.poster,
                        Modifier
                            .width(230.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.width(32.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(movie.name, style = txt(32, true))
                        val i = info
                        val meta = listOfNotNull(i?.year, i?.duration, (i?.rating ?: movie.rating)?.let { "★ $it" }, i?.genre)
                        if (meta.isNotEmpty()) Text(meta.joinToString("  ·  "), style = txt(16, color = K.Text2))
                        i?.plot?.let { Text(it, style = txt(16), maxLines = 6, overflow = TextOverflow.Ellipsis) }
                        i?.director?.let { Text("الإخراج: $it", style = txt(14, color = K.Text2)) }
                        i?.cast?.let { Text("التمثيل: $it", style = txt(14, color = K.Text2), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Btn(
                                if (resume != null) "▶ كمّل من ${minutes(resume.positionMs)}" else "▶ تشغيل",
                                primary = true,
                                modifier = Modifier.focusRequester(playFocus)
                            ) { play() }
                            if (resume != null) {
                                Btn("من البداية") {
                                    Repo.clearResume(key)
                                    play()
                                }
                            }
                            Btn(if (key in favorites) "★ في المفضلة" else "☆ أضف للمفضلة") { Repo.toggleFavorite(key) }
                            i?.trailer?.let { t ->
                                Btn("المقطع الدعائي") {
                                    val url = if (t.startsWith("http")) t else "https://www.youtube.com/watch?v=$t"
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                }
                            }
                        }
                    }
                }
            }
            if (similar.isNotEmpty()) {
                item(key = "similar") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Title("أفلام مشابهة")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(6.dp)) {
                            items(similar, key = { it.id }) { m ->
                                Poster(m.name, m.poster, m.rating, Modifier.width(140.dp)) { nav.go(Screen.MovieDetail(m)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------- series page

@Composable
fun ShowScreen(show: Show) {
    val nav = LocalNav.current
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    var failed by remember { mutableStateOf(false) }
    val episodes by produceState<List<Episode>?>(null, show.id) {
        value = try {
            Repo.episodes(show)
        } catch (e: Exception) {
            failed = true
            emptyList()
        }
    }
    val seasons = remember(episodes) { episodes.orEmpty().map { it.season }.distinct().sorted() }
    // The episode watched last, to go on from it.
    val last = remember(resumes, episodes) {
        val ids = episodes.orEmpty().mapTo(HashSet()) { "ep:${it.id}" }
        resumes.firstOrNull { it.key in ids }
    }
    var season by remember { mutableIntStateOf(-1) }
    val currentSeason = if (season in seasons) season else {
        last?.let { r -> episodes?.firstOrNull { "ep:${it.id}" == r.key }?.season } ?: seasons.firstOrNull() ?: 1
    }
    val inSeason = remember(episodes, currentSeason) { episodes.orEmpty().filter { it.season == currentSeason } }
    val showKey = "show:${show.id}"
    val playFocus = remember { FocusRequester() }
    LaunchedEffect(episodes != null) {
        repeat(5) {
            delay(120)
            runCatching { playFocus.requestFocus() }
        }
    }

    fun play(list: List<Episode>, i: Int) {
        val items = list.map { e ->
            VodItem("ep:${e.id}", "${show.name} - م${e.season} ح${e.number}", e.url, e.image ?: show.poster, show.id)
        }
        nav.go(Screen.Player(VodPlay(items, i)))
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "head") {
            Row {
                Picture(
                    show.poster,
                    Modifier
                        .width(200.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.width(28.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(show.name, style = txt(32, true))
                    val meta = listOfNotNull(
                        show.rating?.let { "★ $it" },
                        if (seasons.isNotEmpty()) "${seasons.size} موسم" else null,
                        episodes?.let { "${it.size} حلقة" }
                    )
                    if (meta.isNotEmpty()) Text(meta.joinToString("  ·  "), style = txt(16, color = K.Text2))
                    show.plot?.let { Text(it, style = txt(16), maxLines = 5, overflow = TextOverflow.Ellipsis) }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val all = episodes.orEmpty()
                        val lastIndex = last?.let { r -> all.indexOfFirst { "ep:${it.id}" == r.key } } ?: -1
                        if (lastIndex >= 0) {
                            val e = all[lastIndex]
                            Btn("▶ كمّل: م${e.season} ح${e.number}", primary = true, modifier = Modifier.focusRequester(playFocus)) {
                                val list = all.filter { it.season == e.season }
                                play(list, list.indexOfFirst { it.id == e.id }.coerceAtLeast(0))
                            }
                        } else if (all.isNotEmpty()) {
                            Btn("▶ شاهد من أول حلقة", primary = true, modifier = Modifier.focusRequester(playFocus)) {
                                val first = all.first().season
                                play(all.filter { it.season == first }, 0)
                            }
                        }
                        Btn(if (showKey in favorites) "★ في المفضلة" else "☆ أضف للمفضلة") { Repo.toggleFavorite(showKey) }
                    }
                }
            }
        }
        when {
            episodes == null -> item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = K.Accent)
                }
            }
            failed || episodes.isNullOrEmpty() -> item(key = "none") {
                Text(if (failed) "ما قدرنا نحمّل الحلقات. جرّب مرة ثانية." else "ما فيه حلقات.", style = txt(16, color = K.Text2))
            }
            else -> {
                if (seasons.size > 1) {
                    item(key = "seasons") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                            items(seasons) { s ->
                                Btn("الموسم $s", primary = s == currentSeason) { season = s }
                            }
                        }
                    }
                }
                itemsIndexed(inSeason, key = { _, e -> e.id }) { i, e ->
                    val r = resumes.firstOrNull { it.key == "ep:${e.id}" }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .tvClick(RoundedCornerShape(12.dp), lift = false) { play(inSeason, i) }
                            .background(K.Surface)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Picture(
                            e.image ?: show.poster,
                            Modifier
                                .width(150.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${e.number}. ${e.title}", style = txt(17, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            e.plot?.let { Text(it, style = txt(14, color = K.Text2), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                            if (r != null && r.durationMs > 0) {
                                Text("وقفت عند ${minutes(r.positionMs)} من ${minutes(r.durationMs)}", style = txt(13, true, K.Accent))
                            }
                        }
                    }
                }
            }
        }
    }
}
