package com.raja.sadu

import android.content.Intent
import android.graphics.Color
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.raja.sadu.MainActivity.App

/**
 * A gallery design as the home screen. The picture fills the screen (its proportions kept); real elements sit
 * exactly over the picture's own cards. The app places show a window of the apps: moving past the last place
 * slides the window one step (4th → 5th shows 2,3,4,5 with the 5th chosen).
 */
class SceneView(
    private val a: MainActivity,
    private val s: Scene,
    private val apps: List<App>,
    private val matches: List<Match>,
) : FrameLayout(a) {

    private val W = 1920f * Ui.s
    private val k = W / 1920f
    private val oy = 0f
    private var offset = 0
    private val slotViews = ArrayList<FrameLayout>()
    private val lampViews = ArrayList<List<View>>()
    private val woven get() = Cards.style(s.key) == "woven"
    private val CREAM = Color.rgb(0xF4, 0xE6, 0xC4)
    private val clockText = Ui.text(a, 40f, Color.WHITE, bold = true)
    private val dateText = Ui.text(a, 24f, Ui.TEXT_SOFT)
    private val appSlots: Int = s.slots.size - (if (s.allSlot >= 0) 1 else 0) - (if (s.settingsSlot >= 0) 1 else 0)

    private fun px(v: Int) = (v * k).toInt()

    private fun put(v: View, r: R4) {
        addView(v, LayoutParams(px(r.w), px(r.h)).apply { leftMargin = px(r.l); topMargin = (px(r.t) + oy).toInt() })
    }

    init {
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        clipChildren = false
        contentDescription = "scene:" + s.key
        addView(ImageView(a).apply { setImageResource(s.image(a)); scaleType = ImageView.ScaleType.FIT_XY },
            LayoutParams(W.toInt(), (1080 * k).toInt()))
        // Top shade so the header reads on any picture.
        addView(View(a).apply { background = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.argb(0xA0, 0, 0, 0), 0)) },
            LayoutParams(W.toInt(), px(150)))
        // Clock and date (top left).
        val clock = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = Ui.box(Color.argb(0xB0, 0x0C, 0x0E, 0x14), 22f, Color.argb(0x55, 255, 255, 255), 1f)
            addView(clockText); addView(dateText)
        }
        put(clock, R4(30, 22, 330, 122))
        // Sections (top right), real buttons.
        val tabs = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL or Gravity.END; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        listOf("home" to "الرئيسية", "apps" to "كل التطبيقات", "live" to "البث", "sports" to "الرياضة", "settings" to "الإعدادات", "calib" to "ضبط الصورة").forEach { (act, label) ->
            tabs.addView(Ui.text(a, 28f, Color.WHITE, bold = true).apply {
                text = label; gravity = Gravity.CENTER; tag = if (act == "calib") "nav:calib" else "tab:$act"; contentDescription = "tab:$act"
                setPadding(Ui.px(26), 0, Ui.px(26), 0)
                isFocusable = true; isFocusableInTouchMode = true; isClickable = true
                background = Ui.box(Color.argb(0x90, 0x0C, 0x0E, 0x14), 30f)
                setOnFocusChangeListener { v, has -> v.background = Ui.box(Color.argb(if (has) 0xE0 else 0x90, 0x0C, 0x0E, 0x14), 30f, if (has) s.accent else 0, if (has) 3f else 0f) }
                setOnClickListener { tab(act) }
            }, LinearLayout.LayoutParams(Ui.WRAP, Ui.MATCH).apply { marginStart = Ui.px(12) })
        }
        put(tabs, R4(380, 40, 1890, 100))
        // Lanterns over the places (Okaz): the chosen stall's lantern lights its cloth.
        s.lamps.forEachIndexed { i, lr ->
            val cone = View(a).apply { alpha = 0f; background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.argb(0x60, 0xFF, 0xC8, 0x60), Color.argb(0x18, 0xFF, 0xC0, 0x50), 0)) }
            s.slots.getOrNull(i)?.let { sr -> put(cone, R4(sr.l, lr.t + lr.h / 2, sr.r, sr.b)) }
            val glow = View(a).apply { alpha = 0f; background = android.graphics.drawable.GradientDrawable().apply {
                gradientType = android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT; gradientRadius = px(lr.w) / 2f
                colors = intArrayOf(Color.argb(0xF0, 0xFF, 0xE2, 0x9A), Color.argb(0x70, 0xFF, 0xB0, 0x40), 0) } }
            put(glow, lr)
            lampViews.add(listOf(cone, glow))
        }
        // App places.
        s.slots.forEachIndexed { i, r ->
            val f = FrameLayout(a)
            slotViews.add(f)
            put(f, r)
            if (i == s.allSlot) {
                f.tag = "nav:all"; f.contentDescription = "كل التطبيقات"
                f.addView(LinearLayout(a).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    addView(Ui.icon(a, R.drawable.ic_grid, 56))
                    addView(Ui.text(a, 34f, Ui.TEXT, bold = true).apply { text = "كل التطبيقات" })
                }, LayoutParams(Ui.MATCH, Ui.MATCH))
                styleSlot(f)
                f.setOnClickListener { a.openAllApps() }
            }
            if (i == s.settingsSlot) {
                f.tag = "nav:tvsettings"; f.contentDescription = "الإعدادات"
                f.addView(LinearLayout(a).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    addView(Ui.icon(a, R.drawable.ic_settings, 56))
                    addView(Ui.text(a, 34f, Ui.TEXT, bold = true).apply { text = "الإعدادات" })
                }, LayoutParams(Ui.MATCH, Ui.MATCH))
                styleSlot(f)
                f.setOnClickListener { try { a.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) } catch (e: Exception) {} }
            }
        }
        bind()
        // The match of a football design: crests, names and time from the real schedule.
        val m = matches.firstOrNull { !it.done } ?: matches.firstOrNull()
        s.match?.let { spots ->
            if (m != null) {
                put(logoPatch(m.homeLogo), spots.homeLogo)
                put(logoPatch(m.awayLogo), spots.awayLogo)
                spots.title?.let { put(namePatch(m.comp), it) }
                spots.homeName?.let { put(namePatch(m.home), it) }
                spots.awayName?.let { put(namePatch(m.away), it) }
                put(namePatch(when {
                    m.live -> "مباشر " + m.score
                    m.done -> "انتهت " + m.score
                    m.tbd -> "لم يُحدّد"
                    else -> Dates.riyadhDay(m.ko).let { d -> if (d == "اليوم") "" else d.substringBefore(" ") + " " } + Dates.hhmm(m.ko)
                }, big = true), spots.time)
            } else {
                put(namePatch("لا توجد مباراة قادمة", big = true), spots.time)
            }
        }
        // Today's matches, bottom bar.
        put(bar(), R4(300, 958, 1620, 1040))
        tick()
    }

    private fun tab(act: String) {
        when (act) {
            "home" -> slotViews.firstOrNull { it.isFocusable }?.requestFocus()
            "apps" -> a.openAllApps()
            "live" -> a.openRajaTv()
            "sports" -> a.startActivity(Intent(a, AllAppsActivity::class.java).putExtra("cat", 4).putExtra("title", "الرياضة"))
            "settings" -> a.startActivity(Intent(a, SettingsActivity::class.java))
            "calib" -> a.openCalibration()
        }
    }

    /** The app's name, large and in Arabic; dark ink on tickets, light with a shadow elsewhere. */
    private fun nameText(t: String, mat: String): TextView = Ui.text(a, 34f, if (mat == "ticket") Color.rgb(0x14, 0x1C, 0x30) else Color.WHITE, bold = true).apply {
        text = t; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER
        if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(18, 34, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        if (mat == "ticket") setShadowLayer(0f, 0f, 0f, 0) else setShadowLayer(6f, 0f, 2f, Color.argb(0xD0, 0, 0, 0))
    }

    /** An app's name stitched under its symbol, readable from the sofa. */
    private fun wovenLabel(t: String): TextView = Ui.text(a, 40f, CREAM, bold = true).apply {
        text = t; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER
        setShadowLayer(6f, 0f, 3f, Color.argb(0xC0, 0x20, 0x06, 0x04))
    }

    private fun shortcut(k: String) {
        when (k) {
            "all" -> a.openAllApps()
            "live" -> a.openRajaTv()
            "settings" -> a.startActivity(Intent(a, SettingsActivity::class.java))
            "gallery" -> a.startActivity(Intent(a, GalleryActivity::class.java))
            "calib" -> a.openCalibration()
        }
    }

    fun tick() {
        clockText.text = Dates.clock(a, western = true)
        dateText.text = Dates.gregorian()
    }

    private fun styleSlot(f: FrameLayout, idx: Int = slotViews.indexOf(f)) {
        val rad = s.radius * k / Ui.s
        f.isFocusable = true; f.isFocusableInTouchMode = true; f.isClickable = true
        if (woven) {
            f.background = null
            f.setOnFocusChangeListener { v, has ->
                lampViews.getOrNull(idx)?.forEach { it.animate().alpha(if (has) 1f else 0f).setDuration(220).start() }
                v.animate().scaleX(if (has) 1.04f else 1f).scaleY(if (has) 1.04f else 1f).setDuration(160).start()
            }
            return
        }
        val st = Cards.style(s.key)
        f.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        f.background = Cards.bg(st, s.accent, rad * Ui.s, false)
        f.setOnFocusChangeListener { v, has ->
            v.background = Cards.bg(st, s.accent, rad * Ui.s, has)
            v.animate().scaleX(if (has) 1.05f else 1f).scaleY(if (has) 1.05f else 1f).setDuration(120).start()
            v.elevation = if (has) 10f else 0f
        }
    }

    /** Shows apps[offset…] in the places. Only the visible places hold views, so long lists stay light. */
    private fun bind() {
        var n = 0
        val spare = listOf(
            Triple("all", "كل التطبيقات", R.drawable.ic_grid), Triple("live", "البث", R.drawable.ic_hdmi),
            Triple("settings", "الإعدادات", R.drawable.ic_settings), Triple("gallery", "معرض الواجهات", R.drawable.ic_search),
            Triple("calib", "ضبط الصورة", R.drawable.ic_settings),
        ).filterNot { (it.first == "all" && s.allSlot >= 0) || (it.first == "settings" && s.settingsSlot >= 0) }
        var spareUsed = 0
        slotViews.forEachIndexed { i, f ->
            if (i == s.allSlot || i == s.settingsSlot) return@forEachIndexed
            val app = apps.getOrNull(offset + n)
            n++
            if (f.childCount > 0) f.removeAllViews()
            styleSlot(f)
            if (app == null) {
                // No app for this place: a useful shortcut instead of an empty box.
                val sc = spare.getOrNull(spareUsed++)
                if (sc == null) {
                    f.tag = null; f.contentDescription = null; f.isFocusable = false
                    f.setOnClickListener(null); f.setOnKeyListener(null)
                    return@forEachIndexed
                }
                f.tag = "short:" + sc.first; f.contentDescription = sc.second
                f.addView(LinearLayout(a).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    if (woven) {
                        val sz = (minOf(f.layoutParams.width, f.layoutParams.height) * 0.45f).toInt()
                        addView(ImageView(a).apply { setImageBitmap(Woven.stitch(a, "short:" + sc.first, a.getDrawable(sc.third), sz)) }, LinearLayout.LayoutParams(sz, sz))
                        addView(wovenLabel(sc.second))
                    } else {
                        val sz = (minOf(f.layoutParams.width, f.layoutParams.height) * 0.42f).toInt()
                        val mat = Cards.material(s.key)
                        addView(ImageView(a).apply { setImageBitmap(Woven.render(a, "short:" + sc.first, a.getDrawable(sc.third), sz, mat, s.accent)) }, LinearLayout.LayoutParams(sz, sz))
                        addView(nameText(sc.second, mat))
                    }
                }, LayoutParams(Ui.MATCH, Ui.MATCH))
                f.setOnClickListener { shortcut(sc.first) }
                f.setOnKeyListener(null)
                return@forEachIndexed
            }
            f.tag = "app:" + app.pkg; f.contentDescription = app.label
            val inner = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(Ui.px(10), Ui.px(6), Ui.px(10), Ui.px(6)) }
            if (woven) {
                val w = f.layoutParams.width; val h = f.layoutParams.height
                val res = Woven.symbol(a, app.pkg, app.label)
                inner.addView(ImageView(a).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    if (res != 0) setImageResource(res) else setImageBitmap(Woven.stitch(a, app.pkg, app.icon, (minOf(w, h) * 0.55f).toInt()))
                }, LinearLayout.LayoutParams((w * 0.82f).toInt(), (h * 0.62f).toInt()))
                inner.addView(wovenLabel(app.label), LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP).apply { topMargin = Ui.px(10) })
            } else run {
                val sz = (minOf(f.layoutParams.width, f.layoutParams.height) * 0.5f).toInt()
                val mat = Cards.material(s.key)
                inner.addView(ImageView(a).apply { setImageBitmap(Woven.render(a, app.pkg, app.icon, sz, mat, s.accent)) }, LinearLayout.LayoutParams(sz, sz))
                inner.addView(nameText(app.label, mat), LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP))
            }
            f.addView(inner, LayoutParams(Ui.MATCH, Ui.MATCH))
            f.setOnClickListener { a.press(app) }
            val idx = i
            f.setOnKeyListener { v, code, e -> page(v, idx, code, e) || Layouts.favHandle(a, v, code, e, app) }
        }
    }

    /** Slides the window when moving past the first or the last place. */
    private fun page(v: View, idx: Int, code: Int, e: KeyEvent): Boolean {
        if (e.action != KeyEvent.ACTION_DOWN) return false
        val places = slotViews.indices.filter { it != s.allSlot && it != s.settingsSlot }
        val first = places.first(); val last = places.last()
        val fwd = when (s.nav) { "row" -> code == KeyEvent.KEYCODE_DPAD_RIGHT; "col" -> code == KeyEvent.KEYCODE_DPAD_DOWN
            else -> code == KeyEvent.KEYCODE_DPAD_RIGHT || code == KeyEvent.KEYCODE_DPAD_DOWN }
        val back = when (s.nav) { "row" -> code == KeyEvent.KEYCODE_DPAD_LEFT; "col" -> code == KeyEvent.KEYCODE_DPAD_UP
            else -> code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_UP }
        if (fwd && idx == last && offset + appSlots < apps.size) { offset++; bind(); slotViews[idx].requestFocus(); return true }
        if (back && idx == first && offset > 0) { offset--; bind(); slotViews[idx].requestFocus(); return true }
        return false
    }

    private fun logoPatch(url: String): View = FrameLayout(a).apply {
        addView(MatchUi.logo(a, url, 10).apply { scaleType = ImageView.ScaleType.FIT_CENTER; elevation = 8f },
            LayoutParams(Ui.MATCH, Ui.MATCH).apply { setMargins(Ui.px(6), Ui.px(6), Ui.px(6), Ui.px(6)) })
    }

    private fun namePatch(t: String, big: Boolean = false): TextView = Ui.text(a, if (big) 44f else 32f, Color.WHITE, bold = true).apply {
        text = t; gravity = Gravity.CENTER; maxLines = 1
        // Shrinks to fit its place instead of cutting the time («السبت 15:30»).
        if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(10, (if (big) 44 else 32), 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        background = Ui.box(Color.argb(0xB4, 0x0E, 0x10, 0x18), 30f, if (big) s.accent else 0, if (big) 2f else 0f)
    }

    private fun bar(): View {
        val b = LinearLayout(a).apply {
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = Ui.box(Color.argb(0xF2, 0x0C, 0x0E, 0x14), 30f, Color.argb(0x60, 255, 255, 255), 1.5f)
            setPadding(Ui.px(26), 0, Ui.px(16), 0)
        }
        b.addView(Ui.text(a, 32f, Ui.TEXT, bold = true).apply {
            text = "⚽ " + when (s.kind) { 1 -> "مباريات السبت"; 2 -> "مباريات الأحد"; 3 -> "مباريات الليلة"; else -> "مباريات اليوم" }
        })
        val list = matches.take(4)
        if (list.isEmpty()) {
            b.addView(Ui.text(a, 30f, Ui.TEXT_SOFT).apply { text = "  لا توجد مباريات في هذا اليوم" })
            return b
        }
        val row = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
        list.forEachIndexed { i, m ->
            val item = LinearLayout(a).apply {
                gravity = Gravity.CENTER_VERTICAL; tag = "m:" + m.id; contentDescription = m.home + " ضد " + m.away
                setPadding(Ui.px(14), Ui.px(4), Ui.px(14), Ui.px(4))
                isFocusable = true; isFocusableInTouchMode = true; isClickable = true
                setOnFocusChangeListener { v, has -> v.background = if (has) Ui.box(Color.argb(0x40, 255, 255, 255), 20f, s.accent, 3f) else null }
                setOnClickListener { a.openRajaTv() }
            }
            item.addView(MatchUi.logo(a, m.homeLogo, 46))
            item.addView(Ui.text(a, 28f, Ui.TEXT, bold = true).apply {
                text = m.home + " × " + m.away; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; maxWidth = Ui.px(330); setPadding(Ui.px(10), 0, Ui.px(10), 0)
            })
            item.addView(MatchUi.logo(a, m.awayLogo, 46))
            item.addView(Ui.text(a, 28f, s.accent, bold = true).apply { text = "  " + (if (m.live || m.done) m.score else Dates.hhmm(m.ko)) })
            row.addView(item, LinearLayout.LayoutParams(Ui.WRAP, Ui.MATCH).apply { if (i > 0) marginStart = Ui.px(12) })
        }
        b.addView(HRow(a, row), LinearLayout.LayoutParams(0, Ui.MATCH, 1f).apply { marginStart = Ui.px(20) })
        return b
    }
}
