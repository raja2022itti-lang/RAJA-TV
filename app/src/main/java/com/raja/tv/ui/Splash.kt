package com.raja.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
                    val now = Panel.login(acc.user, acc.pass)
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
            error = e.message
        } catch (e: Exception) {
            error = "ما قدرنا نحمّل الاشتراك: ${e.message ?: "خطأ"}. تأكد من اتصال النت."
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("RAJA TV", style = txt(46, true, K.Accent))
            val e = error
            if (e == null) {
                CircularProgressIndicator(color = K.Accent)
                Text("جارٍ تحميل القنوات والأفلام…", style = txt(16, color = K.Text2))
            } else {
                Text(e, style = txt(16, color = K.Text2))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Btn("حاول مرة ثانية", primary = true) { attempt++ }
                    Btn("تغيير الاشتراك") {
                        Repo.signOut()
                        nav.reset(Screen.Login)
                    }
                }
            }
        }
    }
}
