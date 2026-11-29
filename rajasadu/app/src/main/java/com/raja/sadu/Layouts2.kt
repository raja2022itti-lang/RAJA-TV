package com.raja.sadu

import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.raja.sadu.Layouts.allTile
import com.raja.sadu.Layouts.empty
import com.raja.sadu.Layouts.hbox
import com.raja.sadu.Layouts.hscroll
import com.raja.sadu.Layouts.lp
import com.raja.sadu.Layouts.tile
import com.raja.sadu.Layouts.vbox
import com.raja.sadu.MainActivity.App

/** Matches, shared by the city layouts and the sports layouts. */
object MatchUi {
    fun timeText(m: Match): String = when {
        m.live -> "مباشر " + m.score
        m.done -> "انتهت " + m.score
        m.tbd -> "لم يُحدّد الموعد بعد"
        else -> Dates.riyadhDay(m.ko) + " – " + Dates.riyadhTime(m.ko)
    }

    fun logo(a: MainActivity, url: String, size: Int): ImageView = ImageView(a).apply {
        Logos.into(this, url)
        layoutParams = LinearLayout.LayoutParams(Ui.px(size), Ui.px(size))
    }

    /** A match card: home logo and name, the time (or score) and the competition, away name and logo. */
    fun card(a: MainActivity, m: Match, w: Int, h: Int, onFocus: ((Match) -> Unit)? = null): View {
        val card = hbox(a).apply {
            gravity = Gravity.CENTER_VERTICAL
            tag = "m:" + m.id
            contentDescription = m.home + " ضد " + m.away
            setPadding(Ui.px(20), Ui.px(8), Ui.px(20), Ui.px(8))
            setOnClickListener { a.openRajaTv() }
        }
        Ui.card(card)
        if (onFocus != null) {
            val base = card.onFocusChangeListener
            card.setOnFocusChangeListener { v, has -> base?.onFocusChange(v, has); if (has) onFocus(m) }
        }
        card.addView(logo(a, m.homeLogo, 52))
        card.addView(Ui.text(a, 30f, Ui.TEXT, bold = true).apply {
            text = m.home; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPaddingRelative(Ui.px(12), 0, Ui.px(8), 0)
        }, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
        val mid = vbox(a).apply { gravity = Gravity.CENTER }
        mid.addView(Ui.text(a, 30f, Ui.GOLD, bold = true).apply {
            text = if (m.live || m.done) m.score else if (m.tbd) "—" else Dates.riyadhTime(m.ko); gravity = Gravity.CENTER
        })
        mid.addView(Ui.text(a, 30f, Ui.TEXT_SOFT).apply { text = m.comp; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER })
        card.addView(mid, LinearLayout.LayoutParams(Ui.px((w * 0.34f).toInt()), Ui.WRAP))
        card.addView(Ui.text(a, 30f, Ui.TEXT, bold = true).apply {
            text = m.away; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.END; setPaddingRelative(Ui.px(8), 0, Ui.px(12), 0)
        }, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
        card.addView(logo(a, m.awayLogo, 52))
        card.layoutParams = lp(Ui.px(w), Ui.px(h))
        return card
    }

    /** «مباريات اليوم» row; nothing at all when there are no matches, so the apps keep the space. */
    fun todayRow(a: MainActivity, today: List<Match>, title: String = "مباريات اليوم"): View? {
        if (today.isEmpty()) return null
        val col = vbox(a)
        col.addView(Ui.section(a, "⚽ $title"))
        val r = hbox(a)
        today.take(8).forEachIndexed { i, m -> r.addView(card(a, m, 600, 116), lp(Ui.px(600), Ui.px(116), if (i == 0) 0 else Ui.px(24))) }
        col.addView(hscroll(a, r))
        return col
    }
}

/** «مباريات اليوم» as one dark pill bar with the label on the right (used by the later city layouts). */
fun matchBar(a: MainActivity, list: List<Match>, title: String = "مباريات اليوم"): View? {
    if (list.isEmpty()) return null
    val bar = hbox(a).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = Ui.box(Color.argb(0xB8, 0, 0, 0), 40f, Ui.CARD_LINE, 1.5f)
        setPadding(Ui.px(30), Ui.px(10), Ui.px(20), Ui.px(10))
    }
    bar.addView(Ui.text(a, 32f, Ui.TEXT, bold = true).apply { text = "⚽ $title" })
    val r = hbox(a)
    list.take(6).forEachIndexed { i, m ->
        val item = hbox(a).apply {
            gravity = Gravity.CENTER_VERTICAL; tag = "m:" + m.id; contentDescription = m.home + " ضد " + m.away
            setPadding(Ui.px(18), Ui.px(4), Ui.px(18), Ui.px(4))
            setOnClickListener { a.openRajaTv() }
        }
        Ui.card(item)
        item.addView(MatchUi.logo(a, m.homeLogo, 44))
        val mid = vbox(a).apply { gravity = Gravity.CENTER; setPadding(Ui.px(12), 0, Ui.px(12), 0) }
        mid.addView(Ui.text(a, 30f, Ui.TEXT, bold = true).apply { text = m.home + "  -  " + m.away; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; maxWidth = Ui.px(380) })
        mid.addView(Ui.text(a, 30f, Ui.GOLD, bold = true).apply { text = if (m.live || m.done) m.score else Dates.riyadhTime(m.ko) })
        item.addView(mid)
        item.addView(MatchUi.logo(a, m.awayLogo, 44))
        r.addView(item, lp(Ui.WRAP, Ui.px(96), if (i == 0) 0 else Ui.px(16)))
    }
    bar.addView(hscroll(a, r), LinearLayout.LayoutParams(0, Ui.WRAP, 1f).apply { marginStart = Ui.px(20) })
    return bar
}

