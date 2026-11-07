package com.raja.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.raja.tv.R
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.data.AccountInfo
import com.raja.tv.data.Channel
import com.raja.tv.data.Movie
import com.raja.tv.data.Repo
import com.raja.tv.data.Show
import com.raja.tv.player.LivePlay
import com.raja.tv.player.VodItem
import com.raja.tv.player.VodPlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(state: HomeState) {
    val refreshing by Repo.refreshing.collectAsState()
    val railFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(5) {
            delay(120)
            runCatching { railFocus.requestFocus() }
        }
    }
    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxHeight()
                .width(210.dp)
                .background(K.Surface)
                .padding(vertical = 24.dp, horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("RAJA TV", style = txt(26, true, K.Accent), modifier = Modifier.padding(start = 10.dp, bottom = 14.dp))
            Tab.entries.filter { it != Tab.HOME }.forEach { tab ->
                val selected = state.tab == tab
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(if (selected) Modifier.focusRequester(railFocus) else Modifier)
                        .onFocusChanged { if (it.isFocused) state.tab = tab }
                        .tvClick(RoundedCornerShape(12.dp), lift = false) { state.tab = tab }
                        .background(if (selected) K.Surface2 else K.Surface)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(tabIcon(tab)),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(if (selected) K.Accent else K.Text2),
                        modifier = Modifier.padding(end = 8.dp).size(22.dp)
                    )
                    Text(tab.label, style = txt(17, selected, if (selected) K.Text else K.Text2))
                }
            }
            Spacer(Modifier.weight(1f))
            if (refreshing) Text("يحدّث المحتوى…", style = txt(13, color = K.Text3), modifier = Modifier.padding(start = 10.dp))
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            when (state.tab) {
                Tab.HOME -> HomeTab()
                Tab.LIVE -> LiveTab(state)
                Tab.MOVIES -> MoviesTab(state)
                Tab.SHOWS -> ShowsTab(state)
                Tab.GUIDE -> GuideTab(state)
                Tab.SEARCH -> SearchTab(state)
                Tab.ACCOUNT -> AccountTab()
            }
        }
    }
}

// ------------------------------------------------------------------ home

@Composable
private fun HomeTab() {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val favorites by Repo.favorites.collectAsState()
    val resumes by Repo.resumes.collectAsState()
    val hiddenMovies = remember(catalog) { Repo.hiddenCategoryIds(catalog.movieCats) }
    val hiddenShows = remember(catalog) { Repo.hiddenCategoryIds(catalog.showCats) }
    val favChannels = remember(catalog, favorites) { catalog.channels.filter { "live:${it.id}" in favorites } }
    val newMovies = remember(catalog) { catalog.movies.filter { it.categoryId !in hiddenMovies }.sortedByDescending { it.added }.take(20) }
    val newShows = remember(catalog) { catalog.shows.filter { it.categoryId !in hiddenShows }.sortedByDescending { it.added }.take(20) }
    val favMovies = remember(catalog, favorites) { catalog.movies.filter { "movie:${it.id}" in favorites } }
    val favShows = remember(catalog, favorites) { catalog.shows.filter { "show:${it.id}" in favorites } }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(28.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        if (resumes.isNotEmpty()) {
            item(key = "resume") {
                Shelf("تابع المشاهدة") {
                    items(resumes, key = { it.key }) { r ->
                        Poster(
                            r.title, r.poster, null,
                            Modifier.width(150.dp),
                            progress = if (r.durationMs > 0) r.positionMs.toFloat() / r.durationMs else null
                        ) {
                            nav.go(Screen.Player(VodPlay(listOf(VodItem(r.key, r.title, r.url, r.poster, r.showId)), 0)))
                        }
                    }
                }
            }
        }
        if (favChannels.isNotEmpty()) {
            item(key = "fav-live") {
                Shelf("القنوات المفضلة") {
                    itemsIndexed(favChannels, key = { _, c -> c.id }) { i, ch ->
                        ChannelCard(ch) { nav.go(Screen.Player(LivePlay(favChannels, i))) }
                    }
                }
            }
        }
        if (favMovies.isNotEmpty()) item(key = "fav-movies") { MovieShelf("أفلامي المفضلة", favMovies) }
        if (favShows.isNotEmpty()) item(key = "fav-shows") { ShowShelf("مسلسلاتي المفضلة", favShows) }
        if (newMovies.isNotEmpty()) item(key = "new-movies") { MovieShelf("أفلام أُضيفت حديثاً", newMovies) }
        if (newShows.isNotEmpty()) item(key = "new-shows") { ShowShelf("مسلسلات أُضيفت حديثاً", newShows) }
        if (resumes.isEmpty() && favChannels.isEmpty() && newMovies.isEmpty() && newShows.isEmpty()) {
            item(key = "empty") {
                Text(
                    if (catalog.channels.isEmpty()) "ما وصل محتوى من الاشتراك للحين. جرّب «تحديث المحتوى» من «حسابي»."
                    else "افتح «مباشر» واختر قناة. القنوات اللي تضيفها للمفضلة تطلع هنا.",
                    style = txt(18, color = K.Text2)
                )
            }
        }
    }
}

@Composable
private fun Shelf(title: String, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title(title)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp),
            content = content
        )
    }
}

@Composable
private fun MovieShelf(title: String, movies: List<Movie>) {
    val nav = LocalNav.current
    Shelf(title) {
        items(movies, key = { it.id }) { m ->
            Poster(m.name, m.poster, m.rating, Modifier.width(150.dp)) { nav.go(Screen.MovieDetail(m)) }
        }
    }
}

@Composable
private fun ShowShelf(title: String, shows: List<Show>) {
    val nav = LocalNav.current
    Shelf(title) {
        items(shows, key = { it.id }) { s ->
            Poster(s.name, s.poster, s.rating, Modifier.width(150.dp)) { nav.go(Screen.ShowDetail(s)) }
        }
    }
}

@Composable
fun ChannelCard(ch: Channel, onClick: () -> Unit) {
    Column(
        Modifier
            .width(170.dp)
            .tvClick(RoundedCornerShape(14.dp), onClick = onClick)
            .background(K.Surface)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Logo(ch.logo, 90.dp)
        Spacer(Modifier.height(8.dp))
        Text(ch.name, style = txt(15, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------- search

@Composable
private fun SearchTab(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val q = state.query.trim().lowercase()
    val results = remember(q, catalog) {
        if (q.length < 2) null
        else {
            val hiddenLive = Repo.hiddenCategoryIds(catalog.liveCats)
            val hiddenMovies = Repo.hiddenCategoryIds(catalog.movieCats)
            val hiddenShows = Repo.hiddenCategoryIds(catalog.showCats)
            Triple(
                catalog.channels.filter { it.categoryId !in hiddenLive && q in it.name.lowercase() }.take(40),
                catalog.movies.filter { it.categoryId !in hiddenMovies && q in it.name.lowercase() }.take(40),
                catalog.shows.filter { it.categoryId !in hiddenShows && q in it.name.lowercase() }.take(40)
            )
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item(key = "box") {
            OutlinedTextField(
                value = state.query,
                onValueChange = { state.query = it },
                label = { Text("ابحث في القنوات والأفلام والمسلسلات") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = K.Text,
                    unfocusedTextColor = K.Text,
                    focusedBorderColor = K.Accent,
                    unfocusedBorderColor = K.Surface2,
                    focusedLabelColor = K.Accent,
                    unfocusedLabelColor = K.Text2,
                    cursorColor = K.Accent
                ),
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
            )
        }
        val r = results
        when {
            r == null -> item { Text("اكتب حرفين أو أكثر.", style = txt(16, color = K.Text2)) }
            r.first.isEmpty() && r.second.isEmpty() && r.third.isEmpty() -> item { Text("ما لقينا شي بهذا الاسم.", style = txt(16, color = K.Text2)) }
            else -> {
                if (r.first.isNotEmpty()) item(key = "r-live") {
                    Shelf("القنوات (${r.first.size})") {
                        itemsIndexed(r.first, key = { _, c -> c.id }) { i, ch ->
                            ChannelCard(ch) { nav.go(Screen.Player(LivePlay(r.first, i))) }
                        }
                    }
                }
                if (r.second.isNotEmpty()) item(key = "r-movies") { MovieShelf("الأفلام (${r.second.size})", r.second) }
                if (r.third.isNotEmpty()) item(key = "r-shows") { ShowShelf("المسلسلات (${r.third.size})", r.third) }
            }
        }
    }
}

// --------------------------------------------------------------- account

@Composable
private fun AccountTab() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val catalog by Repo.catalog.collectAsState()
    val guide by Repo.guide.collectAsState()
    val refreshing by Repo.refreshing.collectAsState()
    val account = remember { Repo.store.account }
    val info by produceState<AccountInfo?>(null) { value = Repo.accountInfo() }
    var openLast by remember { mutableStateOf(Repo.store.openLastChannel) }
    var showAdult by remember { mutableStateOf(Repo.store.showAdult) }
    var note by remember { mutableStateOf<String?>(null) }
    val dateFormat = remember { DateFormat.getDateInstance(DateFormat.LONG) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Title("حسابي")
        Column(
            Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(K.Surface)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (account?.isXtream == true) {
                if (account.panel) InfoLine("الدخول", "حساب RAJA") else InfoLine("الخادم", account.server)
                InfoLine("المستخدم", account.user)
                val i = info
                if (i != null) {
                    InfoLine("الحالة", if (i.status.equals("Active", true)) "فعّال" else i.status ?: "—")
                    InfoLine("ينتهي", i.expires?.let { dateFormat.format(Date(it)) } ?: "بدون تاريخ انتهاء")
                    InfoLine("الاتصالات", "${i.activeCons ?: 0} من ${i.maxCons ?: "—"}")
                } else {
                    InfoLine("الحالة", "…")
                }
            } else {
                InfoLine("قائمة M3U", account?.m3uUrl ?: "—")
            }
            InfoLine("المحتوى", "${catalog.channels.size} قناة · ${catalog.movies.size} فيلم · ${catalog.shows.size} مسلسل")
            InfoLine("دليل البرامج", if (guide.isEmpty()) "ما فيه دليل" else "${guide.size} قناة لها برامج")
        }
        note?.let { Text(it, style = txt(15, true, K.Accent)) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Btn(if (refreshing) "جارٍ التحديث…" else "تحديث المحتوى", primary = true) {
                if (!refreshing) scope.launch {
                    note = try {
                        Repo.refresh()
                        "تم تحديث المحتوى."
                    } catch (e: Exception) {
                        "ما قدرنا نحدّث: ${e.message ?: "خطأ"}"
                    }
                }
            }
            Btn("تحديث دليل البرامج") {
                scope.launch {
                    note = try {
                        Repo.refreshGuide(0)
                        "تم تحديث دليل البرامج."
                    } catch (e: Exception) {
                        "ما قدرنا نحدّث الدليل: ${e.message ?: "خطأ"}"
                    }
                }
            }
            Btn("تغيير الاشتراك") {
                Repo.signOut()
                nav.reset(Screen.Login)
            }
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_settings), contentDescription = null, colorFilter = ColorFilter.tint(K.Accent), modifier = Modifier.padding(end = 8.dp).size(24.dp))
            Title("الإعدادات")
        }
        Toggle("افتح آخر قناة لما يشتغل التطبيق", openLast) {
            openLast = !openLast
            Repo.store.openLastChannel = openLast
        }
        Toggle("أظهر محتوى الكبار", showAdult) {
            showAdult = !showAdult
            Repo.store.showAdult = showAdult
        }
        Text("RAJA TV مشغّل وسائط فقط، وما يوفّر أي قنوات أو محتوى. استخدمه مع اشتراك من مزوّد مرخّص.", style = txt(13, color = K.Text3))
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row {
        Text(label, style = txt(15, color = K.Text3), modifier = Modifier.width(130.dp))
        Text(value, style = txt(15, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .tvClick(RoundedCornerShape(14.dp), lift = false, onClick = onClick)
            .background(K.Surface)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = txt(16), modifier = Modifier.weight(1f))
        Box(
            Modifier
                .size(width = 52.dp, height = 28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (on) K.Accent else K.Surface2),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                Modifier
                    .padding(4.dp)
                    .size(20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (on) K.OnAccent else K.Text3)
            )
        }
    }
}

private fun tabIcon(tab: Tab): Int = when (tab) {
    Tab.HOME -> R.drawable.ic_tv
    Tab.LIVE -> R.drawable.ic_tv
    Tab.MOVIES -> R.drawable.ic_movie
    Tab.SHOWS -> R.drawable.ic_series
    Tab.GUIDE -> R.drawable.ic_guide
    Tab.SEARCH -> R.drawable.ic_search
    Tab.ACCOUNT -> R.drawable.ic_account
}
