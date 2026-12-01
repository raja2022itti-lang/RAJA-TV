package com.raja.sadu

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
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
 * An approved design as the home screen. The emptied picture fills the screen; each place is a real button that
 * shows its app's mark in the design's material and the app's name in Arabic (first line) and English (second).
 * Places never move: the arrows only move the frame; the apps that do not fit open from «كل التطبيقات».
 */
class SceneView(
    private val a: MainActivity,
    private val s: Scene,
    private val apps: List<App>,
    @Suppress("UNUSED_PARAMETER") matches: List<Match>,
) : FrameLayout(a) {

    private val W = 1920f * Ui.s
    private val k = W / 1920f
    private val clockText = Ui.text(a, 44f, s.clockInk, bold = true)
    private val GOLD = Color.rgb(0xFF, 0xC9, 0x4A)
    private val dateText = Ui.text(a, 26f, s.clockInk, bold = true)
    private val hijriText = Ui.text(a, 26f, s.clockInk, bold = true)
    private val prayerRow = LinearLayout(a)

    private fun px(v: Int) = (v * k).toInt()

    private fun put(v: View, r: R4) {
        addView(v, LayoutParams(px(r.w), px(r.h)).apply { leftMargin = px(r.l); topMargin = px(r.t) })
    }

    init {
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        contentDescription = "scene:" + s.key
        addView(ImageView(a).apply { setImageResource(s.image(a)); scaleType = ImageView.ScaleType.FIT_XY },
            LayoutParams(W.toInt(), (1080 * k).toInt()))
        clockText.gravity = Gravity.CENTER
        clockText.maxLines = 1
        clockText.setShadowLayer(6f, 0f, 2f, Color.argb(0xA0, 0, 0, 0))
        if (android.os.Build.VERSION.SDK_INT >= 26) clockText.setAutoSizeTextTypeUniformWithConfiguration(14, 60, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        put(clockText, R4(s.clock.l, s.clock.t, s.clock.r, s.clock.t + minOf(s.clock.h, 90)))
        if (s.dates) {
            put(dateText.apply { gravity = Gravity.CENTER; maxLines = 1 }, R4(s.clock.l - 120, s.clock.b, s.clock.r, s.clock.b + 44))
            put(hijriText.apply { gravity = Gravity.CENTER; maxLines = 1 }, R4(s.clock.l - 120, s.clock.b + 44, s.clock.r, s.clock.b + 88))
        }
        val gs = 70
        put(ImageView(a).apply {
            setImageDrawable(a.getDrawable(R.drawable.ic_settings)?.mutate()?.apply { setTint(s.clockInk) })
            setPadding(Ui.px(14), Ui.px(14), Ui.px(14), Ui.px(14))
            tag = "nav:settings"; contentDescription = "الإعدادات"
            focusable()
            setOnFocusChangeListener { v, has -> v.foreground = if (has) frame(35f) else null }
            setOnClickListener { a.startActivity(Intent(a, SettingsActivity::class.java)) }
        }, R4(s.clock.l - gs - 16, s.clock.t + 10, s.clock.l - 16, s.clock.t + 10 + gs))
        if (s.allSlot < 0) put(Ui.text(a, 28f, Color.WHITE, bold = true).apply {
            text = "كل التطبيقات"; gravity = Gravity.CENTER; tag = "nav:all"; contentDescription = "كل التطبيقات"
            background = Ui.box(Color.argb(0x8C, 0, 0, 0), 30f)
            focusable()
            setOnFocusChangeListener { v, has -> v.foreground = if (has) frame(30f) else null }
            setOnClickListener { a.openAllApps() }
        }, R4(s.clock.l - 86 - 250, s.clock.t + 12, s.clock.l - 96, s.clock.t + 72))
        addFaith()
        var n = 0
        s.slots.forEachIndexed { i, sl ->
            val f = FrameLayout(a)
            put(f, sl.f)
            f.setOnFocusChangeListener { v, has -> v.foreground = if (has) frame(22f) else null }
            if (i == s.allSlot) {
                f.focusable(); f.tag = "nav:all"; f.contentDescription = "كل التطبيقات"
                fill(f, sl, s.symbol(a, "apps", sl), null, "كل التطبيقات", "All Apps")
                f.setOnClickListener { a.openAllApps() }
                f.setOnKeyListener { v, code, e -> atEdge(v, code, e) }
                return@forEachIndexed
            }
            val app = apps.getOrNull(n++) ?: return@forEachIndexed
            f.focusable(); f.tag = "app:" + app.pkg; f.contentDescription = app.label
            val sym = Scenes.symbolOf(app.pkg)
            fill(f, sl, if (sym != null) s.symbol(a, sym, sl) else 0, app, Names.arOnly(app.label),
                app.en ?: app.label.takeIf { Names.arOnly(it) == null })
            f.setOnClickListener { a.press(app) }
            f.setOnKeyListener { v, code, e -> atEdge(v, code, e) || Layouts.favHandle(a, v, code, e, app) }
        }
        tick()
    }

    private fun View.focusable() { isFocusable = true; isFocusableInTouchMode = true; isClickable = true }

    fun tick() {
        clockText.text = Dates.hhmm(System.currentTimeMillis())
        if (s.dates) { dateText.text = Dates.gregorian(); hijriText.text = Dates.hijri() }
        fillPrayers()
    }

    /** The mark (top, or start for wide places) and the two names (Arabic, then English). */
    private fun fill(f: FrameLayout, sl: Slot, symRes: Int, app: App?, ar: String?, en: String?) {
        val fw = px(sl.f.w); val fh = px(sl.f.h)
        val wide = fw > fh * 1.9f
        val box = LinearLayout(a).apply {
            orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val pv = (fh * 0.06f).toInt(); val ph = (fw * 0.05f).toInt()
            setPadding(ph, pv, ph, pv)
        }
        val mark = ImageView(a).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        val markSize = if (wide) (fh * 0.82f).toInt() else minOf((fw * 0.82f).toInt(), (fh * 0.56f).toInt())
        when {
            symRes != 0 -> mark.setImageResource(symRes)
            app != null -> {
                val bmp = Emblem.draw(a, s, app.pkg, app.icon, markSize)
                if (bmp != null) mark.setImageBitmap(bmp) else mark.setImageDrawable(app.icon ?: letter(app.label, sl))
            }
        }
        if (wide) box.addView(mark, LinearLayout.LayoutParams((fw * 0.34f).toInt(), markSize))
        else box.addView(mark, LinearLayout.LayoutParams(Ui.MATCH, markSize))
        val names = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(Ui.px(6), Ui.px(2), Ui.px(6), Ui.px(4))
        }
        val ink = if (sl.dark) Color.rgb(0xFA, 0xF4, 0xE6) else Color.rgb(0x16, 0x12, 0x10)
        if (ar != null) names.addView(nameLine(ar, 42, ink, rtl = true, dark = sl.dark))
        if (en != null) names.addView(nameLine(en, if (ar == null) 42 else 30, ink, rtl = false, dark = sl.dark))
        val lp = if (wide) LinearLayout.LayoutParams(0, (fh * 0.78f).toInt(), 1f).apply { marginStart = Ui.px(12) }
        else LinearLayout.LayoutParams(Ui.MATCH, 0, 1f).apply { topMargin = Ui.px(6) }
        box.addView(names, lp)
        f.addView(box, LayoutParams(Ui.MATCH, Ui.MATCH))
    }

    /** A name cut into the place's material: light letters with a dark cut below them (or the reverse). */
    private fun nameLine(t: String, sp: Int, color: Int, rtl: Boolean, dark: Boolean): TextView = Ui.text(a, sp.toFloat(), color, bold = true).apply {
        if (dark) setShadowLayer(3f, 0f, 3f * Ui.s, Color.argb(0xF0, 0, 0, 0)) else setShadowLayer(2f, 0f, 2f * Ui.s, Color.argb(0xD0, 0xFF, 0xFF, 0xFF))
        text = t; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER
        textDirection = if (rtl) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        if (!rtl) typeface = Ui.latin(a)
        if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(14, sp, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        layoutParams = LinearLayout.LayoutParams(Ui.MATCH, 0, if (rtl) 1.15f else 1f)
    }

    /** When no picture of the app can be loaded: a readable letter from its name. */
    private fun letter(name: String, sl: Slot): Drawable = object : Drawable() {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
        override fun draw(c: Canvas) {
            val r = bounds; val sz = minOf(r.width(), r.height()).toFloat()
            p.color = if (sl.dark) Color.rgb(0xFA, 0xF4, 0xE6) else Color.rgb(0x16, 0x12, 0x10)
            p.textSize = sz * 0.7f
            c.drawText(name.trim().take(1), r.exactCenterX(), r.exactCenterY() + sz * 0.25f, p)
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** The selection: a clear gold frame with a dark rim on the place's edge; nothing else changes. */
    private fun frame(radius: Float): Drawable = object : Drawable() {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        override fun draw(c: Canvas) {
            val r = RectF(bounds); val rad = radius * Ui.s
            r.inset(6f * Ui.s, 6f * Ui.s)
            p.color = Color.argb(0xC0, 0x06, 0x0C, 0x1E); p.strokeWidth = 13f * Ui.s; c.drawRoundRect(r, rad, rad, p)
            p.color = GOLD; p.strokeWidth = 7f * Ui.s; c.drawRoundRect(r, rad, rad, p)
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** At the last place in a direction the selection simply stays; nothing moves, scrolls or slides. */
    private fun atEdge(v: View, code: Int, e: KeyEvent): Boolean {
        if (e.action != KeyEvent.ACTION_DOWN) return false
        val dir = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> View.FOCUS_LEFT; KeyEvent.KEYCODE_DPAD_RIGHT -> View.FOCUS_RIGHT
            KeyEvent.KEYCODE_DPAD_UP -> View.FOCUS_UP; KeyEvent.KEYCODE_DPAD_DOWN -> View.FOCUS_DOWN
            else -> return false
        }
        val next = v.focusSearch(dir) ?: return true
        var p: android.view.ViewParent? = next.parent
        while (p != null) { if (p === this) return false; p = p.parent }
        return true
    }

    // ---------- verse, hadith and prayer times (shared by every design) ----------

    private var faithDark = false

    /** Colours taken from the design: the panel is the scene's own colour under it, the accent its material. */
    private class Pal(val panel: Int, val ink: Int, val sub: Int, val accent: Int, val onAccent: Int)
    private var pal: Pal? = null

    private fun palette(r: R4): Pal {
        val opt = android.graphics.BitmapFactory.Options().apply { inSampleSize = 8 }
        val bmp = android.graphics.BitmapFactory.decodeResource(a.resources, s.image(a), opt)
        fun avg(b: android.graphics.Bitmap?, rr: R4?): Int {
            if (b == null) return Color.DKGRAY
            val x0 = if (rr == null) 0 else (rr.l * b.width / 1920).coerceIn(0, b.width - 1)
            val y0 = if (rr == null) 0 else (rr.t * b.height / 1080).coerceIn(0, b.height - 1)
            val x1 = if (rr == null) b.width else (rr.r * b.width / 1920).coerceIn(x0 + 1, b.width)
            val y1 = if (rr == null) b.height else (rr.b * b.height / 1080).coerceIn(y0 + 1, b.height)
            var rs = 0L; var gs = 0L; var bs = 0L; var n = 0
            for (y in y0 until y1) for (x in x0 until x1) { val c = b.getPixel(x, y); rs += Color.red(c); gs += Color.green(c); bs += Color.blue(c); n++ }
            return if (n == 0) Color.DKGRAY else Color.rgb((rs / n).toInt(), (gs / n).toInt(), (bs / n).toInt())
        }
        val base = avg(bmp, r)
        val tr = s.texture(a)
        val accent = if (tr != 0) avg(android.graphics.BitmapFactory.decodeResource(a.resources, tr), null) else GOLD
        fun lum(c: Int) = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
        fun mix(c: Int, t: Int, f: Float) = Color.rgb((Color.red(c) * (1 - f) + Color.red(t) * f).toInt(), (Color.green(c) * (1 - f) + Color.green(t) * f).toInt(), (Color.blue(c) * (1 - f) + Color.blue(t) * f).toInt())
        val light = lum(base) > 150
        val panel = if (light) mix(base, Color.WHITE, 0.55f) else mix(base, Color.BLACK, 0.62f)
        val ink = if (light) mix(base, Color.BLACK, 0.88f) else mix(base, Color.WHITE, 0.92f)
        // The accent must stand out from the panel: push it brighter on dark panels, deeper on light ones.
        var acc = accent
        if (!light && lum(acc) < 150) acc = mix(acc, Color.WHITE, 0.45f)
        if (light && lum(acc) > 120) acc = mix(acc, Color.BLACK, 0.45f)
        val sub = mix(ink, acc, 0.55f)
        val onAcc = if (lum(acc) > 140) Color.rgb(0x14, 0x10, 0x0A) else Color.WHITE
        bmp?.recycle()
        return Pal(Color.argb(0xD8, Color.red(panel), Color.green(panel), Color.blue(panel)), ink, sub, acc, onAcc)
    }

    /** Places the verse, the hadith and today's prayers where the design has room, never over an app place. */
    private fun addFaith() {
        val (ay, hd) = Faith.current(a)
        val spot = s.faith ?: autoSpot()
        faithDark = spot.darkText
        val pl = if (s.faith != null) Pal(0, Color.rgb(0x16, 0x16, 0x16), Color.rgb(0x3A, 0x3A, 0x3A), Color.rgb(0x2A, 0x2A, 0x2A), Color.WHITE)
            else palette(R4(spot.hadith.l, spot.ayah.t, spot.ayah.r, spot.prayers.b))
        pal = pl
        val ink = pl.ink; val sub = pl.sub
        fun block(title: String, body: String, src: String, r: R4, tag: String) {
            val col = LinearLayout(a).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                contentDescription = tag
                if (s.faith == null) background = Ui.box(pl.panel, 22f, pl.accent, 2.5f)
                setPadding(Ui.px(14), Ui.px(6), Ui.px(14), Ui.px(6))
            }
            col.addView(line(title, 26, sub, 0.7f)); col.addView(line(body, 46, ink, 1.6f)); col.addView(line(src, 26, sub, 0.7f))
            put(col, r)
        }
        block("آية قرآنية", "﴿" + ay.text + "﴾", ay.ref, spot.ayah, "ayah:" + ay.text)
        block("حديث نبوي", "«" + hd.text + "»", hd.source, spot.hadith, "hadith:" + hd.text)
        prayerRow.apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER_VERTICAL
            if (s.faith == null) background = Ui.box(pl.panel, 22f, pl.accent, 2.5f)
            setPadding(Ui.px(16), Ui.px(4), Ui.px(16), Ui.px(4))
        }
        put(prayerRow, spot.prayers)
        fillPrayers()
    }

    private fun line(t: String, sp: Int, color: Int, w: Float): TextView = Ui.text(a, sp.toFloat(), color, bold = true).apply {
        text = t; gravity = Gravity.CENTER; maxLines = 2; textDirection = View.TEXT_DIRECTION_RTL
        if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(14, sp, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        val lt = (Color.red(color) * 30 + Color.green(color) * 59 + Color.blue(color) * 11) / 100 > 140
        if (lt) setShadowLayer(3f, 0f, 2f, Color.argb(0xB0, 0, 0, 0)) else setShadowLayer(2f, 0f, 1.5f, Color.argb(0x90, 0xFF, 0xFF, 0xFF))
        layoutParams = LinearLayout.LayoutParams(Ui.MATCH, 0, w)
    }

    private var shownNext = -2

    /** The five prayers of the chosen city; the next one carries a fixed gold mark. */
    private fun fillPrayers() {
        val d = Faith.prayers(a)
        if (d.next == shownNext && prayerRow.childCount > 0) return
        shownNext = d.next
        prayerRow.removeAllViews()
        val pl = pal ?: return
        val ink = pl.ink
        prayerRow.addView(Ui.text(a, 28f, ink, bold = true).apply {
            text = "مواقيت الصلاة • " + d.city; gravity = Gravity.CENTER; maxLines = 2
            if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(14, 28, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        }, LinearLayout.LayoutParams(0, Ui.MATCH, 1.3f))
        d.names.forEachIndexed { i, n ->
            val next = i == d.next
            val cell = LinearLayout(a).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                contentDescription = (if (next) "next:" else "prayer:") + n + " " + d.times[i]
                if (next) background = Ui.box(pl.accent, 18f, pl.ink, 2f)
                setPadding(Ui.px(6), Ui.px(2), Ui.px(6), Ui.px(2))
            }
            val c = if (next) pl.onAccent else ink
            cell.addView(Ui.text(a, 26f, c, bold = true).apply { text = if (next) "$n ◂ القادمة" else n; gravity = Gravity.CENTER; maxLines = 1
                if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(12, 26, 1, android.util.TypedValue.COMPLEX_UNIT_SP) },
                LinearLayout.LayoutParams(Ui.MATCH, 0, 1f))
            cell.addView(Ui.text(a, 30f, c, bold = true).apply { text = d.times[i]; gravity = Gravity.CENTER; maxLines = 1
                if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(12, 30, 1, android.util.TypedValue.COMPLEX_UNIT_SP) },
                LinearLayout.LayoutParams(Ui.MATCH, 0, 1.1f))
            prayerRow.addView(cell, LinearLayout.LayoutParams(0, Ui.MATCH, 1f).apply { marginStart = Ui.px(8) })
        }
    }

    /** The largest free area of the design (above, below, beside the app places), split into verse, hadith, prayers. */
    private fun autoSpot(): FaithSpot {
        val l = s.slots.minOf { it.f.l }; val t = s.slots.minOf { it.f.t }
        val r = s.slots.maxOf { it.f.r }; val b = s.slots.maxOf { it.f.b }
        val top = minOf(1080, s.clock.b + 12)
        val cands = listOf(
            R4(30, top, 1890, t - 16), R4(30, b + 14, 1890, 1066),
            R4(24, top, l - 16, 1060), R4(r + 16, top, 1896, 1060),
        ).filter { it.w >= 420 && it.h >= 150 }
        val c = cands.maxByOrNull { minOf(it.w, it.h * 3).toLong() * it.h } ?: R4(24, top, 1896, minOf(1060, top + 220))
        return if (c.w >= c.h * 2.2f) {
            // wide: verse and hadith side by side, prayers below
            val mid = c.t + (c.h * 0.6f).toInt(); val half = c.l + c.w / 2
            FaithSpot(R4(half + 6, c.t, c.r, mid - 6), R4(c.l, c.t, half - 6, mid - 6), R4(c.l, mid + 4, c.r, c.b), false)
        } else {
            val h3 = c.h / 3
            FaithSpot(R4(c.l, c.t, c.r, c.t + h3 - 6), R4(c.l, c.t + h3, c.r, c.t + 2 * h3 - 6), R4(c.l, c.t + 2 * h3, c.r, c.b), false)
        }
    }
}
