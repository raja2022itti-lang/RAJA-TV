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

/** The city layouts that are new or differ from the first 11. */
object City {

    fun bar(a: MainActivity, block: View, today: List<Match>): View {
        val col = vbox(a)
        col.addView(block)
        matchBar(a, today)?.let { col.addView(it, lp(Ui.MATCH, Ui.WRAP, 0, Ui.px(18))) }
        return col
    }

    /** A content banner: the featured app's picture, its name and «شاهد الآن». OK opens the app. */
    fun hero(a: MainActivity, app: App?, w: Int, h: Int, sub: String = ""): View {
        val card = FrameLayout(a).apply { tag = "hero:" + (app?.pkg ?: ""); contentDescription = app?.label ?: "" }
        Ui.card(card)
        if (app == null) return card
        val row = hbox(a).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(Ui.px(36), Ui.px(24), Ui.px(24), Ui.px(24)) }
        val texts = vbox(a)
        texts.addView(Ui.text(a, 56f, Ui.TEXT, bold = true).apply { text = app.label; maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
        texts.addView(Ui.text(a, 30f, Ui.TEXT_SOFT).apply { text = sub.ifEmpty { "افتح " + app.label + " وكمّل مشاهدتك" }; maxLines = 2 })
        texts.addView(Ui.text(a, 30f, Ui.TEXT, bold = true).apply {
            text = "▶  شاهد الآن"; background = Ui.box(Color.argb(0x88, 0, 0, 0), 30f, Ui.GOLD, 2f)
            setPadding(Ui.px(26), Ui.px(8), Ui.px(26), Ui.px(8))
        }, lp(Ui.WRAP, Ui.WRAP, 0, Ui.px(18)))
        row.addView(texts, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
        row.addView(ImageView(a).apply { setImageDrawable(app.banner ?: app.icon); scaleType = ImageView.ScaleType.FIT_CENTER },
            lp(Ui.px((w * 0.42f).toInt()), Ui.px(h - 60)))
        card.addView(row, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        card.setOnClickListener { a.press(app) }
        card.layoutParams = lp(Ui.px(w), Ui.px(h))
        return card
    }

    private fun side(a: MainActivity, right: View, w: Int): View = hbox(a).apply {
        addView(right, lp(Ui.px(w), Ui.WRAP))
        addView(View(a), LinearLayout.LayoutParams(0, 1, 1f))
    }

    // 01 Taif: banner on the right, one row of apps, today's match cards.
    fun taif(a: MainActivity, apps: List<App>, today: List<Match>): View {
        val col = vbox(a)
        col.addView(side(a, hero(a, Layouts.featuredApp(apps), 980, 330), 980), lp(Ui.MATCH, Ui.WRAP, 0, Ui.px(16)))
        col.addView(Layouts.row(a, apps, 8, 270, 120, null).apply { setPadding(0, 0, 0, 0) })
        MatchUi.todayRow(a, today)?.let { col.addView(it) }
        return col
    }

    // 02 Diriyah: the landmark through the arch on the left (drawn by the look), a 3×2 grid on the right.
    fun diriyah(a: MainActivity, apps: List<App>, today: List<Match>): View {
        val col = vbox(a)
        col.addView(side(a, grid(a, apps, 3, 2, 300, 140), 1000), lp(Ui.MATCH, Ui.WRAP, 0, Ui.px(30)))
        MatchUi.todayRow(a, today)?.let { col.addView(it) }
        return col
    }

    // 03 Abha: a wide banner on the right, slanted cards on two rows.
    fun abha(a: MainActivity, apps: List<App>, today: List<Match>): View {
        val col = vbox(a)
        val rest = apps.drop(1)
        col.addView(side(a, hero(a, Layouts.featuredApp(apps), 1000, 300), 1000), lp(Ui.MATCH, Ui.WRAP, 0, Ui.px(14)))
        col.addView(grid(a, rest.ifEmpty { apps }, 4, 2, 380, 104, skew = true))
        MatchUi.todayRow(a, today)?.let { col.addView(it) }
        return col
    }

    // 04 Riyadh: side rail on the right, a banner with three posters, favourite apps, a match bar.
    fun riyadh(a: MainActivity, apps: List<App>, today: List<Match>): View {
        val wrap = hbox(a)
        val rail = vbox(a).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            background = Ui.box(Color.argb(0xB0, 0, 0, 0), 40f, Ui.CARD_LINE, 1.5f)
            setPadding(Ui.px(8), Ui.px(14), Ui.px(8), Ui.px(14))
        }
        val items = listOf(Triple(R.drawable.ic_search, "بحث", { a.openAllApps() }),
            Triple(R.drawable.ic_grid, "التطبيقات", { a.openAllApps() }),
            Triple(R.drawable.ic_hdmi, "مباشر", { a.openRajaTv() }),
            Triple(R.drawable.ic_settings, "الإعدادات", { a.startActivity(android.content.Intent(a, SettingsActivity::class.java)) }))
        for ((icon, name, act) in items) {
            val b = vbox(a).apply {
                gravity = Gravity.CENTER; contentDescription = "rail:$name"; tag = "rail:$name"
                setPadding(Ui.px(8), Ui.px(10), Ui.px(8), Ui.px(10))
                setOnClickListener { act() }
            }
            Ui.card(b)
            b.addView(Ui.icon(a, icon, 40))
            b.addView(Ui.text(a, 26f, Ui.TEXT).apply { text = name; gravity = Gravity.CENTER })
            rail.addView(b, lp(Ui.px(120), Ui.px(100), 0, Ui.px(8)))
        }
        wrap.addView(rail)
        val col = vbox(a)
        val top = hbox(a)
        val star = Layouts.featuredApp(apps)
        top.addView(hero(a, star, 640, 300))
        apps.filter { it.pkg != star?.pkg }.take(3).forEach { app ->
            top.addView(tile(a, app, withName = true), lp(Ui.px(230), Ui.px(300), Ui.px(20)))
        }
        col.addView(top, lp(Ui.WRAP, Ui.WRAP, 0, Ui.px(10)))
        col.addView(Layouts.row(a, apps, 7, 240, 110, "تطبيقاتك المفضلة"))
        matchBar(a, today)?.let { col.addView(it, lp(Ui.MATCH, Ui.WRAP, 0, Ui.px(10))) }
        wrap.addView(col, LinearLayout.LayoutParams(0, Ui.WRAP, 1f).apply { marginStart = Ui.px(24) })
        return wrap
    }

    // 05 Madinah: a grid in the middle, tomorrow's top matches.
    fun madinah(a: MainActivity, apps: List<App>, tomorrow: List<Match>): View {
        val col = vbox(a).apply { gravity = Gravity.CENTER_HORIZONTAL }
        col.addView(grid(a, apps, 4, 2, 380, 110), lp(Ui.WRAP, Ui.WRAP, 0, Ui.px(120)))
        matchBar(a, tomorrow, "أبرز مباريات الغد")?.let { col.addView(it, lp(Ui.MATCH, Ui.WRAP, 0, Ui.px(16))) }
        return col
    }

    // 06 Al-Ahsa: recommended apps, then the sports row starting with today's matches.
    fun ahsa(a: MainActivity, apps: List<App>, today: List<Match>): View {
        val col = vbox(a)
        col.addView(View(a), lp(1, Ui.px(120)))
        col.addView(Layouts.row(a, apps, 8, 280, 120, "التطبيقات الموصى بها"))
        col.addView(Ui.section(a, "الرياضة"))
        val r = hbox(a)
        val m = vbox(a).apply {
            gravity = Gravity.CENTER; tag = "nav:today"; contentDescription = "مباريات اليوم"
            setOnClickListener { a.openRajaTv() }
        }
        Ui.card(m)
        m.addView(Ui.text(a, 32f, Ui.TEXT, bold = true).apply { text = "⚽ مباريات اليوم" })
        m.addView(Ui.text(a, 28f, Ui.GOLD, bold = true).apply { text = Ui.ar(today.size) + " مباراة" })
        r.addView(m, lp(Ui.px(330), Ui.px(110)))
        apps.filter { Layouts.category(a, it.pkg) == 4 }.forEach { app -> r.addView(tile(a, app), lp(Ui.px(280), Ui.px(110), Ui.px(22))) }
        col.addView(hscroll(a, r))
        return col
    }

    // 10 Tabuk: welcome, a row of apps, matches, and the sections bar at the bottom.
    fun tabuk(a: MainActivity, apps: List<App>, today: List<Match>): View {
        val col = vbox(a)
        col.addView(welcomeRow(a, apps))
        matchBar(a, today)?.let { col.addView(it, lp(Ui.MATCH, Ui.WRAP, 0, Ui.px(8))) }
        col.addView(a.makeNavBar(true), lp(Ui.MATCH, Ui.WRAP, 0, Ui.px(22)))
        return col
    }

    // 11 Al-Baha: the look's name on the right, apps on an arc.
    fun baha(a: MainActivity, apps: List<App>, today: List<Match>): View {
        val col = vbox(a)
        col.addView(vbox(a).apply {
            addView(Ui.text(a, 64f, Ui.TEXT, bold = true).apply { text = Ui.theme.city })
            addView(Ui.text(a, 32f, Ui.TEXT_SOFT).apply { text = Ui.theme.sub })
        })
        col.addView(if (apps.isEmpty()) empty(a, "ما فيه تطبيقات مثبتة") else Layouts.StageRow(a, apps, arc = true))
        matchBar(a, today)?.let { col.addView(it, lp(Ui.MATCH, Ui.WRAP, 0, Ui.px(8))) }
        return col
    }

    fun strip(a: MainActivity, block: View, today: List<Match>): View {
        val col = vbox(a)
        col.addView(block)
        MatchUi.todayRow(a, today)?.let { col.addView(it) }
        return col
    }

    /** A grid of [cols]×[rows]; the last cell is «كل التطبيقات» when there are more apps than cells. */
    fun grid(a: MainActivity, apps: List<App>, cols: Int, rows: Int, w: Int, h: Int, skew: Boolean = false): View {
        val col = vbox(a).apply { setPadding(Ui.px(14), Ui.px(30), Ui.px(14), Ui.px(10)) }
        val cells = ArrayList<View>()
        val max = cols * rows
        val take = if (apps.size >= max) max - 1 else apps.size
        for (app in apps.take(take)) cells.add(tile(a, app).apply { if (skew) rotationY = -8f })
        cells.add(allTile(a))
        for (r in 0 until rows) {
            val row = hbox(a)
            for (k in 0 until cols) {
                val v = cells.getOrNull(r * cols + k) ?: break
                row.addView(v, lp(Ui.px(w), Ui.px(h), if (k == 0) 0 else Ui.px(24)))
            }
            if (row.childCount > 0) col.addView(row, lp(Ui.WRAP, Ui.WRAP, if (skew) Ui.px(r * 40) else 0, if (r == 0) 0 else Ui.px(22)))
        }
        return col
    }

    /** Al-Ahsa: recommended apps, then the sports apps. */
    fun twoRows(a: MainActivity, apps: List<App>): View {
        val col = vbox(a)
        col.addView(Layouts.row(a, apps, 8, 300, 130, "التطبيقات الموصى بها"))
        val sports = apps.filter { Layouts.category(a, it.pkg) == 4 }
        if (sports.isNotEmpty()) {
            col.addView(Ui.section(a, "الرياضة"))
            val r = hbox(a)
            sports.forEachIndexed { i, app -> r.addView(tile(a, app), lp(Ui.px(300), Ui.px(120), if (i == 0) 0 else Ui.px(24))) }
            col.addView(hscroll(a, r))
        }
        return col
    }

    /** Tabuk: a welcome on the right and the row of apps. */
    fun welcomeRow(a: MainActivity, apps: List<App>): View {
        val col = vbox(a)
        col.addView(vbox(a).apply {
            gravity = Gravity.START
            setPadding(0, Ui.px(10), 0, Ui.px(6))
            addView(Ui.text(a, 34f, Ui.TEXT).apply { text = "مرحبًا بك في" })
            addView(Ui.text(a, 56f, Ui.GOLD).apply { text = "RAJA OS"; typeface = Ui.latin(a) })
            addView(Ui.text(a, 30f, Ui.TEXT_SOFT).apply { text = "تجربة تلفاز ذكية.. على طريقتك" })
        })
        col.addView(Layouts.row(a, apps, 10, 300, 150, null))
        return col
    }

    /** Taif's rose: the chosen app in the heart, its neighbours as petals. Left/right turn the rose. */
    fun petals(a: MainActivity, apps: List<App>): View =
        if (apps.isEmpty()) empty(a, "ما فيه تطبيقات مثبتة") else PetalView(a, apps)

    class PetalView(private val a: MainActivity, private val apps: List<App>) : FrameLayout(a) {
        private var idx = apps.indexOfFirst { it.pkg == "com.raja.tv" }.coerceAtLeast(0)
        private val center = FrameLayout(a)
        private val centerImg = ImageView(a)
        private val petals = Array(4) { FrameLayout(a) }
        private val petalImg = Array(4) { ImageView(a) }
        private val name = Ui.text(a, 40f, Ui.TEXT, bold = true)
        private val petalColors = intArrayOf(0xE6B0306A.toInt(), 0xE6304AA8.toInt(), 0xE6D0508A.toInt(), 0xE62C3A8C.toInt())

        init {
            isFocusable = true
            isFocusableInTouchMode = true
            tag = "nav:petals"
            clipChildren = false
            val pw = Ui.px(320); val ph = Ui.px(200); val cs = Ui.px(270)
            val cx = Ui.px(860); val cy = Ui.px(300)
            // right, left, top, bottom
            val pos = arrayOf(intArrayOf(cx + cs / 2 - Ui.px(20), cy - ph / 2), intArrayOf(cx - cs / 2 - pw + Ui.px(20), cy - ph / 2),
                intArrayOf(cx - pw / 2, cy - cs / 2 - ph + Ui.px(20)), intArrayOf(cx - pw / 2, cy + cs / 2 - Ui.px(20)))
            for (k in 0 until 4) {
                val p = petals[k]
                p.background = GradientDrawable().apply {
                    setColor(petalColors[k])
                    val big = 160f * Ui.s; val sm = 40f * Ui.s
                    cornerRadii = when (k) {
                        0 -> floatArrayOf(sm, sm, big, big, big, big, sm, sm)
                        1 -> floatArrayOf(big, big, sm, sm, sm, sm, big, big)
                        2 -> floatArrayOf(big, big, big, big, sm, sm, sm, sm)
                        else -> floatArrayOf(sm, sm, sm, sm, big, big, big, big)
                    }
                }
                petalImg[k].scaleType = ImageView.ScaleType.FIT_CENTER
                p.addView(petalImg[k], LayoutParams(Ui.px(170), Ui.px(110), Gravity.CENTER))
                addView(p, LayoutParams(pw, ph).apply { leftMargin = pos[k][0]; topMargin = pos[k][1] })
            }
            centerImg.scaleType = ImageView.ScaleType.FIT_CENTER
            center.addView(centerImg, LayoutParams(Ui.px(170), Ui.px(150), Gravity.CENTER))
            addView(center, LayoutParams(cs, cs).apply { leftMargin = cx - cs / 2; topMargin = cy - cs / 2 })
            name.gravity = Gravity.CENTER
            addView(name, LayoutParams(Ui.MATCH, Ui.WRAP).apply { topMargin = cy + cs / 2 + ph - Ui.px(10) })
            minimumHeight = cy + cs / 2 + ph + Ui.px(50)
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            show(false)
        }

        private fun at(off: Int): App = apps[((idx + off) % apps.size + apps.size) % apps.size]

        private fun show(anim: Boolean) {
            val c = apps[idx]
            centerImg.setImageDrawable(c.banner ?: c.icon)
            val offs = intArrayOf(-1, 1, 2, 3)
            for (k in 0 until 4) {
                val p = at(offs[k])
                petalImg[k].setImageDrawable(p.banner ?: p.icon)
                petals[k].visibility = if (apps.size > k + 1 || (k == 0 && apps.size > 1)) View.VISIBLE else View.INVISIBLE
            }
            center.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(0xF2, 0x12, 0x08, 0x10))
                setStroke((if (isFocused) 8f else 3f).let { (it * Ui.s).toInt().coerceAtLeast(1) }, Ui.GOLD)
            }
            name.text = c.label + "\n" + "الأسهم تختار البتلة · رجوع للخروج من الوردة"
            contentDescription = c.label
            if (anim) {
                center.scaleX = 0.9f; center.scaleY = 0.9f
                center.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
            }
        }

        override fun onFocusChanged(gain: Boolean, direction: Int, previous: android.graphics.Rect?) {
            super.onFocusChanged(gain, direction, previous)
            show(false)
        }

        override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
            when (keyCode) {
                // Each arrow brings the petal on that side into the heart of the rose.
                KeyEvent.KEYCODE_DPAD_RIGHT -> { idx = (idx - 1 + apps.size) % apps.size; show(true); return true }
                KeyEvent.KEYCODE_DPAD_LEFT -> { idx = (idx + 1) % apps.size; show(true); return true }
                KeyEvent.KEYCODE_DPAD_UP -> { idx = (idx + 2) % apps.size; show(true); return true }
                KeyEvent.KEYCODE_DPAD_DOWN -> { idx = (idx + 3) % apps.size; show(true); return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    if (event.repeatCount == 0) a.press(apps[idx]); return true
                }
            }
            return super.onKeyDown(keyCode, event)
        }
    }

    /** Abha's terraces: three rows of apps, each set further in, on a stone ledge. */
    fun terraces(a: MainActivity, apps: List<App>): View {
        val col = vbox(a).apply { setPadding(Ui.px(14), Ui.px(24), Ui.px(14), Ui.px(10)) }
        val cells = ArrayList<View>()
        val take = if (apps.size >= 9) 8 else apps.size
        for (app in apps.take(take)) cells.add(tile(a, app))
        cells.add(allTile(a))
        for (r in 0 until 3) {
            val row = hbox(a)
            for (k in 0 until 3) {
                val v = cells.getOrNull(r * 3 + k) ?: break
                row.addView(v, lp(Ui.px(330), Ui.px(112), if (k == 0) 0 else Ui.px(22)))
            }
            if (row.childCount == 0) break
            col.addView(row, lp(Ui.WRAP, Ui.WRAP, Ui.px(r * 130), if (r == 0) 0 else Ui.px(10)))
            col.addView(View(a).apply { background = Ui.box(Color.argb(0xCC, 0x5A, 0x4A, 0x36), 6f) },
                lp(Ui.px(330 * 3 + 44 + 40), Ui.px(16), Ui.px(r * 130), Ui.px(6)))
        }
        return col
    }

    /** Farasan: islands grouping the apps by kind. */
    fun islands(a: MainActivity, apps: List<App>): View {
        val groups = listOf(
            "التطبيقات العامة" to listOf(1, 3), "المسلسلات والأفلام" to listOf(2), "الرياضة" to listOf(4),
            "الأطفال" to listOf(5), "مباشر" to listOf(0),
        )
        val by = groups.map { (t, cats) -> t to apps.filter { Layouts.category(a, it.pkg) in cats } }.filter { it.second.isNotEmpty() }
        if (by.isEmpty()) return empty(a, "ما فيه تطبيقات مثبتة")
        val col = vbox(a).apply { gravity = Gravity.CENTER_HORIZONTAL; setPadding(0, Ui.px(20), 0, 0) }
        var row: LinearLayout? = null
        by.forEachIndexed { i, (title, list) ->
            if (i == 0 || i == 3) {
                val nr = hbox(a).apply { gravity = Gravity.CENTER }
                row = nr
                col.addView(nr, lp(Ui.MATCH, Ui.WRAP, 0, if (i == 0) 0 else Ui.px(20)))
            }
            val island = vbox(a).apply {
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.argb(0xD8, 0xE8, 0xD6, 0xAA))
                    setStroke((8 * Ui.s).toInt().coerceAtLeast(1), Color.argb(0xAA, 0x2E, 0x8A, 0x52))
                }
                setPadding(Ui.px(40), Ui.px(26), Ui.px(40), Ui.px(26))
            }
            island.addView(Ui.text(a, 30f, Color.rgb(0x0A, 0x30, 0x34), bold = true).apply {
                text = title; setShadowLayer(0f, 0f, 0f, 0); gravity = Gravity.CENTER
            })
            val tiles = hbox(a).apply { gravity = Gravity.CENTER; setPadding(0, Ui.px(10), 0, 0) }
            list.take(3).forEachIndexed { k, app -> tiles.addView(tile(a, app, small = true), lp(Ui.px(150), Ui.px(90), if (k == 0) 0 else Ui.px(14))) }
            island.addView(tiles)
            val cur = row ?: return@forEachIndexed
            cur.addView(island, lp(Ui.px(560), Ui.px(250), if (cur.childCount == 0) 0 else Ui.px(30)))
        }
        return col
    }
}

/** The three football layouts. With no matches, the apps take the space. */
object Sports {

    private class Hero(a: MainActivity, chip: String, big: Boolean) {
        val root = vbox(a).apply { gravity = Gravity.CENTER_HORIZONTAL }
        private val chipV = Ui.text(a, 30f, Ui.TEXT, bold = true).apply {
            text = chip; background = Ui.box(Color.argb(0x99, 0, 0, 0), 30f, Ui.GOLD, 2f); setPadding(Ui.px(26), Ui.px(8), Ui.px(26), Ui.px(8))
        }
        private val comp = Ui.text(a, 30f, Ui.TEXT_SOFT).apply { gravity = Gravity.CENTER }
        private val homeL = ImageView(a)
        private val awayL = ImageView(a)
        private val homeN = Ui.text(a, if (big) 50f else 44f, Ui.TEXT, bold = true).apply { gravity = Gravity.CENTER; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        private val awayN = Ui.text(a, if (big) 50f else 44f, Ui.TEXT, bold = true).apply { gravity = Gravity.CENTER; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        private val time = Ui.text(a, if (big) 64f else 36f, Ui.TEXT, bold = true).apply { gravity = Gravity.CENTER }

        init {
            root.addView(chipV)
            root.addView(comp, lp(Ui.WRAP, Ui.WRAP, 0, Ui.px(8)))
            val r = hbox(a).apply { gravity = Gravity.CENTER }
            val ls = if (big) 190 else 160
            fun side(l: ImageView, n: TextView) = vbox(a).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                addView(l, lp(Ui.px(ls), Ui.px(ls)))
                addView(n, lp(Ui.px(420), Ui.WRAP, 0, Ui.px(8)))
            }
            r.addView(side(homeL, homeN))
            r.addView(if (big) time else Ui.text(a, 44f, Ui.GOLD, bold = true).apply { text = "VS" }, lp(Ui.WRAP, Ui.WRAP, Ui.px(30)))
            r.addView(side(awayL, awayN), lp(Ui.WRAP, Ui.WRAP, Ui.px(30)))
            root.addView(r, lp(Ui.WRAP, Ui.WRAP, 0, Ui.px(14)))
            if (!big) root.addView(time.apply {
                background = Ui.box(Color.argb(0x99, 0, 0, 0), 30f, Ui.CARD_LINE, 2f); setPadding(Ui.px(30), Ui.px(8), Ui.px(30), Ui.px(8))
            }, lp(Ui.WRAP, Ui.WRAP, 0, Ui.px(12)))
        }

        fun show(m: Match, fade: Boolean) {
            comp.text = m.comp
            homeN.text = m.home; awayN.text = m.away
            Logos.into(homeL, m.homeLogo); Logos.into(awayL, m.awayLogo)
            time.text = if (time.textSize > 50f * Ui.s && !(m.live || m.done) && !m.tbd) Dates.riyadhTime(m.ko) else MatchUi.timeText(m)
            if (fade) { root.alpha = 0.3f; root.animate().alpha(1f).setDuration(160).start() }
        }
    }

    private fun appsRow(a: MainActivity, apps: List<App>, title: String = "تطبيقاتك المفضلة"): View =
        Layouts.row(a, apps, 8, 280, 120, title)

    // 16 — السبت الممتاز: the top match big on the right, today's list beside it, apps below.
    fun saturday(a: MainActivity, apps: List<App>, today: List<Match>): View {
        if (today.isEmpty()) return City.grid(a, apps, 4, 2, 420, 170)
        val col = vbox(a)
        val top = hbox(a).apply { setPadding(0, Ui.px(16), 0, 0) }
        val hero = Hero(a, "⚽ قمة السبت", big = false)
        hero.show(today[0], false)
        top.addView(hero.root, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
        val list = vbox(a).apply {
            background = Ui.box(Color.argb(0xB3, 0, 0, 0), 20f, Ui.CARD_LINE, 1.5f)
            setPadding(Ui.px(16), Ui.px(14), Ui.px(16), Ui.px(14))
        }
        list.addView(Ui.text(a, 32f, Ui.TEXT, bold = true).apply { text = "مباريات اليوم – " + Dates.day(java.util.Calendar.getInstance()) })
        val byTime = today.sortedBy { it.ko }.take(5)
        for ((i, m) in byTime.withIndex()) {
            val r = hbox(a).apply {
                gravity = Gravity.CENTER_VERTICAL; tag = "m:" + m.id; contentDescription = m.home + " ضد " + m.away
                setPadding(Ui.px(16), 0, Ui.px(16), 0)
                setOnClickListener { a.openRajaTv() }
            }
            Ui.card(r)
            val base = r.onFocusChangeListener
            r.setOnFocusChangeListener { v, has -> base?.onFocusChange(v, has); if (has) hero.show(m, true) }
            val names = vbox(a)
            names.addView(Ui.text(a, 30f, Ui.TEXT, bold = true).apply { text = m.home + "  vs  " + m.away; maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
            names.addView(Ui.text(a, 30f, Ui.TEXT_SOFT).apply { text = m.comp; maxLines = 1 })
            r.addView(names, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
            r.addView(Ui.text(a, 32f, Ui.GOLD, bold = true).apply { text = if (m.live || m.done) m.score else Dates.riyadhTime(m.ko) })
            list.addView(r, lp(Ui.MATCH, Ui.px(92), 0, Ui.px(if (i == 0) 10 else 8)))
        }
        top.addView(list, lp(Ui.px(620), Ui.WRAP, Ui.px(24)))
        col.addView(top)
        col.addView(appsRow(a, apps))
        return col
    }

    // 17 — الأحد الممتاز: the big match in the middle, a timeline of today's matches, apps in a side column.
    fun sunday(a: MainActivity, apps: List<App>, today: List<Match>): View {
        if (today.isEmpty()) return Layouts.sideList(a, apps)
        val wrap = hbox(a).apply { setPadding(0, Ui.px(10), 0, 0) }
        val side = vbox(a).apply {
            background = Ui.box(Color.argb(0xB3, 0, 0, 0), 20f, Ui.CARD_LINE, 1.5f)
            setPadding(Ui.px(14), Ui.px(14), Ui.px(14), Ui.px(14))
        }
        side.addView(Ui.text(a, 30f, Ui.TEXT, bold = true).apply { text = "التطبيقات" })
        apps.take(6).forEachIndexed { i, app -> side.addView(tile(a, app, small = true), lp(Ui.px(280), Ui.px(84), 0, Ui.px(if (i == 0) 10 else 10))) }
        side.addView(allTile(a, "الكل").apply { (this as LinearLayout).orientation = LinearLayout.HORIZONTAL }, lp(Ui.px(280), Ui.px(70), 0, Ui.px(10)))
        wrap.addView(side)
        val center = vbox(a).apply { gravity = Gravity.CENTER_HORIZONTAL }
        val hero = Hero(a, "⚽ مباراة الأحد الكبرى", big = false)
        hero.show(today[0], false)
        center.addView(hero.root)
        center.addView(Ui.section(a, "جدول مباريات اليوم – الأحد".replace("الأحد", Dates.day(java.util.Calendar.getInstance()))))
        val line = hbox(a)
        today.sortedBy { it.ko }.forEachIndexed { i, m ->
            line.addView(MatchUi.card(a, m, 520, 110) { hero.show(it, true) }, lp(Ui.px(520), Ui.px(110), if (i == 0) 0 else Ui.px(22)))
        }
        center.addView(hscroll(a, line), lp(Ui.MATCH, Ui.WRAP))
        wrap.addView(center, LinearLayout.LayoutParams(0, Ui.WRAP, 1f).apply { marginStart = Ui.px(24) })
        return wrap
    }

    // 18 — ليالي دوري الأبطال: the chosen match in the middle with both crests, tonight's matches below; a light sweep on change.
    fun ucl(a: MainActivity, apps: List<App>, list: List<Match>): View {
        if (list.isEmpty()) return City.strip(a, Layouts.row(a, apps, 10, 300, 150, "تطبيقاتك المفضلة"), emptyList())
        val col = vbox(a)
        val stage = FrameLayout(a).apply { clipChildren = true }
        val hero = Hero(a, "★ ليلة الأبطال", big = true)
        hero.show(list[0], false)
        stage.addView(hero.root, FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP))
        val sweep = View(a).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.TRANSPARENT, Color.argb(0x55, 0xE6, 0xEE, 0xFF), Color.TRANSPARENT))
            visibility = View.INVISIBLE
        }
        stage.addView(sweep, FrameLayout.LayoutParams(Ui.px(320), Ui.MATCH))
        fun flash() {
            sweep.visibility = View.VISIBLE
            ObjectAnimator.ofFloat(sweep, "translationX", -Ui.px(320).toFloat(), Ui.px(1720).toFloat()).apply {
                duration = 520
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) { sweep.visibility = View.INVISIBLE }
                })
                start()
            }
        }
        col.addView(stage)
        col.addView(appsRow(a, apps))
        col.addView(Ui.section(a, "⚽ مباريات الليلة"))
        val r = hbox(a)
        list.take(10).forEachIndexed { i, m ->
            r.addView(MatchUi.card(a, m, 540, 112) { hero.show(it, false); flash() }, lp(Ui.px(540), Ui.px(112), if (i == 0) 0 else Ui.px(22)))
        }
        col.addView(hscroll(a, r))
        return col
    }
}
