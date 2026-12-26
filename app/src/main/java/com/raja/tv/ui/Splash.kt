package com.raja.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.raja.tv.data.Panel
import com.raja.tv.data.PanelDenied
import com.raja.tv.data.Repo
import com.raja.tv.player.LivePlay
import com.raja.tv.player.Play
import kotlinx.coroutines.launch

/** Opens with what the TV kept, or loads the subscription the first time. */
@Composable
fun SplashScreen(onDone: (Play?) -> Unit) {
    val nav = LocalNav.current
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        error = null
        try {
            // A panel customer: ask the panel again (moved to another server, stopped, expired).
            val acc = Repo.store.account
            if (acc != null && acc.panel) {
                try {
                    val now = Panel.login(acc.user, acc.pass, again = false)
                    if (now.server != acc.server || now.user != acc.user || now.pass != acc.pass) Repo.signIn(now)
                } catch (e: PanelDenied) {
                    throw e
                } catch (e: Exception) {
                    // No answer from the panel: open with what the TV has.
                }
            }
            val cached = Repo.loadCached()
            val c = Repo.catalog.value
            val old = System.currentTimeMillis() - c.loadedAt > Repo.CATALOG_MAX_AGE
            if (!cached || c.channels.isEmpty() && c.movies.isEmpty() && c.shows.isEmpty()) {
                Repo.refresh()
            } else if (old) {
                // Refreshed behind the scenes: the app opens at once.
                Repo.scope.launch { runCatching { Repo.refresh() } }
            }
            Repo.scope.launch { runCatching { Repo.refreshGuide() } }
            val last = if (Repo.store.openLastChannel) Repo.store.lastChannel else null
            val channels = Repo.catalog.value.channels
            val i = if (last == null) -1 else channels.indexOfFirst { it.id == last }
            if (i >= 0) {
                val cat = channels[i].categoryId
                val list = channels.filter { it.categoryId == cat }
                onDone(LivePlay(list, list.indexOfFirst { it.id == last }.coerceAtLeast(0)))
            } else {
                onDone(null)
            }
        } catch (e: PanelDenied) {
            error = panelMessage(e.code, com.raja.tv.data.Redact.of(e))
        } catch (e: Exception) {
            error = S.LoadFailed.f(com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t })
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            val come = remember { androidx.compose.animation.core.Animatable(if (Device.phone || Ui.motion == Motion.OFF) 1f else 0f) }
            LaunchedEffect(Unit) { come.animateTo(1f, androidx.compose.animation.core.tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
            BrandLogo(Modifier.width(if (Device.phone) 260.dp else 320.dp).graphicsLayer { alpha = come.value; scaleX = 0.9f + come.value * 0.1f; scaleY = scaleX })
            val e = error
            if (e == null) {
                if (Device.phone) CircularProgressIndicator(color = K.Accent)
                else androidx.compose.material3.LinearProgressIndicator(Modifier.width(220.dp).height(3.dp), color = K.Accent, trackColor = K.Surface2)
                Text(S.LoadingContent.t, style = txt(16, color = K.Text2))
            } else {
                Text(e, style = txt(16, color = K.Text2))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Btn(S.Retry.t, primary = true) { attempt++ }
                    if (com.raja.tv.data.Downloads.items.value.any { it.state == com.raja.tv.data.Downloads.State.DONE }) {
                        Btn(S.MyDownloads.t) { nav.go(Screen.Downloads) }
                    }
                    Btn(S.ChangeSubscription.t) {
                        Repo.signOut()
                        nav.reset(Screen.Login)
                    }
                }
            }
        }
    }
}
