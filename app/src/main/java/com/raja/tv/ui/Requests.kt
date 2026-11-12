package com.raja.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.data.Panel
import com.raja.tv.data.Repo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun statusText(status: String) = when (status) {
    "sent" -> S.ReqSent.t
    "available" -> S.ReqAvailable.t
    "rejected" -> S.ReqRejected.t
    else -> S.ReqNew.t
}

private fun statusColor(status: String) = when (status) {
    "available" -> Color(0xFF3DDC84)
    "rejected" -> Color(0xFFFF6B6B)
    else -> K.Accent
}

/** The customer asks for a film or series the subscription lacks; the provider is told through RAJA Panel. */
@Composable
fun RequestScreen(kind: String, title: String) {
    var type by remember { mutableStateOf(if (kind == "series") "series" else "movie") }
    var name by remember { mutableStateOf(title) }
    var year by remember { mutableStateOf("") }
    var seasons by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf("subtitled") }
    var picked by remember { mutableStateOf<Panel.Found?>(null) }
    var found by remember { mutableStateOf<List<Panel.Found>>(emptyList()) }
    // IMDb suggestions once the typing rests; a picked one fills the year, the type and the picture.
    LaunchedEffect(name) {
        if (picked != null && picked?.title == name) return@LaunchedEffect
        picked = null
        delay(700)
        found = if (name.trim().length >= 2) runCatching { Panel.lookup(name) }.getOrDefault(emptyList()) else emptyList()
    }
    var note by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var mine by remember { mutableStateOf<List<Panel.Ask>?>(null) }
    val scope = rememberCoroutineScope()
    val box = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(5) {
            delay(120)
            runCatching { box.requestFocus() }
        }
    }
    LaunchedEffect(Unit) { mine = runCatching { Panel.requests() }.getOrDefault(emptyList()) }

    fun send() {
        if (sending || name.isBlank()) return
        sending = true
        note = null
        scope.launch {
            note = try {
                val (_, again) = Panel.request(name, type, year, if (type == "series") seasons else "", lang, picked?.poster.orEmpty())
                name = ""
                picked = null
                found = emptyList()
                year = ""
                seasons = ""
                mine = runCatching { Panel.requests() }.getOrNull() ?: mine
                if (again) S.RequestAgain.t else S.RequestSent.t
            } catch (e: Exception) {
                com.raja.tv.data.Redact.of(e).ifBlank { S.Error.t }
            }
            sending = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(S.RequestTitle.t)
        AccentLine()
        Row(
            Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(S.RequestHint.t, style = txt(16, color = K.Text2))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Btn(S.RequestKindMovie.t, primary = type == "movie") { type = "movie" }
                    Btn(S.RequestKindShow.t, primary = type == "series") { type = "series" }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 100) name = it },
                    label = { Text(S.RequestName.t) },
                    singleLine = true,
                    colors = fieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(box)
                )
                picked?.let { p -> Text(S.RequestPicked.f(p.title + if (p.year.isNotBlank()) " (${p.year})" else ""), style = txt(14, true, K.Accent)) }
                if (found.isNotEmpty() && picked == null) {
                    Text(S.RequestPick.t, style = txt(14, color = K.Text2))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(found, key = { it.id }) { f ->
                            TitleCard(f.title + if (f.year.isNotBlank()) " (${f.year})" else "", f.poster, 86.dp) {
                                picked = f
                                name = f.title
                                year = f.year
                                type = f.kind
                                found = emptyList()
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = year,
                        onValueChange = { v -> year = v.filter { it.isDigit() }.take(4) },
                        label = { Text(S.RequestYear.t) },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        colors = fieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    if (type == "series") OutlinedTextField(
                        value = seasons,
                        onValueChange = { v -> seasons = v.take(20) },
                        label = { Text(S.RequestSeasons.t) },
                        singleLine = true,
                        colors = fieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Btn(S.RequestSubtitled.t, primary = lang == "subtitled") { lang = "subtitled" }
                    Btn(S.RequestDubbed.t, primary = lang == "dubbed") { lang = "dubbed" }
                }
                Btn(if (sending) S.Loading.t else S.RequestSend.t, primary = true) { send() }
                note?.let { Text(it, style = txt(16, true, K.Accent)) }
            }
            Column(
                Modifier
                    .width(420.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(S.MyRequests.t, style = txt(18, true))
                val list = mine
                when {
                    list == null -> Text(S.Loading.t, style = txt(15, color = K.Text2))
                    list.isEmpty() -> Text(S.NoRequests.t, style = txt(15, color = K.Text2))
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(list, key = { it.id }) { r ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF111112))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (r.poster.isNotBlank()) {
                                    Picture(r.poster, Modifier.width(34.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(4.dp)))
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        (if (r.kind == "series") "📺  " else "🎬  ") + r.title,
                                        style = txt(15),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (r.status == "rejected" && r.reason.isNotBlank()) {
                                        Text(r.reason, style = txt(12, color = statusColor(r.status)), maxLines = 2)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(statusText(r.status), style = txt(13, true, statusColor(r.status)))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * On the home screen: a film or series the customer asked for has arrived. One press marks it seen
 * and opens it in the search ([onOpen]).
 */
@Composable
fun RequestReadyStrip(onOpen: (Panel.Ask) -> Unit) {
    // Available ones open in the search; a turned-down one opens the request screen to ask again.
    if (Repo.store.account?.panel != true) return
    var ready by remember { mutableStateOf<List<Panel.Ask>>(emptyList()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        ready = runCatching { Panel.requests().filter { (it.status == "available" || it.status == "rejected") && !it.seen } }
            .getOrDefault(emptyList())
            .sortedBy { if (it.status == "available") 0 else 1 }
    }
    val first = ready.firstOrNull() ?: return
    val ok = first.status == "available"
    val group = ready.filter { (it.status == "available") == ok }
    val label = first.title + if (group.size > 1) " +${group.size - 1}" else ""
    Text(
        if (ok) S.RequestReady.f(label) else S.RequestTurnedDown.f(label, first.reason.ifBlank { S.ReqRejected.t }),
        style = txt(17, true, K.OnAccent),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .tvClick(RoundedCornerShape(14.dp), lift = false) {
                val ids = group.map { it.id }
                ready = ready - group.toSet()
                scope.launch { runCatching { Panel.requests(ids) } }
                onOpen(first)
            }
            .background(if (ok) Color(0xFF3DDC84) else Color(0xFFE5484D))
            .padding(vertical = 10.dp, horizontal = 16.dp)
    )
}
