package com.raja.tv.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.raja.tv.BuildConfig
import com.raja.tv.R
import com.raja.tv.data.Account
import com.raja.tv.data.AccountInfo
import com.raja.tv.data.Store
import com.raja.tv.data.Updater
import androidx.compose.ui.platform.LocalContext
import com.raja.tv.data.Channel
import com.raja.tv.data.Movie
import com.raja.tv.data.Repo
import com.raja.tv.data.Show
import com.raja.tv.data.newestFirst
import com.raja.tv.player.LivePlay
import com.raja.tv.player.VodItem
import com.raja.tv.player.VodPlay
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

// ------------------------------------------------------------------ home

private class HomeButton(val icon: Int, val label: S, val busyLabel: S? = null, val iconOnly: Boolean = false, val onClick: () -> Unit)

@Composable
fun HomeScreen(state: HomeState) {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val catalog by Repo.catalog.collectAsState()
    val refreshing by Repo.refreshing.collectAsState()
    var note by remember { mutableStateOf<String?>(null) }

    // The rows follow the subscription's data: newest by date added when the source gives it.
    val movieRow = remember(catalog) {
        val hidden = Repo.hiddenCategoryIds(catalog.movieCats)
        newestFirst(catalog.movies.filter { it.categoryId !in hidden }, { it.added }, 20)
    }
    val showRow = remember(catalog) {
        val hidden = Repo.hiddenCategoryIds(catalog.showCats)
        newestFirst(catalog.shows.filter { it.categoryId !in hidden }, { it.added }, 20)
    }

    fun refresh() {
        if (refreshing) return
        note = null
        scope.launch {
            note = try {
                Repo.refresh()
                runCatching { Repo.refreshGuide(0) }
                S.RefreshDone.t
            } catch (e: Exception) {
                S.RefreshFailed.f(com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t })
            }
        }
    }

    val buttons = listOf(
        HomeButton(R.drawable.ic_tv, S.Channels) { nav.go(Screen.Channels) },
        HomeButton(R.drawable.ic_movie, S.Movies) { nav.go(Screen.Movies) },
        HomeButton(R.drawable.ic_series, S.Series) { nav.go(Screen.Series) },
        HomeButton(R.drawable.ic_download, S.MyDownloads) { nav.go(Screen.Downloads) },
        HomeButton(R.drawable.ic_search, S.Search, iconOnly = true) { nav.go(Screen.Search) },
        HomeButton(R.drawable.ic_settings, S.Settings, iconOnly = true) { nav.go(Screen.Settings) },
        HomeButton(R.drawable.ic_refresh, S.Refresh, S.Refreshing, iconOnly = true) { refresh() }
    )
    val focus = remember { List(buttons.size) { FocusRequester() } }
    val update by Updater.available.collectAsState()
    val downloading by Updater.progress.collectAsState()
    val context = LocalContext.current
    // A new version is looked for when the home screen opens, and every hour while it stays open (a TV is often
    // left on for days).
    LaunchedEffect(Unit) {
        runCatching { Updater.check() }
        while (true) {
            kotlinx.coroutines.delay(3_600_000L)
            runCatching { Updater.check(force = true) }
        }
    }
    LaunchedEffect(Unit) {
        repeat(5) {
            delay(120)
            runCatching { focus[state.homeButton.coerceIn(0, buttons.lastIndex)].requestFocus() }
        }
    }

    val resumes by Repo.resumes.collectAsState()
    // "Continue watching": the films and series the viewer left half way, opened as they are elsewhere in the app.
    val resumeRow = remember(catalog, resumes) {
        val movies = catalog.movies.associateBy { it.id }
        val shows = catalog.shows.associateBy { it.id }
        resumes.mapNotNull<com.raja.tv.data.Resume, Pair<com.raja.tv.data.Resume, Screen>> { r ->
            when {
                r.key.startsWith("movie:") -> movies[r.key.removePrefix("movie:")]?.let { r to Screen.MovieDetail(it) }
                r.showId != null -> shows[r.showId]?.let { r to Screen.ShowDetail(it) }
                else -> null
            }
        }.distinctBy { it.second }.take(20)
    }
    val hero = movieRow.first.firstOrNull()

    // Charcoal layout (RAJA TV identity): a top bar, a large banner of the newest film, then rows that scroll.
    Column(
        Modifier
            .fillMaxSize()
            .background(K.Bg)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(K.Surface)
                .padding(horizontal = 28.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrandLogo(Modifier.height(34.dp).width(110.dp))
            Box(Modifier.padding(horizontal = 10.dp).width(1.dp).height(24.dp).background(K.Text3))
            buttons.forEachIndexed { i, b ->
                if (!b.iconOnly) TopTab(b.label.t, focus[i], onFocused = { state.homeButton = i }, onClick = b.onClick)
            }
            Spacer(Modifier.weight(1f))
            buttons.forEachIndexed { i, b ->
                if (b.iconOnly) TopIcon(
                    b.icon,
                    if (refreshing && b.busyLabel != null) b.busyLabel.t else b.label.t,
                    focus[i],
                    onFocused = { state.homeButton = i },
                    onClick = b.onClick
                )
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (hero != null) Hero(
                hero.name,
                hero.poster,
                onWatch = { nav.go(Screen.Player(VodPlay(listOf(VodItem("movie:${hero.id}", hero.name, hero.url, hero.poster)), 0))) },
                onDetails = { nav.go(Screen.MovieDetail(hero)) }
            )
            Column(
                Modifier.padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val line = note ?: if (catalog.channels.isEmpty() && catalog.movies.isEmpty() && catalog.shows.isEmpty()) S.NoContent.t else null
                if (line != null) {
                    Text(
                        line,
                        style = txt(14, color = K.Text2),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }
                RequestReadyStrip { r ->
                    if (r.status == "available") {
                        state.query = r.found.ifBlank { r.title }
                        refresh()
                        nav.go(Screen.Search)
                    } else nav.go(Screen.Request(r.kind, r.title))
                }
                update?.let { v ->
                    // A newer version: one press downloads and installs it (no Downloader, no code).
                    Text(
                        downloading?.let { S.UpdateDownloading.f(it) } ?: S.UpdateAvailable.f(v.name),
                        style = txt(17, true, K.OnAccent),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .tvClick(RoundedCornerShape(14.dp), lift = false) {
                                if (downloading == null) scope.launch {
                                    note = try {
                                        if (Updater.install(context, v) == Updater.Result.NEEDS_PERMISSION) S.UpdateAllow.t else null
                                    } catch (e: Exception) {
                                        S.UpdateFailed.f(com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t })
                                    }
                                }
                            }
                            .background(K.Accent)
                            .padding(vertical = 10.dp)
                    )
                    val notes = notesOf(v)
                    if (notes.isNotEmpty()) {
                        // What the update fixes, so the customer knows why to press it.
                        Text(
                            S.WhatsNew.t + "  " + notes.take(3).joinToString("  ·  "),
                            style = txt(13, color = K.Text2),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }
                if (resumeRow.isNotEmpty()) {
                    TitleRow(S.ContinueWatching.t, null, null) {
                        items(resumeRow, key = { it.first.key }) { (r, screen) ->
                            val p = if (r.durationMs > 0) (r.positionMs.toFloat() / r.durationMs).coerceIn(0f, 1f) else null
                            WideCard(r.title, r.poster, p) { nav.go(screen) }
                        }
                    }
                }
                val (movies, moviesDated) = movieRow
                TitleRow(
                    if (moviesDated) S.LatestMovies.t else S.MoviesFromList.t,
                    if (moviesDated) null else S.SourceOrder.t,
                    if (catalog.movies.isEmpty()) S.NoMovies.t else null
                ) {
                    items(movies, key = { it.id }) { m ->
                        WideCard(m.name, m.poster) { nav.go(Screen.MovieDetail(m)) }
                    }
                }
                val (shows, showsDated) = showRow
                TitleRow(
                    if (showsDated) S.LatestSeries.t else S.SeriesFromList.t,
                    if (showsDated) S.ByUpdateDate.t else S.SourceOrder.t,
                    if (catalog.shows.isEmpty()) S.NoSeries.t else null
                ) {
                    items(shows, key = { it.id }) { sh ->
                        WideCard(sh.name, sh.poster) { nav.go(Screen.ShowDetail(sh)) }
                    }
                }
            }
        }
    }
}

/** The large banner: the picture fills it and fades into the charcoal behind the title and the two buttons. */
@Composable
private fun Hero(title: String, image: String?, onWatch: () -> Unit, onDetails: () -> Unit) {
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    Box(
        Modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        Picture(image, Modifier.fillMaxSize())
        // Dark where the text sits (the right in Arabic, the left in English) and at the bottom edge.
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(if (rtl) listOf(Color.Transparent, K.Bg.copy(alpha = 0.75f), K.Bg) else listOf(K.Bg, K.Bg.copy(alpha = 0.75f), Color.Transparent)))
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, K.Bg)))
        )
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 460.dp)
                .padding(horizontal = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(title, style = txt(32, true), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Btn(S.Watch.t, primary = true, onClick = onWatch)
                Btn(S.Details.t, onClick = onDetails)
            }
        }
    }
}

/** A row card: the picture fills it, the name sits over the bottom, and a gold bar shows how much was watched. */
@Composable
private fun WideCard(title: String, image: String?, progress: Float? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .padding(4.dp)
            .width(168.dp)
            .aspectRatio(0.82f)
            .tvClick(shape, onClick = onClick)
            .background(K.Surface)
    ) {
        Picture(image, Modifier.fillMaxSize())
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000))))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = txt(15, true), maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (progress != null) {
                Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x66FFFFFF))) {
                    Box(Modifier.fillMaxWidth(progress).height(4.dp).background(K.Accent))
                }
            }
        }
    }
}

/** A section name in the top bar: the gold frame shows the selected one. */
@Composable
private fun TopTab(label: String, focus: FocusRequester, onFocused: () -> Unit, onClick: () -> Unit) {
    Text(
        label,
        style = txt(16, true),
        maxLines = 1,
        modifier = Modifier
            .focusRequester(focus)
            .onFocusChanged { if (it.isFocused) onFocused() }
            .tvClick(RoundedCornerShape(12.dp), lift = false, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

/** An icon button of the top bar (search, settings, refresh); its name is read out by TalkBack. */
@Composable
private fun TopIcon(icon: Int, label: String, focus: FocusRequester, onFocused: () -> Unit, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .focusRequester(focus)
            .onFocusChanged { if (it.isFocused) onFocused() }
            .tvClick(RoundedCornerShape(12.dp), lift = false, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        AppIcon(icon, K.Text, 24.dp)
    }
}

/** A titled row of posters (or a short note when there is nothing to show). */
@Composable
private fun TitleRow(title: String, note: String?, empty: String?, content: LazyListScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(K.Accent)
            )
            Spacer(Modifier.width(10.dp))
            Text(title, style = txt(18, true))
            if (note != null) {
                Spacer(Modifier.width(10.dp))
                Text(note, style = txt(12, color = K.Text3), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (empty != null) {
            Text(empty, style = txt(15, color = K.Text2), modifier = Modifier.padding(vertical = 40.dp))
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 6.dp),
                content = content
            )
        }
    }
}

/** A poster with its name over the bottom edge (the picture keeps its own colours). */
@Composable
fun TitleCard(title: String, image: String?, width: Dp, modifier: Modifier = Modifier, onFocus: (() -> Unit)? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .width(width)
            .aspectRatio(2f / 3f)
            .then(if (onFocus != null) Modifier.onFocusChanged { if (it.isFocused) onFocus() } else Modifier)
            .tvClick(shape, onClick = onClick)
            .background(K.Surface)
    ) {
        Picture(image, Modifier.fillMaxSize())
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000))))
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Text(
                title,
                style = txt(12, true),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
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
        Logo(ch.logo, 90.dp, ch.name)
        Spacer(Modifier.height(8.dp))
        Text(ch.name, style = txt(15, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Shelf(title: String, content: LazyListScope.() -> Unit) {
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
            TitleCard(m.name, m.poster, 130.dp) { nav.go(Screen.MovieDetail(m)) }
        }
    }
}

@Composable
private fun ShowShelf(title: String, shows: List<Show>) {
    val nav = LocalNav.current
    Shelf(title) {
        items(shows, key = { it.id }) { s ->
            TitleCard(s.name, s.poster, 130.dp) { nav.go(Screen.ShowDetail(s)) }
        }
    }
}

// ---------------------------------------------------------------- search

@Composable
fun SearchScreen(state: HomeState) {
    val nav = LocalNav.current
    val catalog by Repo.catalog.collectAsState()
    val q = state.query.trim().lowercase()
    val box = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(5) {
            delay(120)
            runCatching { box.requestFocus() }
        }
    }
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
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(S.Search.t)
        AccentLine()
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(28.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item(key = "box") {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = { state.query = it },
                    label = { Text(S.SearchHint.t) },
                    singleLine = true,
                    colors = fieldColors(),
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                        .focusRequester(box)
                )
            }
            val r = results
            when {
                r == null -> item { Text(S.TypeTwo.t, style = txt(16, color = K.Text2)) }
                r.first.isEmpty() && r.second.isEmpty() && r.third.isEmpty() -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(S.NothingFound.t, style = txt(16, color = K.Text2))
                        // Not there: ask for it in one press.
                        if (Repo.store.account?.panel == true) {
                            Btn(S.RequestFor.f(state.query.trim()), primary = true) { nav.go(Screen.Request("movie", state.query.trim())) }
                        }
                    }
                }
                else -> {
                    if (r.first.isNotEmpty()) item(key = "r-live") {
                        Shelf(S.ResultsChannels.f(r.first.size)) {
                            itemsIndexed(r.first, key = { _, c -> c.id }) { i, ch ->
                                ChannelCard(ch) { nav.go(Screen.Player(LivePlay(r.first, i))) }
                            }
                        }
                    }
                    if (r.second.isNotEmpty()) item(key = "r-movies") { MovieShelf(S.ResultsMovies.f(r.second.size), r.second) }
                    if (r.third.isNotEmpty()) item(key = "r-shows") { ShowShelf(S.ResultsSeries.f(r.third.size), r.third) }
                }
            }
        }
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = K.Text,
    unfocusedTextColor = K.Text,
    focusedBorderColor = K.Accent,
    unfocusedBorderColor = K.Accent.copy(alpha = 0.35f),
    focusedLabelColor = K.Accent,
    unfocusedLabelColor = K.Text2,
    cursorColor = K.Accent,
    focusedContainerColor = K.Surface,
    unfocusedContainerColor = K.Surface
)

// -------------------------------------------------------------- settings

@Composable
fun SettingsScreen() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val catalog by Repo.catalog.collectAsState()
    val guide by Repo.guide.collectAsState()
    val refreshing by Repo.refreshing.collectAsState()
    val account = remember { Repo.store.account }
    val info by produceState<AccountInfo?>(null) { value = Repo.accountInfo() }
    var openLast by remember { mutableStateOf(Repo.store.openLastChannel) }
    var showAdult by remember { mutableStateOf(Repo.store.showAdult) }
    var scoreClock by remember { mutableStateOf(Repo.store.scoreClock) }
    var external by remember { mutableStateOf(Repo.store.externalPlayer) }
    var goalAnim by remember { mutableStateOf(Repo.store.goalAnim) }
    var clockDelay by remember { mutableStateOf(Repo.store.clockDelay) }
    var clockTest by remember { mutableStateOf(Repo.store.clockTest) }
    var note by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(Repo.store.accounts) }
    var deleting by remember { mutableStateOf<Account?>(null) }
    var switching by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    var userNote by remember { mutableStateOf<String?>(null) }
    val dateFormat = remember(Lang.code) { DateFormat.getDateInstance(DateFormat.LONG, Lang.locale) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(5) {
            delay(120)
            runCatching { first.requestFocus() }
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(S.Settings.t)
        AccentLine()
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(S.LanguageLabel.t, style = txt(17, true, K.Accent))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Btn("العربية", primary = !Lang.en, modifier = Modifier.focusRequester(first)) { Lang.set("ar") }
                Btn("English", primary = Lang.en) { Lang.set("en") }
            }
            Text(S.MotionLabel.t, style = txt(17, true, K.Accent), modifier = Modifier.padding(top = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Btn(S.MotionFull.t, primary = Ui.motion == Motion.FULL) { Ui.chooseMotion(Motion.FULL) }
                Btn(S.MotionReduced.t, primary = Ui.motion == Motion.REDUCED) { Ui.chooseMotion(Motion.REDUCED) }
                Btn(S.MotionOff.t, primary = Ui.motion == Motion.OFF) { Ui.chooseMotion(Motion.OFF) }
            }
            Toggle(S.OpenLast.t, openLast) {
                openLast = !openLast
                Repo.store.openLastChannel = openLast
            }
            Toggle(S.ExternalPlayerOn.t, external) {
                external = !external
                Repo.store.externalPlayer = external
            }
            Toggle(S.ScoreClockOn.t, scoreClock) {
                scoreClock = !scoreClock
                Repo.store.scoreClock = scoreClock
            }
            // Shown whether the score clock is on or off: the test channel draws its own clock.
            Toggle(S.ClockTestOn.t, clockTest) {
                clockTest = !clockTest
                Repo.store.clockTest = clockTest
            }
            if (scoreClock) {
                Toggle(S.GoalAnimOn.t, goalAnim) {
                    goalAnim = !goalAnim
                    Repo.store.goalAnim = goalAnim
                }
                // Each press: the next delay (0 → 120 s), used only when the channel's clock cannot be read.
                Btn(S.ClockDelay.f(clockDelay)) {
                    clockDelay = listOf(0, 15, 30, 45, 60, 90, 120).let { l -> l[(l.indexOf(clockDelay) + 1) % l.size] }
                    Repo.store.clockDelay = clockDelay
                }
            }
            Toggle(S.ShowAdult.t, showAdult) {
                showAdult = !showAdult
                Repo.store.showAdult = showAdult
            }
            // Two presses, so it is not cleared by mistake.
            Btn(if (clearing) S.ClearHistoryConfirm.t else S.ClearHistory.t, primary = clearing) {
                if (clearing) {
                    Repo.clearHistory()
                    clearing = false
                    note = S.HistoryCleared.t
                } else clearing = true
            }

            // The users kept on this TV: switch, delete, or add one.
            Text(S.Users.t, style = txt(17, true, K.Accent), modifier = Modifier.padding(top = 6.dp))
            Text(S.UsersHint.t, style = txt(13, color = K.Text3))
            saved.forEach { a ->
                val current = account != null && Store.sameUser(a, account)
                val confirm = deleting?.let { Store.sameUser(it, a) } == true
                Row(
                    Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        Modifier
                            .weight(1f)
                            .tvClick(RoundedCornerShape(14.dp), lift = false) {
                                if (!current && !switching) {
                                    switching = true
                                    userNote = null
                                    scope.launch {
                                        try {
                                            signInWith(a)
                                            nav.reset(Screen.Splash)
                                        } catch (e: Exception) {
                                            userNote = signInError(e)
                                        } finally {
                                            switching = false
                                        }
                                    }
                                }
                            }
                            .background(if (current) K.Surface2 else K.Surface)
                            .border(1.5.dp, K.Accent.copy(alpha = if (current) 0.9f else 0.3f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon(R.drawable.ic_account, K.Accent, 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            if (a.kind == Account.M3U) "M3U" else a.user,
                            style = txt(17, true),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (current) {
                            Text(
                                S.CurrentUser.t,
                                style = txt(13, true, K.OnAccent),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(K.Accent)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Btn(if (confirm) S.ConfirmDelete.t else S.DeleteUser.t, primary = confirm) {
                        if (confirm) {
                            Repo.store.forgetAccount(a)
                            saved = Repo.store.accounts
                            deleting = null
                            if (current) {
                                Repo.signOut()
                                nav.reset(Screen.Login)
                            }
                        } else deleting = a
                    }
                }
            }
            if (switching) Text(S.SigningIn.t, style = txt(15, true, K.Accent))
            userNote?.let { Text(it, style = txt(15, true, K.Live)) }
            Btn(S.AddUser.t, primary = true) { nav.go(Screen.AddUser) }

            Text(S.Account.t, style = txt(17, true, K.Accent), modifier = Modifier.padding(top = 6.dp))
            Column(
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(K.Surface)
                    .border(1.dp, K.Accent.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (account?.isXtream == true) {
                    if (account.panel) InfoLine(S.SignInWith.t, S.RajaAccount.t) else InfoLine(S.Server.t, account.server)
                    InfoLine(S.User.t, account.user)
                    val i = info
                    if (i != null) {
                        InfoLine(S.Status.t, if (i.status.equals("Active", true)) S.Active.t else i.status ?: "—")
                        InfoLine(S.Expires.t, i.expires?.let { dateFormat.format(Date(it)) } ?: S.NoExpiry.t)
                        InfoLine(S.Connections.t, S.ConnectionsOf.f(i.activeCons ?: 0, i.maxCons ?: "—"))
                    } else {
                        InfoLine(S.Status.t, "…")
                    }
                } else {
                    InfoLine(S.M3uList.t, account?.m3uUrl ?: "—")
                }
                InfoLine(S.Content.t, S.ContentCounts.f(catalog.channels.size, catalog.movies.size, catalog.shows.size))
                InfoLine(S.Guide.t, if (guide.isEmpty()) S.NoGuide.t else S.GuideCount.f(guide.size))
            }
            note?.let { Text(it, style = txt(15, true, K.Accent)) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Btn(if (refreshing) S.Refreshing.t else S.RefreshContent.t, primary = true) {
                    if (!refreshing) scope.launch {
                        note = try {
                            Repo.refresh()
                            S.RefreshDone.t
                        } catch (e: Exception) {
                            S.RefreshFailed.f(com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t })
                        }
                    }
                }
                Btn(S.RefreshGuide.t) {
                    scope.launch {
                        note = try {
                            Repo.refreshGuide(0)
                            S.GuideDone.t
                        } catch (e: Exception) {
                            S.GuideFailed.f(com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t })
                        }
                    }
                }
            }
            Text(S.Disclaimer.t, style = txt(13, color = K.Text3))
            Updater.available.collectAsState().value?.let { v ->
                val notes = notesOf(v)
                if (notes.isNotEmpty()) {
                    Text(S.WhatsNew.t, style = txt(15, true, K.Accent))
                    notes.forEach { Text("•  $it", style = txt(14, color = K.Text2)) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(S.VersionLabel.f(BuildConfig.VERSION_NAME), style = txt(14, color = K.Text2))
                val update by Updater.available.collectAsState()
                val downloading by Updater.progress.collectAsState()
                val context = LocalContext.current
                val v = update
                Btn(
                    when {
                        downloading != null -> S.UpdateDownloading.f(downloading)
                        v != null -> S.UpdateAvailable.f(v.name)
                        else -> S.CheckUpdate.t
                    },
                    primary = v != null
                ) {
                    if (downloading == null) scope.launch {
                        note = try {
                            val found = if (v == null) Updater.check(force = true) else v
                            when {
                                found == null -> S.UpToDate.t
                                v == null -> null
                                Updater.install(context, found) == Updater.Result.NEEDS_PERMISSION -> S.UpdateAllow.t
                                else -> null
                            }
                        } catch (e: Exception) {
                            S.UpdateFailed.f(com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t })
                        }
                    }
                }
            }
        }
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
