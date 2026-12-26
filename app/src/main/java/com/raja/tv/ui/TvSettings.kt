@file:OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)

package com.raja.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.raja.tv.R
import com.raja.tv.data.*
import com.raja.tv.player.LivePlay
import com.raja.tv.player.VodItem
import com.raja.tv.player.VodPlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.raja.tv.BuildConfig
import java.text.DateFormat
import java.util.Date

private class SetPart(val id: String, val label: String, val icon: Int)

/** The settings: the list of parts on one side, the one selected on the other. */
@Composable
fun TvSettings() {
    val parts = listOf(
        SetPart("users", S.Users.t, R.drawable.ic_account), SetPart("account", S.Account.t, R.drawable.ic_star),
        SetPart("lang", S.LanguageLabel.t, R.drawable.ic_grid), SetPart("motion", S.MotionLabel.t, R.drawable.ic_eye),
        SetPart("play", S.PlaybackLabel.t, R.drawable.ic_play), SetPart("matches", S.PlaybackMatches.t, R.drawable.ic_clock),
        *(if (com.raja.tv.player.Mine.on) arrayOf(SetPart("stream", "التحكم بالبث", R.drawable.ic_tv)) else emptyArray()),
        SetPart("content", S.ContentLabel.t, R.drawable.ic_refresh), SetPart("about", S.AboutLabel.t, R.drawable.ic_download)
    )
    val update by Updater.available.collectAsState()
    var at by remember { mutableStateOf(if (Updater.available.value != null) "about" else "users") }
    val here = remember { FocusRequester() }
    LaunchedEffect(Unit) { settle(here) }
    Row(Modifier.fillMaxSize().padding(top = BAR + 14.dp, start = SIDE, end = SIDE), horizontalArrangement = Arrangement.spacedBy(36.dp)) {
        Column(Modifier.width(268.dp).focusProperties { enter = { here } }.focusGroup(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            parts.forEach { p ->
                Line(p.label, p.icon, p.id == at, if (p.id == at) Modifier.focusRequester(here) else Modifier, { at = p.id }, if (p.id == "about" && update != null) S.NewVersion.t else null) {}
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (at) {
                "users" -> UsersPart()
                "account" -> AccountPart()
                "lang" -> {
                    Pick("العربية", !Lang.en) { Lang.set("ar") }
                    Pick("English", Lang.en) { Lang.set("en") }
                }
                "motion" -> {
                    Pick(S.MotionFull.t, Ui.motion == Motion.FULL) { Ui.chooseMotion(Motion.FULL) }
                    Pick(S.MotionReduced.t, Ui.motion == Motion.REDUCED) { Ui.chooseMotion(Motion.REDUCED) }
                    Pick(S.MotionOff.t, Ui.motion == Motion.OFF) { Ui.chooseMotion(Motion.OFF) }
                }
                "play" -> {
                    Switch(S.OpenLast.t, Repo.store.openLastChannel) { Repo.store.openLastChannel = it }
                    Switch(S.ExternalPlayerOn.t, Repo.store.externalPlayer) { Repo.store.externalPlayer = it }
                }
                "matches" -> MatchesPart()
                "stream" -> StreamPart()
                "content" -> ContentPart()
                else -> AboutPart()
            }
        }
    }
}

/** One line of a list: a part of the settings, or something to press. */
@Composable
private fun Line(label: String, icon: Int?, open: Boolean, modifier: Modifier = Modifier, onFocus: () -> Unit = {}, end: String? = null, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val ink = if (focused) K.OnAccent else if (open) K.Text else K.Text2
    Row(
        modifier.fillMaxWidth().heightIn(min = 46.dp).clip(CARD).background(if (focused) K.Accent else if (open) K.Surface2 else Color.Transparent)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            AppIcon(icon, ink, 20.dp)
            Spacer(Modifier.width(12.dp))
        }
        Text(label, style = txt(16, open || focused, ink), modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (end != null) Text(end, style = txt(13, true, if (focused) K.OnAccent else K.Accent), maxLines = 1)
    }
}

/** One of a few choices: the one chosen carries a tick. */
@Composable
private fun Pick(label: String, on: Boolean, onClick: () -> Unit) = Line(label, null, on, end = if (on) "✓" else null, onClick = onClick)

@Composable
private fun Switch(label: String, start: Boolean, onChange: (Boolean) -> Unit) {
    var on by remember { mutableStateOf(start) }
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 46.dp).clip(CARD).background(if (focused) K.Accent else Color.Transparent).onFocusChanged { focused = it.isFocused }
            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {
                on = !on
                onChange(on)
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = txt(16, focused, if (focused) K.OnAccent else K.Text), modifier = Modifier.weight(1f))
        Spacer(Modifier.width(14.dp))
        val track = if (focused) K.OnAccent else if (on) K.Accent else K.Surface2
        Box(Modifier.size(width = 44.dp, height = 24.dp).clip(androidx.compose.foundation.shape.CircleShape).background(track), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.padding(4.dp).size(16.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (focused) (if (on) K.Accent else K.Text3) else if (on) K.OnAccent else K.Text3))
        }
    }
}

@Composable
private fun Say(text: String?, color: Color = K.Accent) {
    if (text != null) Text(text, style = txt(15, true, color), modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
}

/** The users kept on this TV: go to one, delete one (two presses), or add one. */
@Composable
private fun UsersPart() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val account = remember { Repo.store.account }
    var saved by remember { mutableStateOf(Repo.store.accounts) }
    var deleting by remember { mutableStateOf<Account?>(null) }
    var switching by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    saved.forEach { a ->
        val current = account != null && Store.sameUser(a, account)
        val sure = deleting?.let { Store.sameUser(it, a) } == true
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) {
                Line(if (a.kind == Account.M3U) "M3U" else a.user, R.drawable.ic_account, current, end = if (current) S.CurrentUser.t else null) {
                    if (!current && !switching) {
                        switching = true
                        note = null
                        scope.launch {
                            try {
                                signInWith(a)
                                nav.reset(Screen.Splash)
                            } catch (e: Exception) {
                                note = signInError(e)
                            } finally {
                                switching = false
                            }
                        }
                    }
                }
            }
            TvBtn(if (sure) S.ConfirmDelete.t else S.DeleteUser.t, small = true) {
                if (sure) {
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
    if (switching) Say(S.SigningIn.t)
    Say(note, K.Text)
    Row(Modifier.padding(top = 8.dp)) { TvBtn(S.AddUser.t.removePrefix("+ "), main = true) { nav.go(Screen.AddUser) } }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(Modifier.padding(horizontal = 14.dp, vertical = 5.dp)) {
        Text(label, style = txt(16, color = K.Text3), modifier = Modifier.width(150.dp))
        Text(value, style = txt(16, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AccountPart() {
    val account = remember { Repo.store.account }
    val catalog by Repo.catalog.collectAsState()
    val guide by Repo.guide.collectAsState()
    val info by produceState<AccountInfo?>(null) { value = Repo.accountInfo() }
    val date = remember(Lang.code) { DateFormat.getDateInstance(DateFormat.LONG, Lang.locale) }
    if (account?.isXtream == true) {
        if (account.panel) Fact(S.SignInWith.t, S.RajaAccount.t) else Fact(S.Server.t, account.server)
        Fact(S.User.t, account.user)
        val i = info
        if (i != null) {
            Fact(S.Status.t, if (i.status.equals("Active", true)) S.Active.t else i.status ?: "—")
            Fact(S.Expires.t, i.expires?.let { date.format(Date(it)) } ?: S.NoExpiry.t)
            Fact(S.Connections.t, S.ConnectionsOf.f(i.activeCons ?: 0, i.maxCons ?: "—"))
        } else Fact(S.Status.t, "…")
    }
    Fact(S.Channels.t, "${catalog.channels.size}")
    Fact(S.Movies.t, "${catalog.movies.size}")
    Fact(S.Series.t, "${catalog.shows.size}")
    Fact(S.Guide.t, if (guide.isEmpty()) S.NoGuide.t else S.GuideCount.f(guide.size))
}

/** The owner's own controls of the stream (only in «RAJA TV خاص»); a change counts from the next channel opened. */
@Composable
private fun StreamPart() {
    val m = com.raja.tv.player.Mine
    var start by remember { mutableIntStateOf(m.startSec) }
    var backup by remember { mutableStateOf(m.backup) }
    val others = remember { Repo.store.accounts.filter { it.kind != Account.M3U && it.user != Repo.store.account?.user }.map { it.user } }
    Line("التخزين قبل التشغيل", R.drawable.ic_clock, false, end = "$start ثانية") {
        start = listOf(2, 5, 8, 12, 20, 30).let { l -> l[(l.indexOf(start) + 1) % l.size] }
        m.startSec = start
    }
    Text("كل ما زاد قلّ التقطيع، وتأخرت القناة في الفتح وعن المباشر.", style = txt(13, color = K.Text3), modifier = Modifier.padding(horizontal = 14.dp))
    Switch("البث على دفعات (HLS)، جرّبه إذا استمر التقطيع", m.pieces) { m.pieces = it }
    Switch("معلومات البث على الشاشة", m.info) { m.info = it }
    Switch("معاينة القناة وأنت تتنقل، وإيقافها يخفف على السيرفر", m.preview) { m.preview = it }
    Line("الاشتراك الاحتياطي", R.drawable.ic_account, false, end = backup.ifBlank { "بدون" }) {
        val l = listOf("") + others
        backup = l[(l.indexOf(backup) + 1) % l.size]
        m.backup = backup
    }
    Text(
        if (others.isEmpty()) "أضف اشتراكك الثاني من «المستخدمون»، وارجع اختره هنا." else "إذا قطّعت القناة 3 مرات في دقيقتين، أو وقفت 12 ثانية، ننتقل لنفس القناة فيه.",
        style = txt(13, color = K.Text3), modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun MatchesPart() {
    var clock by remember { mutableStateOf(Repo.store.scoreClock) }
    var wait by remember { mutableIntStateOf(Repo.store.clockDelay) }
    Switch(S.ScoreClockOn.t, clock) {
        clock = it
        Repo.store.scoreClock = it
    }
    if (clock) {
        Switch(S.GoalAnimOn.t, Repo.store.goalAnim) { Repo.store.goalAnim = it }
        // Each press: the next delay (0 → 120 s), used only when the channel's clock cannot be read.
        Line(S.ClockDelay.f(wait), null, false) {
            wait = listOf(0, 15, 30, 45, 60, 90, 120).let { l -> l[(l.indexOf(wait) + 1) % l.size] }
            Repo.store.clockDelay = wait
        }
    }
    // The test channel is not offered to customers; where it was turned on, it can be turned off.
    if (remember { Repo.store.clockTest }) Switch(S.ClockTestOn.t, true) { Repo.store.clockTest = it }
}

@Composable
private fun ContentPart() {
    val scope = rememberCoroutineScope()
    val refreshing by Repo.refreshing.collectAsState()
    var note by remember { mutableStateOf<String?>(null) }
    var clearing by remember { mutableStateOf(false) }
    Line(if (refreshing) S.Refreshing.t else S.RefreshContent.t, R.drawable.ic_refresh, false) {
        if (!refreshing) scope.launch {
            note = try {
                Repo.refresh()
                S.RefreshDone.t
            } catch (e: Exception) {
                S.RefreshFailed.f(Redact.of(e).ifBlank { S.Error.t })
            }
        }
    }
    Line(S.RefreshGuide.t, R.drawable.ic_guide, false) {
        scope.launch {
            note = try {
                Repo.refreshGuide(0)
                S.GuideDone.t
            } catch (e: Exception) {
                S.GuideFailed.f(Redact.of(e).ifBlank { S.Error.t })
            }
        }
    }
    // Two presses, so it is not cleared by mistake.
    Line(if (clearing) S.ClearHistoryConfirm.t else S.ClearHistory.t, R.drawable.ic_clock, false) {
        if (clearing) {
            Repo.clearHistory()
            clearing = false
            note = S.HistoryCleared.t
        } else clearing = true
    }
    Switch(S.ShowAdult.t, Repo.store.showAdult) { Repo.store.showAdult = it }
    Say(note)
}

@Composable
private fun AboutPart() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val update by Updater.available.collectAsState()
    val progress by Updater.progress.collectAsState()
    var note by remember { mutableStateOf<String?>(null) }
    val v = update
    val p = progress
    Fact(S.VersionLabel.t.replace(" %s", ""), BuildConfig.VERSION_NAME)
    Line(if (p != null) S.Downloading.f(p) else if (v != null) S.NewVersion.t else S.CheckUpdate.t, R.drawable.ic_download, false, end = v?.name) {
        if (p == null) scope.launch {
            note = try {
                val found = if (v == null) Updater.check(force = true) else v
                when {
                    found == null -> S.UpToDate.t
                    v == null -> null
                    Updater.install(context, found) == Updater.Result.NEEDS_PERMISSION -> S.UpdateAllow.t
                    else -> null
                }
            } catch (e: Exception) {
                S.UpdateFailed.f(Redact.of(e).ifBlank { S.Error.t })
            }
        }
    }
    Say(note)
    if (v != null) notesOf(v).takeIf { it.isNotEmpty() }?.let { notes ->
        Text(S.WhatsNew.t, style = txt(15, true), modifier = Modifier.padding(horizontal = 14.dp))
        notes.forEach { Text(it, style = txt(15, color = K.Text2), modifier = Modifier.padding(horizontal = 14.dp)) }
    }
    Text(S.Disclaimer.t, style = txt(13, color = K.Text3), modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
}
