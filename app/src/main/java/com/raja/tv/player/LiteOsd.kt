package com.raja.tv.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.data.Channel
import com.raja.tv.data.Guide
import com.raja.tv.data.Repo
import com.raja.tv.ui.BrandMark
import com.raja.tv.ui.K
import com.raja.tv.ui.Lang
import com.raja.tv.ui.Logo
import com.raja.tv.ui.txt
import java.text.SimpleDateFormat
import java.util.Date

/*
 * RAJA TV V3.0 (LITE) player bars, as in the approved design: a top bar (back, title, logo) and a bottom bar
 * (time line in gold and the remote's actions). They show when the remote is used and hide on their own while
 * watching (the player's own timers). Each action is the remote key that does it; nothing here takes focus,
 * so zapping, seeking and the OK-hold settings behave exactly as before.
 */
private fun l(ar: String, en: String) = if (Lang.en) en else ar
private val Shade = Color(0xE60B0D12)

private fun hms(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
}

@Composable
private fun TopBar(title: String, sub: String, badge: String?, logo: @Composable (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Shade, Color.Transparent)))
            .padding(horizontal = 48.dp, vertical = 26.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandMark(Modifier.size(54.dp))
        Column(Modifier.padding(start = 8.dp)) {
            Text(l("رجا", "RAJA"), style = txt(18, true, K.Gold))
            Text("RAJA TV", style = txt(13, true, K.Gold))
        }
        Spacer(Modifier.width(36.dp))
        if (logo != null) { logo(); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = txt(26, true), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (badge != null) {
                    Spacer(Modifier.width(12.dp))
                    Text(badge, style = txt(14, true, K.OnAccent), modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(K.Gold).padding(horizontal = 8.dp, vertical = 1.dp))
                }
            }
            if (sub.isNotBlank()) Text(sub, style = txt(16, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.width(2.dp).height(34.dp).background(K.Gold))
        Text("‹  " + l("عودة", "Back"), style = txt(19, true), modifier = Modifier.padding(start = 18.dp))
    }
}

/** The gold time line with its knob. */
@Composable
private fun Timeline(done: Float, ahead: Float, start: String, end: String) = androidx.compose.runtime.CompositionLocalProvider(
    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(start, style = txt(19, true), modifier = Modifier.width(112.dp), textAlign = TextAlign.Center)
        BoxWithConstraints(Modifier.weight(1f).height(20.dp), contentAlignment = Alignment.CenterStart) {
            val w = maxWidth
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x40FFFFFF)))
            if (ahead > 0f) Box(Modifier.fillMaxWidth(ahead.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x55FFFFFF)))
            Box(Modifier.fillMaxWidth(done.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(K.Gold))
            Box(
                Modifier.offset(x = (w * done.coerceIn(0f, 1f)) - 10.dp).size(20.dp).clip(CircleShape)
                    .background(Color(0xFFFFF4DC)).border(3.dp, K.Gold, CircleShape)
            )
        }
        Text(end, style = txt(19, true), modifier = Modifier.width(112.dp), textAlign = TextAlign.Center)
    }
}

/** Arabic bars read right to left (the video's own time line stays left to right). */
@Composable
private fun Dir(content: @Composable () -> Unit) = androidx.compose.runtime.CompositionLocalProvider(
    androidx.compose.ui.platform.LocalLayoutDirection provides Lang.direction, content = content
)

/** One action of the bottom bar: its icon line, its name and the remote key that does it. */
@Composable
private fun Action(icon: String, label: String, key: String, on: Boolean = false, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.height(86.dp).clip(shape)
            .background(if (on) Color(0x33E8B54A) else Color(0xCC1A1E28))
            .border(if (on) 2.dp else 1.dp, if (on) K.Gold else Color(0x22FFFFFF), shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(icon, style = txt(24, true, if (on) K.Gold else K.Text))
        Text(label, style = txt(16, true), maxLines = 1)
        Text(key, style = txt(12, color = K.Text3), maxLines = 1)
    }
}

@Composable
fun LiteVodOsd(title: String, position: Long, duration: Long, buffered: Long, playing: Boolean, hasList: Boolean, nextTitle: String?) = Dir {
    Column(Modifier.fillMaxSize()) {
        TopBar(title, nextTitle?.let { l("التالي: ", "Next: ") + it } ?: "", null, null)
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Shade, Color(0xF20B0D12))))
                .padding(start = 48.dp, end = 48.dp, top = 40.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Timeline(
                if (duration > 0) position.toFloat() / duration else 0f,
                if (duration > 0) buffered.toFloat() / duration else 0f,
                hms(position), if (duration > 0) hms(duration) else "--:--:--"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Action("⚙", l("جودة التشغيل", "Quality"), l("سهم فوق", "Up"), modifier = Modifier.weight(1.2f))
                Action("☰", if (hasList) l("الحلقات", "Episodes") else l("المزيد", "More"), if (hasList) l("سهم تحت", "Down") else l("ضغطة طويلة OK", "Hold OK"), modifier = Modifier.weight(1f))
                Action("⟳", l("تقدم 10 ثواني", "Forward 10s"), l("سهم يمين", "Right"), modifier = Modifier.weight(1.2f))
                Action("⟲", l("رجوع 10 ثواني", "Back 10s"), l("سهم يسار", "Left"), modifier = Modifier.weight(1.2f))
                Action(if (playing) "❚❚" else "▶", if (playing) l("إيقاف مؤقت", "Pause") else l("تشغيل", "Play"), "OK", on = true, modifier = Modifier.weight(1.2f))
                Action("CC", l("الترجمة", "Subtitles"), l("سهم فوق", "Up"), modifier = Modifier.weight(1f))
                Action("♪", l("الصوت", "Audio"), l("سهم فوق", "Up"), modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun LiteLiveOsd(ch: Channel, position: Int, total: Int) = Dir {
    val guide by Repo.guide.collectAsState()
    val now = System.currentTimeMillis()
    val (on, next) = remember(guide, ch, now / 60_000) { Guide.nowAndNext(Repo.programmes(ch), now) }
    val clock = remember { SimpleDateFormat("HH:mm", Lang.locale) }
    Column(Modifier.fillMaxSize()) {
        TopBar(
            ch.name,
            l("مباشر", "Live") + (on?.let { " · " + it.title } ?: ""),
            null
        ) { Logo(ch.logo, 54.dp, ch.name) }
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Shade, Color(0xF20B0D12))))
                .padding(start = 48.dp, end = 48.dp, top = 40.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xCC1A1E28)).padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(K.Live))
                    Spacer(Modifier.width(8.dp))
                    Text(l("مباشر", "Live"), style = txt(17, true))
                }
                Spacer(Modifier.width(16.dp))
                Text("${ch.num}  ·  $position / $total", style = txt(16, color = K.Text2))
                Spacer(Modifier.weight(1f))
                if (next != null) Text(l("التالي ", "Next ") + clock.format(Date(next.start)) + "  " + next.title, style = txt(16, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (on != null) {
                val span = (on.end - on.start).coerceAtLeast(1L)
                Timeline(((now - on.start).toFloat() / span), 0f, clock.format(Date(on.start)), clock.format(Date(on.end)))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Action("⚙", l("جودة البث", "Quality"), l("زر القائمة", "Menu"), modifier = Modifier.weight(1.2f))
                Action("☰", l("القنوات", "Channels"), l("OK أو يسار", "OK or Left"), on = true, modifier = Modifier.weight(1.2f))
                Action("▲", l("القناة التالية", "Next channel"), l("سهم تحت", "Down"), modifier = Modifier.weight(1.2f))
                Action("▼", l("القناة السابقة", "Prev channel"), l("سهم فوق", "Up"), modifier = Modifier.weight(1.2f))
                Action("CC", l("الترجمة والصوت", "Subtitles, audio"), l("ضغطة طويلة OK", "Hold OK"), modifier = Modifier.weight(1.3f))
                Action("i", l("معلومات", "Info"), l("سهم يمين", "Right"), modifier = Modifier.weight(1f))
            }
        }
    }
}
