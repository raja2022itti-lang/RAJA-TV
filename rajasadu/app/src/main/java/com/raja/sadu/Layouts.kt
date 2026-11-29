package com.raja.sadu

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.raja.sadu.MainActivity.App
import kotlin.math.abs

/** The 11 app layouts of Settings → المظهر → توزيع التطبيقات (0 is the original row). */
object Layouts {
    class Option(val no: Int, val name: String, val desc: String)

    val options = listOf(
        Option(0, "السدو", "صف تطبيقاتي كما كان، مع زر كل التطبيقات"),
        Option(1, "الطائف", "صف تطبيقات أفقي ومباريات اليوم تحته"),
        Option(2, "الدرعية", "شبكة ٣×٢ على اليسار وبطاقات المباريات تحتها"),
        Option(3, "أبها", "صفّان من البطاقات المائلة ومباريات اليوم"),
        Option(4, "الرياض", "تطبيقاتك المفضلة في صف وشريط مباريات اليوم"),
        Option(5, "المدينة المنورة", "شبكة ٤×٢ وتحتها أبرز المباريات"),
        Option(6, "الأحساء", "صف التطبيقات الموصى بها وصف الرياضة"),
        Option(7, "العلا", "صف تطبيقات كبير وبطاقة مباريات اليوم"),
        Option(8, "حائل", "شبكة ٤×٢ ببطاقات عريضة"),
        Option(9, "نجران", "عمود تطبيقات رأسي ومباريات قادمة"),
        Option(10, "تبوك", "ترحيب وصف تطبيقات بأسهم ومباريات اليوم"),
        Option(11, "الباحة", "قوس تطبيقات منحني والمختار في الوسط"),
        Option(12, "الطائف | بتلات الورد", "التطبيق المختار في قلب وردة وحوله البتلات"),
        Option(13, "أبها | المدرّجات", "ثلاث مدرّجات من التطبيقات كل وحدة أعمق من اللي قبلها"),
        Option(14, "العلا | ممر الصخور", "ممر بالمنظور: المختار كبير في الوسط والباقي يبتعد"),
        Option(15, "جزر فرسان", "جزر تجمع التطبيقات حسب نوعها"),
        Option(16, "السبت الممتاز", "قمة اليوم كبيرة وجدول المباريات بجانبها وتحتها التطبيقات"),
        Option(17, "الأحد الممتاز", "مباراة القمة في الوسط وشريط زمني للمباريات وعمود تطبيقات"),
        Option(18, "ليالي دوري الأبطال", "المواجهة في الوسط وشريط مباريات الليلة"),
    )

    fun thumb(no: Int): Int = Themes.thumb(no)

    fun label(no: Int): String = Ui.ar(no.toString().padStart(2, '0')) + " · " + (options.firstOrNull { it.no == no }?.name ?: "")

    /** Builds the apps area for a layout. The returned view carries contentDescription "layout:NN". */
    fun build(a: MainActivity, no: Int, apps: List<App>, today: List<Match>): View {
        val v: View = when (no) {
            1 -> City.strip(a, row(a, apps, 10, 300, 170, title = null), today)
            2 -> City.strip(a, City.grid(a, apps, 3, 2, 330, 150), today)
            3 -> City.strip(a, City.grid(a, apps, 4, 2, 360, 120, skew = true), today)
            4 -> City.strip(a, row(a, apps, 8, 280, 150, title = "تطبيقاتك المفضلة"), today)
            5 -> City.strip(a, City.grid(a, apps, 4, 2, 380, 120), today)
            6 -> City.strip(a, City.twoRows(a, apps), today)
            7 -> City.strip(a, row(a, apps, 8, 340, 170, title = null), today)
            8 -> City.grid(a, apps, 4, 2, 420, 170)
            9 -> City.strip(a, sideList(a, apps), today)
            10 -> City.strip(a, City.welcomeRow(a, apps), today)
            11 -> City.strip(a, StageRow(a, apps.ifEmpty { return empty(a, "ما فيه تطبيقات مثبتة") }, arc = true), today)
            12 -> City.strip(a, City.petals(a, apps), today)
            13 -> City.strip(a, City.terraces(a, apps), today)
            14 -> City.strip(a, StageRow(a, apps.ifEmpty { return empty(a, "ما فيه تطبيقات مثبتة") }, corridor = true), today)
            15 -> City.strip(a, City.islands(a, apps), today)
            16 -> Sports.saturday(a, apps, today)
            17 -> Sports.sunday(a, apps, today)
            18 -> Sports.ucl(a, apps, a.uclMatches)
            else -> row(a, apps, 8, 380, 170, title = "تطبيقاتي")
        }
        // A plain holder carries the layout's name, so a layout can use its own descriptions freely.
        return FrameLayout(a).apply {
            contentDescription = "layout:" + no.toString().padStart(2, '0')
            clipChildren = false
            clipToPadding = false
            addView(v, FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP))
        }
    }

    // ---------- building blocks ----------

    fun vbox(c: Context) = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false }
    fun hbox(c: Context) = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; clipChildren = false; clipToPadding = false }

    fun hscroll(c: Context, child: View): View = HRow(c, child).apply {
        setPadding(Ui.px(14), Ui.px(14), Ui.px(14), Ui.px(14))
    }

    fun lp(w: Int, h: Int, start: Int = 0, top: Int = 0) =
        LinearLayout.LayoutParams(w, h).apply { marginStart = start; topMargin = top }

    fun featuredApp(apps: List<App>): App? = apps.firstOrNull { it.pkg == "com.raja.tv" } ?: apps.firstOrNull()

    /** A remote-friendly app card: banner when the app has one, else its icon and name. */
    fun tile(a: MainActivity, app: App, big: Boolean = false, withName: Boolean = false, small: Boolean = false): View {
        val box = FrameLayout(a).apply {
            tag = "app:" + app.pkg
            contentDescription = app.label
        }
        Ui.card(box)
        val inner = vbox(a).apply { gravity = Gravity.CENTER; setPadding(Ui.px(18), Ui.px(14), Ui.px(18), Ui.px(14)) }
        if (app.banner != null) {
            inner.addView(ImageView(a).apply { setImageDrawable(app.banner); scaleType = ImageView.ScaleType.FIT_CENTER },
                LinearLayout.LayoutParams(Ui.MATCH, 0, 1f))
        } else {
            val s = if (big) 150 else if (small) 56 else 72
            inner.addView(ImageView(a).apply { setImageDrawable(app.icon) }, LinearLayout.LayoutParams(Ui.px(s), Ui.px(s)))
        }
        if ((app.banner == null && !small) || withName) {
            inner.addView(Ui.text(a, if (big) 44f else 30f, Ui.TEXT, bold = true).apply {
                text = app.label; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER
                setPadding(0, Ui.px(10), 0, 0)
            }, LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP))
        }
        if (big && app.pkg == "com.raja.tv") {
            inner.addView(Ui.text(a, 30f, Ui.TEXT_SOFT).apply { text = "قنوات مباشرة ومحتوى مختار"; gravity = Gravity.CENTER })
        }
        box.addView(inner, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        box.setOnClickListener { a.press(app) }
        favKey(a, box, app)
        return box
    }

    private val held = HashSet<View>()

    /** Holding OK on an app adds it to (or removes it from) the favourites; a short press still opens it. */
    fun favKey(a: MainActivity, v: View, app: App) {
        v.setOnKeyListener { view, code, e ->
            val ok = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER
            when {
                !ok -> false
                e.action == KeyEvent.ACTION_DOWN && e.repeatCount >= 1 && !held.contains(view) -> {
                    held.add(view); view.isPressed = false; a.toggleFavourite(app); true
                }
                e.action == KeyEvent.ACTION_DOWN && held.contains(view) -> true
                e.action == KeyEvent.ACTION_UP && held.remove(view) -> { view.isPressed = false; true }
                else -> false
            }
        }
    }

    fun allTile(a: MainActivity, title: String = "كل التطبيقات"): View {
        val box = vbox(a).apply {
            gravity = Gravity.CENTER
            tag = "nav:all"
            contentDescription = title
            addView(Ui.icon(a, R.drawable.ic_grid, 54))
            addView(Ui.text(a, 30f, Ui.TEXT, bold = true).apply { text = title; setPadding(0, Ui.px(10), 0, 0); gravity = Gravity.CENTER })
            setOnClickListener { a.openAllApps() }
        }
        Ui.card(box)
        return box
    }

    fun empty(a: MainActivity, text: String): View = Ui.text(a, 32f, Ui.TEXT_SOFT).apply {
        this.text = text; setPadding(Ui.px(10), Ui.px(30), Ui.px(10), Ui.px(30))
    }

    // ---------- 00 / 01: one row ----------

    fun row(a: MainActivity, apps: List<App>, max: Int, w: Int, h: Int, title: String?): View {
        val col = vbox(a)
        if (title != null) col.addView(Ui.section(a, title))
        val r = hbox(a)
        val shown = apps.take(max)
        shown.forEachIndexed { i, app -> r.addView(tile(a, app), lp(Ui.px(w), Ui.px(h), if (i == 0) 0 else Ui.px(26))) }
        r.addView(allTile(a), lp(Ui.px(if (w > 320) 280 else w), Ui.px(h), if (shown.isEmpty()) 0 else Ui.px(26)))
        if (title == null) r.setPadding(0, Ui.px(70), 0, Ui.px(40))
        col.addView(hscroll(a, r))
        return col
    }

    // ---------- 02: two-row grid ----------

    private fun grid(a: MainActivity, apps: List<App>): View {
        val col = vbox(a).apply { setPadding(Ui.px(14), Ui.px(40), Ui.px(14), Ui.px(14)) }
        val cells = ArrayList<View>()
        val take = if (apps.size > 8) 7 else apps.size
        for (app in apps.take(take)) cells.add(tile(a, app))
        cells.add(allTile(a))
        for (rowNo in 0 until 2) {
            val r = hbox(a)
            for (k in 0 until 4) {
                val idx = rowNo * 4 + k
                if (idx >= cells.size) break
                r.addView(cells[idx], lp(Ui.px(400), Ui.px(200), if (k == 0) 0 else Ui.px(26)))
            }
            if (r.childCount > 0) col.addView(r, lp(Ui.WRAP, Ui.WRAP, 0, if (rowNo == 0) 0 else Ui.px(26)))
        }
        return col
    }

    // ---------- 03: list on the right, preview on the left ----------

    private fun preview(a: MainActivity, apps: List<App>): View {
        val wrap = hbox(a).apply { setPadding(Ui.px(14), Ui.px(30), Ui.px(14), Ui.px(14)) }
        val list = vbox(a)
        val panel = FrameLayout(a).apply { background = Ui.box(Color.argb(0xE6, 0x0C, 0x22, 0x18), 30f, Ui.CARD_LINE, 2f) }
        val pImg = ImageView(a).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        val pName = Ui.text(a, 60f, Ui.TEXT, bold = true)
        val pHint = Ui.text(a, 32f, Ui.GOLD, bold = true).apply { text = "اضغط موافق لفتح التطبيق" }
        val pCol = vbox(a).apply { gravity = Gravity.CENTER; setPadding(Ui.px(50), Ui.px(40), Ui.px(50), Ui.px(40)) }
        pCol.addView(pImg, LinearLayout.LayoutParams(Ui.px(620), Ui.px(300)))
        pCol.addView(pName, LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP).apply { topMargin = Ui.px(24) })
        pCol.addView(pHint, LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP).apply { topMargin = Ui.px(14) })
        panel.addView(pCol, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        fun show(app: App) {
            pImg.setImageDrawable(app.banner ?: app.icon)
            pName.text = app.label
        }
        val shown = apps.take(7)
        shown.forEachIndexed { i, app ->
            val item = hbox(a).apply {
                gravity = Gravity.CENTER_VERTICAL
                tag = "app:" + app.pkg
                contentDescription = app.label
                setPadding(Ui.px(22), 0, Ui.px(22), 0)
            }
            Ui.card(item, 18f)
            item.addView(ImageView(a).apply { setImageDrawable(app.icon) }, lp(Ui.px(52), Ui.px(52)))
            item.addView(Ui.text(a, 32f, Ui.TEXT, bold = true).apply {
                text = app.label; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPaddingRelative(Ui.px(18), 0, 0, 0)
            })
            val base = item.onFocusChangeListener
            item.setOnFocusChangeListener { v, has -> base?.onFocusChange(v, has); if (has) show(app) }
            item.setOnClickListener { a.press(app) }
            favKey(a, item, app)
            list.addView(item, lp(Ui.px(440), Ui.px(76), 0, if (i == 0) 0 else Ui.px(12)))
        }
        list.addView(allTile(a).apply { (this as LinearLayout).orientation = LinearLayout.HORIZONTAL }, lp(Ui.px(440), Ui.px(76), 0, Ui.px(12)))
        shown.firstOrNull()?.let { show(it) }
        if (shown.isEmpty()) pName.text = "ما فيه تطبيقات"
        wrap.addView(list)
        wrap.addView(panel, LinearLayout.LayoutParams(0, Ui.px(620), 1f).apply { marginStart = Ui.px(34) })
        return wrap
    }

    // ---------- 04: featured RAJA TV and four cards ----------

    private fun featured(a: MainActivity, apps: List<App>): View {
        val wrap = hbox(a).apply { setPadding(Ui.px(14), Ui.px(36), Ui.px(14), Ui.px(14)) }
        val star = featuredApp(apps) ?: return empty(a, "ما فيه تطبيقات مثبتة")
        wrap.addView(tile(a, star, big = true, withName = true), lp(Ui.px(660), Ui.px(440)))
        val rest = apps.filter { it.pkg != star.pkg }.take(4)
        val g = vbox(a)
        for (r in 0 until 2) {
            val h = hbox(a)
            for (k in 0 until 2) {
                val app = rest.getOrNull(r * 2 + k) ?: continue
                h.addView(tile(a, app), lp(Ui.px(340), Ui.px(207), if (k == 0) 0 else Ui.px(26)))
            }
            if (h.childCount > 0) g.addView(h, lp(Ui.WRAP, Ui.WRAP, 0, if (r == 0) 0 else Ui.px(26)))
        }
        wrap.addView(g, lp(Ui.WRAP, Ui.WRAP, Ui.px(26)))
        wrap.addView(allTile(a), lp(Ui.px(200), Ui.px(440), Ui.px(26)))
        return wrap
    }

    // ---------- 05: bar at the bottom ----------

    private fun bottomBar(a: MainActivity, apps: List<App>): View {
        val col = vbox(a)
        col.addView(View(a), lp(1, Ui.px(260))) // leaves the Sadu background showing
        val r = hbox(a)
        val shown = apps.take(10)
        shown.forEachIndexed { i, app -> r.addView(tile(a, app), lp(Ui.px(250), Ui.px(160), if (i == 0) 0 else Ui.px(20))) }
        r.addView(allTile(a, "الكل"), lp(Ui.px(160), Ui.px(160), if (shown.isEmpty()) 0 else Ui.px(20)))
        val bar = FrameLayout(a).apply { background = Ui.box(Color.argb(0xB0, 0x05, 0x14, 0x0D), 34f) }
        bar.addView(hscroll(a, r))
        col.addView(bar, lp(Ui.MATCH, Ui.WRAP))
        return col
    }

    // ---------- 06: favourites, then every app ----------

    private fun favourites(a: MainActivity, apps: List<App>): View {
        val col = vbox(a)
        val favIds = Prefs.favourites(a)
        val favs = favIds.mapNotNull { id -> apps.firstOrNull { it.pkg == id } }
        col.addView(Ui.section(a, "★ المفضلة"))
        if (favs.isEmpty()) {
            col.addView(empty(a, "ما فيه مفضلة بعد. اضغط مطولًا على زر موافق فوق أي تطبيق لإضافته هنا."))
        } else {
            val r = hbox(a)
            favs.forEachIndexed { i, app -> r.addView(tile(a, app), lp(Ui.px(330), Ui.px(170), if (i == 0) 0 else Ui.px(24))) }
            col.addView(hscroll(a, r))
        }
        col.addView(Ui.section(a, "كل التطبيقات"))
        val r2 = hbox(a)
        val shown = apps.take(12)
        shown.forEachIndexed { i, app -> r2.addView(tile(a, app), lp(Ui.px(260), Ui.px(160), if (i == 0) 0 else Ui.px(20))) }
        r2.addView(allTile(a, "المزيد"), lp(Ui.px(180), Ui.px(160), if (shown.isEmpty()) 0 else Ui.px(20)))
        col.addView(hscroll(a, r2))
        return col
    }

    // ---------- 07: stage ----------

    private fun stage(a: MainActivity, apps: List<App>): View {
        if (apps.isEmpty()) return empty(a, "ما فيه تطبيقات مثبتة")
        return StageRow(a, apps)
    }

    /** The chosen app in the middle; neighbours smaller and turned. Left/right move, OK opens. */
    class StageRow(private val a: MainActivity, private val apps: List<App>, private val arc: Boolean = false, private val corridor: Boolean = false) : FrameLayout(a) {
        private var idx = apps.indexOfFirst { it.pkg == "com.raja.tv" }.coerceAtLeast(0)
        private val cards = ArrayList<View>()
        private val name = Ui.text(a, 44f, Ui.TEXT, bold = true)
        private val cw = Ui.px(440)
        private val ch = Ui.px(300)

        init {
            isFocusable = true
            isFocusableInTouchMode = true
            clipChildren = false
            clipToPadding = false
            tag = "nav:stage"
            for (app in apps) {
                val c = tile(a, app).apply { isFocusable = false; onFocusChangeListener = null }
                addView(c, LayoutParams(cw, ch, Gravity.CENTER_HORIZONTAL or Gravity.TOP).apply { topMargin = Ui.px(40) })
                cards.add(c)
            }
            name.gravity = Gravity.CENTER
            addView(name, LayoutParams(Ui.MATCH, Ui.WRAP, Gravity.TOP).apply { topMargin = Ui.px(40) + ch + Ui.px(30) })
            minimumHeight = Ui.px(40) + ch + Ui.px(110)
            place(false)
        }

        private fun place(animate: Boolean) {
            val step0 = cw / 2f + Ui.px(30) + cw * 0.72f / 2f
            val step = cw * (if (corridor) 0.5f else 0.72f) + Ui.px(if (corridor) 8 else 24)
            for ((i, c) in cards.withIndex()) {
                val d = i - idx
                val ad = abs(d)
                val tx = if (d == 0) 0f else -(if (d > 0) 1f else -1f) * (step0 + (ad - 1) * step)
                val sc = if (d == 0) 1f else if (corridor) maxOf(0.42f, 0.78f - ad * 0.1f) else 0.72f
                val rot = if (d == 0) 0f else (if (d > 0) 1f else -1f) * (if (corridor) 34f else if (arc) 10f else 16f)
                c.translationY = if (arc) ad * ad * Ui.px(14).toFloat() else 0f
                c.visibility = if (ad > (if (corridor) 4 else 3)) View.INVISIBLE else View.VISIBLE
                c.cameraDistance = 8000f * Ui.s
                c.background = if (d == 0 && isFocused) Ui.box(Ui.CARD, Ui.theme.radius, Ui.GOLD, 6f)
                else Ui.box(Ui.CARD, Ui.theme.radius, Ui.CARD_LINE, 1.5f)
                c.elevation = if (d == 0) 10f else 0f
                if (animate) c.animate().translationX(tx).scaleX(sc).scaleY(sc).rotationY(rot).alpha(if (ad > 2) 0.5f else 1f).setDuration(240).start()
                else { c.translationX = tx; c.scaleX = sc; c.scaleY = sc; c.rotationY = rot; c.alpha = if (ad > 2) 0.5f else 1f }
            }
            name.text = apps[idx].label
            contentDescription = apps[idx].label
        }

        override fun onFocusChanged(gain: Boolean, direction: Int, previous: android.graphics.Rect?) {
            super.onFocusChanged(gain, direction, previous)
            place(false)
        }

        override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> { if (idx < apps.size - 1) { idx++; place(true) }; return true }
                KeyEvent.KEYCODE_DPAD_RIGHT -> { if (idx > 0) { idx--; place(true) }; return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    if (event.repeatCount == 0) a.press(apps[idx])
                    return true
                }
            }
            return super.onKeyDown(keyCode, event)
        }
    }

    // ---------- 08: mosaic ----------

    private fun mosaic(a: MainActivity, apps: List<App>): View {
        val wrap = hbox(a).apply { setPadding(Ui.px(14), Ui.px(36), Ui.px(14), Ui.px(14)) }
        val star = featuredApp(apps) ?: return empty(a, "ما فيه تطبيقات مثبتة")
        wrap.addView(tile(a, star, big = true, withName = true), lp(Ui.px(380), Ui.px(520)))
        val rest = apps.filter { it.pkg != star.pkg }
        val sizes = arrayOf(intArrayOf(560, 250), intArrayOf(400, 250), intArrayOf(400, 246), intArrayOf(560, 246))
        val g = vbox(a)
        for (r in 0 until 2) {
            val h = hbox(a)
            for (k in 0 until 2) {
                val n = r * 2 + k
                val app = rest.getOrNull(n) ?: continue
                h.addView(tile(a, app), lp(Ui.px(sizes[n][0]), Ui.px(sizes[n][1]), if (k == 0) 0 else Ui.px(24)))
            }
            if (h.childCount > 0) g.addView(h, lp(Ui.WRAP, Ui.WRAP, 0, if (r == 0) 0 else Ui.px(24)))
        }
        wrap.addView(g, lp(Ui.WRAP, Ui.WRAP, Ui.px(24)))
        wrap.addView(allTile(a), lp(Ui.px(180), Ui.px(520), Ui.px(24)))
        return wrap
    }

    // ---------- 09: side list ----------

    fun sideList(a: MainActivity, apps: List<App>): View {
        val wrap = hbox(a).apply { setPadding(Ui.px(14), Ui.px(24), Ui.px(14), Ui.px(14)) }
        val list = vbox(a).apply { setPadding(Ui.px(12), Ui.px(12), Ui.px(12), Ui.px(12)) }
        for ((i, app) in apps.withIndex()) {
            val item = hbox(a).apply {
                gravity = Gravity.CENTER_VERTICAL
                tag = "app:" + app.pkg
                contentDescription = app.label
                setPadding(Ui.px(20), 0, Ui.px(20), 0)
                setOnClickListener { a.press(app) }
                favKey(a, this, app)
            }
            Ui.card(item, 16f)
            item.addView(ImageView(a).apply { setImageDrawable(app.icon) }, lp(Ui.px(48), Ui.px(48)))
            item.addView(Ui.text(a, 32f, Ui.TEXT, bold = true).apply {
                text = app.label; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPaddingRelative(Ui.px(18), 0, 0, 0)
            })
            list.addView(item, lp(Ui.px(470), Ui.px(70), 0, if (i == 0) 0 else Ui.px(10)))
        }
        if (apps.isEmpty()) list.addView(empty(a, "ما فيه تطبيقات مثبتة"))
        val scroll = ScrollView(a).apply { isVerticalScrollBarEnabled = false; clipChildren = false; isFocusable = false; addView(list) }
        wrap.addView(scroll, lp(Ui.px(500), Ui.px(600)))
        wrap.addView(welcome(a), LinearLayout.LayoutParams(0, Ui.px(600), 1f))
        return wrap
    }

    fun welcome(a: MainActivity): View = vbox(a).apply {
        gravity = Gravity.CENTER
        addView(Ui.text(a, 48f, Ui.TEXT, bold = true).apply { text = "مرحبًا بك في"; gravity = Gravity.CENTER })
        addView(Ui.text(a, 84f, Ui.TEXT).apply { text = "RAJA OS"; typeface = Ui.latin(a); gravity = Gravity.CENTER })
        addView(View(a).apply { setBackgroundColor(Ui.GOLD) }, LinearLayout.LayoutParams(Ui.px(90), Ui.px(4)).apply { topMargin = Ui.px(16); bottomMargin = Ui.px(16) })
        addView(Ui.text(a, 34f, Ui.TEXT_SOFT).apply { text = "منصة التلفزيون الذكية للسعودية"; gravity = Gravity.CENTER })
    }

    // ---------- 10: sections by category ----------

    private val CAT_NAMES = arrayOf("التلفزيون والبث المباشر", "الموسيقى والصوتيات", "المسلسلات والأفلام", "تطبيقات أخرى")
    private val CAT_ICONS = intArrayOf(R.drawable.ic_hdmi, R.drawable.ic_bell, R.drawable.ic_grid, R.drawable.ic_settings)

    fun category(c: Context, pkg: String): Int {
        val p = pkg.lowercase()
        if (Regex("kids|cartoon|spacetoon|jeem|baraem|toon").containsMatchIn(p)) return 5
        if (Regex("bein|ssc|sport|dazn|kooora|yallakora|alkass").containsMatchIn(p)) return 4
        if (Regex("spotify|music|anghami|deezer|soundcloud|audio|podcast|radio|tidal").containsMatchIn(p)) return 1
        if (Regex("netflix|shahid|disney|amazon|prime|osn|starz|hbo|\\.max|atve|crunchyroll|plex|vod|tod|watchit|weyyak|viu").containsMatchIn(p)) return 2
        if (Regex("raja\\.tv|youtube|iptv|live|stc|jawwy|twitch|ssc|bein|\\.tv$|\\.tv\\.|tv\\.").containsMatchIn(p)) return 0
        if (Build.VERSION.SDK_INT >= 26) {
            val cat = try { c.packageManager.getApplicationInfo(pkg, 0).category } catch (e: Exception) { -1 }
            if (cat == ApplicationInfo.CATEGORY_AUDIO) return 1
            if (cat == ApplicationInfo.CATEGORY_VIDEO) return 2
        }
        return 3
    }

    private fun sections(a: MainActivity, apps: List<App>): View {
        val r = hbox(a).apply { setPadding(0, Ui.px(24), 0, Ui.px(14)) }
        val groups = Array(4) { ArrayList<App>() }
        for (app in apps) groups[category(a, app.pkg).coerceAtMost(3)].add(app)
        var first = true
        for (g in 0 until 4) {
            if (groups[g].isEmpty()) continue
            val col = vbox(a).apply {
                background = Ui.box(Color.argb(0xD9, 0x0B, 0x22, 0x17), 24f, Ui.CARD_LINE, 1.5f)
                setPadding(Ui.px(18), Ui.px(18), Ui.px(18), Ui.px(18))
            }
            val head = hbox(a).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(Ui.px(6), 0, Ui.px(6), Ui.px(14)) }
            head.addView(Ui.icon(a, CAT_ICONS[g], 36, Ui.GOLD))
            head.addView(Ui.text(a, 30f, Ui.TEXT, bold = true).apply { text = CAT_NAMES[g]; setPaddingRelative(Ui.px(12), 0, 0, 0) })
            col.addView(head)
            val list = groups[g]
            val shown = list.take(if (list.size > 6) 5 else 6)
            for ((i, app) in shown.withIndex()) {
                val item = hbox(a).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    tag = "app:" + app.pkg
                    contentDescription = app.label
                    setPadding(Ui.px(16), 0, Ui.px(16), 0)
                    setOnClickListener { a.press(app) }
                    favKey(a, this, app)
                }
                Ui.card(item, 14f)
                item.addView(ImageView(a).apply { setImageDrawable(app.icon) }, lp(Ui.px(46), Ui.px(46)))
                item.addView(Ui.text(a, 30f, Ui.TEXT, bold = true).apply {
                    text = app.label; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPaddingRelative(Ui.px(14), 0, 0, 0)
                })
                col.addView(item, lp(Ui.px(410), Ui.px(66), 0, if (i == 0) 0 else Ui.px(10)))
            }
            if (list.size > shown.size) col.addView(allTile(a, "المزيد (" + Ui.ar(list.size - shown.size) + ")").apply {
                (this as LinearLayout).orientation = LinearLayout.HORIZONTAL
            }, lp(Ui.px(410), Ui.px(66), 0, Ui.px(10)))
            r.addView(col, lp(Ui.WRAP, Ui.WRAP, if (first) 0 else Ui.px(22)))
            first = false
        }
        if (first) return empty(a, "ما فيه تطبيقات مثبتة")
        return hscroll(a, r)
    }

    // ---------- 11: circles ----------

    private fun circles(a: MainActivity, apps: List<App>): View {
        val col = vbox(a).apply { gravity = Gravity.CENTER_HORIZONTAL }
        col.addView(welcome(a), lp(Ui.MATCH, Ui.WRAP, 0, Ui.px(20)))
        val r = hbox(a)
        val shown = apps.take(10)
        for ((i, app) in shown.withIndex()) r.addView(circle(a, app), lp(Ui.px(200), Ui.WRAP, if (i == 0) 0 else Ui.px(26)))
        val all = allTile(a, "الكل")
        r.addView(all, lp(Ui.px(170), Ui.px(170), Ui.px(26)))
        col.addView(hscroll(a, r), lp(Ui.WRAP, Ui.WRAP, 0, Ui.px(30)))
        return col
    }

    private fun ring(focused: Boolean): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(if (focused) Color.rgb(0xF6, 0xF1, 0xE6) else Color.argb(0xEE, 0x10, 0x2A, 0x1E))
        setStroke((if (focused) 6f else 2f).let { (it * Ui.s).toInt().coerceAtLeast(1) }, if (focused) Ui.GOLD else Ui.CARD_LINE)
    }

    private fun circle(a: MainActivity, app: App): View {
        val item = vbox(a).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            tag = "app:" + app.pkg
            contentDescription = app.label
            isFocusable = true
            isFocusableInTouchMode = true
            setOnClickListener { a.press(app) }
            favKey(a, this, app)
        }
        val disc = FrameLayout(a).apply { background = ring(false) }
        disc.addView(ImageView(a).apply { setImageDrawable(app.icon) }, FrameLayout.LayoutParams(Ui.px(96), Ui.px(96), Gravity.CENTER))
        item.addView(disc, lp(Ui.px(170), Ui.px(170)))
        val name = Ui.text(a, 30f, Ui.TEXT, bold = true).apply {
            text = app.label; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER; setPadding(0, Ui.px(14), 0, 0)
        }
        item.addView(name, lp(Ui.px(200), Ui.WRAP))
        item.setOnFocusChangeListener { _, has ->
            disc.background = ring(has)
            disc.animate().scaleX(if (has) 1.1f else 1f).scaleY(if (has) 1.1f else 1f).setDuration(160).start()
            name.setTextColor(if (has) Ui.GOLD else Ui.TEXT)
        }
        return item
    }
}
