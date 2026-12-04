package com.raja.tv

import android.os.Bundle
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.raja.tv.data.Repo
import com.raja.tv.player.PlayerScreen
import com.raja.tv.ui.ChannelsScreen
import com.raja.tv.ui.HomeScreen
import com.raja.tv.ui.HomeState
import com.raja.tv.ui.K
import com.raja.tv.ui.Lang
import com.raja.tv.ui.LocalNav
import com.raja.tv.ui.LoginScreen
import com.raja.tv.ui.RequestScreen
import com.raja.tv.ui.MovieScreen
import com.raja.tv.ui.MoviesScreen
import com.raja.tv.ui.Nav
import com.raja.tv.ui.Screen
import com.raja.tv.ui.SearchScreen
import com.raja.tv.ui.SeriesScreen
import com.raja.tv.ui.SettingsScreen
import com.raja.tv.ui.ShowScreen
import com.raja.tv.ui.SplashScreen
import com.raja.tv.ui.Ui

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Release builds: the player writes nothing to the TV's logs (its errors can name stream addresses).
        if (!BuildConfig.DEBUG) quietPlayerLogs()
        Repo.init(this)
        com.raja.tv.player.FrameReader.guard(this)
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch { com.raja.tv.data.Panel.reportCrash(applicationContext) }
        // Downloads kept for watching without internet: their list comes back, unfinished ones go on.
        com.raja.tv.data.Downloads.init(this, Repo.http)
        // The newest titles of the customer's server go to the panel too (for a server the panel cannot reach).
        com.raja.tv.data.NewFeed.startReporting()
        // A phone gets its own upright screens; a TV (or a tablet) stays as it was, on its side.
        com.raja.tv.ui.Device.init(this)
        requestedOrientation = if (com.raja.tv.ui.Device.phone) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        Lang.init(Repo.store)
        Ui.init(Repo.store)
        setContent {
            val nav = remember { Nav(if (Repo.store.account == null) Screen.Login else Screen.Splash) }
            val home = remember { HomeState() }
            BackHandler(enabled = nav.canGoBack) { nav.back() }
            val phone = com.raja.tv.ui.Device.phone
            val top = nav.top
            LaunchedEffect(top) { com.raja.tv.ui.Device.orient(this@MainActivity, top) }
            // Arabic right-to-left, English left-to-right, on every screen.
            CompositionLocalProvider(LocalLayoutDirection provides Lang.direction, LocalNav provides nav) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(K.Bg)
                ) {
                    when (val s = nav.top) {
                        Screen.Login -> LoginScreen { nav.reset(Screen.Splash) }
                        Screen.Splash -> SplashScreen { openLast ->
                            nav.reset(Screen.Home)
                            if (openLast != null) nav.go(Screen.Player(openLast))
                        }
                        Screen.Home -> if (BuildConfig.LITE && !phone) com.raja.tv.ui.LiteHomeScreen(home) else if (phone) com.raja.tv.ui.PhoneShell(home) else HomeScreen(home)
                        Screen.Channels -> if (phone) ChannelsScreen(home) else com.raja.tv.ui.MatchHub { ChannelsScreen(home) }
                        Screen.Movies -> if (BuildConfig.LITE && !phone) com.raja.tv.ui.LiteVodScreen(home, series = false) else MoviesScreen(home)
                        Screen.Series -> if (BuildConfig.LITE && !phone) com.raja.tv.ui.LiteVodScreen(home, series = true) else SeriesScreen(home)
                        Screen.AllMovies -> MoviesScreen(home)
                        Screen.AllSeries -> SeriesScreen(home)
                        Screen.Settings -> SettingsScreen()
                        Screen.Search -> SearchScreen(home)
                        Screen.AddUser -> LoginScreen(adding = true) { nav.reset(Screen.Splash) }
                        is Screen.Request -> RequestScreen(s.kind, s.title)
                        Screen.Matches -> if (phone) com.raja.tv.ui.MatchesScreen() else com.raja.tv.ui.MatchHub()
                        Screen.Downloads -> com.raja.tv.ui.DownloadsScreen()
                        is Screen.MovieDetail -> if (phone) com.raja.tv.ui.PhoneMovieScreen(s.movie) else MovieScreen(s.movie)
                        is Screen.ShowDetail -> if (phone) com.raja.tv.ui.PhoneShowScreen(s.show) else ShowScreen(s.show)
                        // The video itself keeps the usual left-to-right timeline in both languages.
                        is Screen.Player -> CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            // Another app plays it when chosen in the settings (back here right after).
                            val outside = remember(s) { if (Repo.store.externalPlayer) com.raja.tv.player.ExternalPlayer.linkOf(s.play) else null }
                            var here by remember(s) { androidx.compose.runtime.mutableStateOf(outside == null) }
                            if (!here) LaunchedEffect(s) {
                                if (com.raja.tv.player.ExternalPlayer.open(this@MainActivity, outside!!.first, outside.second)) nav.back() else here = true
                            } else if (phone) com.raja.tv.ui.PhonePlayerFrame(s.play is com.raja.tv.player.LivePlay, { nav.back() }) {
                                PlayerScreen(s.play) { nav.back() }
                            } else PlayerScreen(s.play) { nav.back() }
                        }
                    }
                }
            }
            // This device and how playback goes on it, for RAJA Panel (once at start, then every 5 minutes).
            val appContext = applicationContext
            LaunchedEffect(Unit) { com.raja.tv.player.PlayStats.run(appContext) }
            // Keep the guide fresh while the app runs (every 12 hours).
            LaunchedEffect(Unit) {
                while (true) {
                    kotlinx.coroutines.delay(30L * 60L * 1000L)
                    if (Repo.store.account != null) runCatching { Repo.refreshGuide() }
                }
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private fun quietPlayerLogs() {
    androidx.media3.common.util.Log.setLogLevel(androidx.media3.common.util.Log.LOG_LEVEL_OFF)
    androidx.media3.common.util.Log.setLogStackTraces(false)
}
