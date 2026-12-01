package com.raja.sadu

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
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
        // The design is shown exactly as drawn: each drawn place is a real button that opens the app it shows.
        val names = mapOf("raja" to "رجا تيفي", "youtube" to "يوتيوب", "netflix" to "نتفليكس", "shahid" to "شاهد", "downloader" to "داونلودر")
        s.slots.forEach { sl ->
            val f = FrameLayout(a)
            put(f, sl.f)
            f.focusable()
            f.setOnFocusChangeListener { v, has -> v.foreground = if (has) frame(22f) else null }
            if (sl.app == "apps") {
                f.tag = "nav:all"; f.contentDescription = "كل التطبيقات"
                f.setOnClickListener { a.openAllApps() }
                f.setOnKeyListener { v, code, e -> atEdge(v, code, e) }
            } else {
                val app = apps.firstOrNull { Scenes.symbolOf(it.pkg) == sl.app }
                f.tag = "app:" + (app?.pkg ?: sl.app); f.contentDescription = app?.label ?: names[sl.app] ?: sl.app
                f.setOnClickListener {
                    if (app != null) MainActivity.openApp(a, app.pkg, app.label)
                    else android.widget.Toast.makeText(a, "«" + (names[sl.app] ?: sl.app) + "» غير مثبّت على التلفزيون", android.widget.Toast.LENGTH_SHORT).show()
                }
                f.setOnKeyListener { v, code, e -> atEdge(v, code, e) || (app != null && Layouts.favHandle(a, v, code, e, app)) }
            }
        }
        tick()
    }

    private fun View.focusable() { isFocusable = true; isFocusableInTouchMode = true; isClickable = true }

    fun tick() {
        clockText.text = Dates.hhmm(System.currentTimeMillis())
        if (s.dates) { dateText.text = Dates.gregorian(); hijriText.text = Dates.hijri() }
        fillPrayers()
    }

    /** The mark (top, or start for wide places) and the two names (Arabic, then English), both made of the design's
     *  own material: cut, punched, stitched, printed or painted into the place. */
    private fun fill(f: FrameLayout, sl: Slot, sym: String?, app: App?, ar: String?, en: String?) {
        val fw = px(sl.f.w); val fh = px(sl.f.h)
        val wide = fw > fh * 1.9f
        val padV = (fh * 0.07f).toInt(); val padH = (fw * 0.07f).toInt()
        val iw = fw - 2 * padH; val ih = fh - 2 * padV
        val markSize: Int; val nameW: Int; val nameH: Int
        if (wide) { markSize = (ih * 0.86f).toInt(); nameW = iw - markSize - Ui.px(16); nameH = (ih * 0.8f).toInt() }
        else { markSize = minOf((iw * 0.8f).toInt(), (ih * 0.56f).toInt()); nameW = iw; nameH = (ih * 0.40f).toInt() }
        val shape = Material.markShape(a, sym, app?.icon, markSize) ?: Material.nameShape(a, s, (app?.label ?: "?").trim().take(1), null, markSize, markSize)
        val mark = ImageView(a).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setImageBitmap(Material.render(a, s, "m:" + (sym ?: app?.pkg ?: "?"), shape, sl.dark)) }
        val names = ImageView(a).apply { scaleType = ImageView.ScaleType.FIT_CENTER
            setImageBitmap(Material.render(a, s, "n:" + (ar ?: "") + "|" + (en ?: ""), Material.nameShape(a, s, ar, en, nameW.coerceAtLeast(40), nameH.coerceAtLeast(30)), sl.dark)) }
        val box = LinearLayout(a).apply {
            orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = Gravity.CENTER; setPadding(padH, padV, padH, padV)
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        if (wide) {
            box.addView(mark, LinearLayout.LayoutParams(markSize, markSize))
            box.addView(names, LinearLayout.LayoutParams(nameW, nameH).apply { marginStart = Ui.px(16) })
        } else {
            box.addView(mark, LinearLayout.LayoutParams(Ui.MATCH, markSize))
            box.addView(names, LinearLayout.LayoutParams(Ui.MATCH, nameH).apply { topMargin = (ih * 0.03f).toInt() })
        }
        f.addView(box, LayoutParams(Ui.MATCH, Ui.MATCH))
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

    // ---------- verse, hadith and prayer times (shared by every design, dressed in each design's material) ----------

    private class Look(val bg: Drawable?, val ink: Int, val sub: Int, val accent: Int, val onAccent: Int, val font: Typeface)
    private var look: Look? = null

    private fun lumOf(c: Int) = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
    private fun mixC(c: Int, t: Int, f: Float) = Color.rgb((Color.red(c) * (1 - f) + Color.red(t) * f).toInt(),
        (Color.green(c) * (1 - f) + Color.green(t) * f).toInt(), (Color.blue(c) * (1 - f) + Color.blue(t) * f).toInt())

    /** The panel is a piece of the design's own material: a carved/metal plate, a stitched cloth, a printed paper box
     *  or a glass pane; letters are in the design's ink. */
    private fun lookFor(): Look {
        val st = Material.style(s.key)
        val tone = Material.tone(a, s)
        val texRes = s.texture(a)
        val tex = if (texRes != 0) android.graphics.BitmapFactory.decodeResource(a.resources, texRes) else null
        val font = Material.font(a, s)
        return when (st) {
            Material.Style.INK -> {
                val paper = Color.rgb(0xEF, 0xE7, 0xD6); val ink = mixC(tone, Color.BLACK, if (lumOf(tone) > 110) 0.75f else 0.2f)
                Look(frameBox(paper, ink, double = true, dashed = false, tex = null), ink, mixC(ink, paper, 0.3f), ink, paper, font)
            }
            Material.Style.THREAD -> {
                val cloth = mixC(tone, Color.BLACK, 0.55f); val thread = mixC(tone, Color.WHITE, 0.75f)
                Look(frameBox(Color.argb(0xEE, Color.red(cloth), Color.green(cloth), Color.blue(cloth)), thread, double = false, dashed = true, tex = null),
                    thread, mixC(thread, cloth, 0.25f), thread, cloth, font)
            }
            Material.Style.PAINT -> {
                val glass = Color.argb(0xC8, 0x0C, 0x10, 0x1C); val ink = Color.rgb(0xFA, 0xF6, 0xEC)
                val acc = if (lumOf(tone) < 140) mixC(tone, Color.WHITE, 0.4f) else tone
                Look(frameBox(glass, acc, double = false, dashed = false, tex = null), ink, mixC(ink, acc, 0.5f), acc,
                    if (lumOf(acc) > 140) Color.rgb(0x14, 0x10, 0x0A) else Color.WHITE, Ui.arabic(a, true))
            }
            else -> {
                // CARVED or PERFORATED: a plate of the material itself, letters cut into it
                val light = lumOf(tone) > 135
                val ink = if (light) mixC(tone, Color.BLACK, 0.72f) else mixC(tone, Color.WHITE, 0.8f)
                Look(frameBox(tone, mixC(tone, Color.BLACK, 0.45f), double = false, dashed = false, tex = tex), ink, mixC(ink, tone, 0.25f), ink, tone, font)
            }
        }
    }

    private fun frameBox(fill: Int, line: Int, double: Boolean, dashed: Boolean, tex: android.graphics.Bitmap?): Drawable = object : Drawable() {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: Canvas) {
            val r = RectF(bounds); val rad = 20f * Ui.s
            p.style = Paint.Style.FILL; p.pathEffect = null
            if (tex != null) { p.shader = android.graphics.BitmapShader(tex, android.graphics.Shader.TileMode.MIRROR, android.graphics.Shader.TileMode.MIRROR); p.alpha = 245 }
            else { p.shader = null; p.color = fill }
            c.drawRoundRect(r, rad, rad, p); p.shader = null; p.alpha = 255
            p.style = Paint.Style.STROKE
            if (tex != null) {
                // bevel: dark upper-left, lit lower-right
                p.strokeWidth = 4f * Ui.s; p.color = Color.argb(0x90, 0, 0, 0); r.inset(2f * Ui.s, 2f * Ui.s); c.drawRoundRect(r, rad, rad, p)
                p.strokeWidth = 2f * Ui.s; p.color = Color.argb(0x70, 0xFF, 0xF0, 0xD0); r.inset(4f * Ui.s, 4f * Ui.s); c.drawRoundRect(r, rad, rad, p)
                return
            }
            p.color = line
            if (dashed) { p.strokeWidth = 3f * Ui.s; p.pathEffect = android.graphics.DashPathEffect(floatArrayOf(10f * Ui.s, 7f * Ui.s), 0f); r.inset(9f * Ui.s, 9f * Ui.s) }
            else { p.strokeWidth = 3f * Ui.s; r.inset(3f * Ui.s, 3f * Ui.s) }
            c.drawRoundRect(r, rad, rad, p)
            if (double) { p.strokeWidth = 1.5f * Ui.s; r.inset(7f * Ui.s, 7f * Ui.s); c.drawRoundRect(r, rad, rad, p) }
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** Places the verse, the hadith and today's prayers where the design has room, never over an app place. */
    private fun addFaith() {
        val (ay, hd) = Faith.current(a)
        val spot = s.faith ?: autoSpot()
        val lk = if (s.faith != null) Look(null, Color.rgb(0x16, 0x16, 0x16), Color.rgb(0x3A, 0x3A, 0x3A), Color.rgb(0x26, 0x26, 0x26), Color.WHITE, Material.kufi(a)) else lookFor()
        look = lk
        fun block(title: String, body: String, src: String, r: R4, tag: String) {
            val col = LinearLayout(a).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                contentDescription = tag; background = lk.bg
                setPadding(Ui.px(22), Ui.px(10), Ui.px(22), Ui.px(10))
            }
            col.addView(line(title, 24, lk.sub, 0.7f, lk.font)); col.addView(line(body, 46, lk.ink, 1.7f, Material.amiri(a)))
            col.addView(line(src, 24, lk.sub, 0.7f, lk.font))
            put(col, r)
        }
        block("آية قرآنية", "﴿" + ay.text + "﴾", ay.ref, spot.ayah, "ayah:" + ay.text)
        block("حديث نبوي", "«" + hd.text + "»", hd.source, spot.hadith, "hadith:" + hd.text)
        prayerRow.apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER_VERTICAL
            background = lk.bg
            setPadding(Ui.px(22), Ui.px(8), Ui.px(22), Ui.px(8))
        }
        put(prayerRow, spot.prayers)
        fillPrayers()
    }

    private fun line(t: String, sp: Int, color: Int, w: Float, tf: Typeface): TextView = Ui.text(a, sp.toFloat(), color, bold = true).apply {
        text = t; gravity = Gravity.CENTER; maxLines = 3; textDirection = View.TEXT_DIRECTION_RTL; typeface = tf
        if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(12, sp, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        // letters cut into the plate: a thin lit lip under light-on-dark letters, a soft shade under dark ones
        if (lumOf(color) > 140) setShadowLayer(2f, 0f, 2f, Color.argb(0xC0, 0, 0, 0)) else setShadowLayer(1.5f, 0f, 1.5f, Color.argb(0x90, 0xFF, 0xFF, 0xFF))
        layoutParams = LinearLayout.LayoutParams(Ui.MATCH, 0, w)
    }

    private var shownNext = -2

    /** The five prayers of the chosen city; the next one carries a fixed mark in the design's ink. */
    private fun fillPrayers() {
        val lk = look ?: return
        val d = Faith.prayers(a)
        if (d.next == shownNext && prayerRow.childCount > 0) return
        shownNext = d.next
        prayerRow.removeAllViews()
        prayerRow.addView(Ui.text(a, 28f, lk.ink, bold = true).apply {
            text = "مواقيت الصلاة\n" + d.city; gravity = Gravity.CENTER; maxLines = 2; typeface = lk.font
            if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(12, 28, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        }, LinearLayout.LayoutParams(0, Ui.MATCH, 1.3f))
        d.names.forEachIndexed { i, n ->
            val next = i == d.next
            val cell = LinearLayout(a).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                contentDescription = (if (next) "next:" else "prayer:") + n + " " + d.times[i]
                if (next) background = Ui.box(lk.accent, 16f, lk.ink, 2f)
                setPadding(Ui.px(6), Ui.px(2), Ui.px(6), Ui.px(2))
            }
            val c = if (next) lk.onAccent else lk.ink
            cell.addView(Ui.text(a, 26f, c, bold = true).apply { text = if (next) "$n • القادمة" else n; gravity = Gravity.CENTER; maxLines = 1; typeface = lk.font
                if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(11, 26, 1, android.util.TypedValue.COMPLEX_UNIT_SP) },
                LinearLayout.LayoutParams(Ui.MATCH, 0, 1f))
            cell.addView(Ui.text(a, 32f, c, bold = true).apply { text = d.times[i]; gravity = Gravity.CENTER; maxLines = 1; typeface = lk.font
                if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(11, 32, 1, android.util.TypedValue.COMPLEX_UNIT_SP) },
                LinearLayout.LayoutParams(Ui.MATCH, 0, 1.15f))
            prayerRow.addView(cell, LinearLayout.LayoutParams(0, Ui.MATCH, 1f).apply { marginStart = Ui.px(8) })
        }
    }

    /** The largest free area of the design (above, below, beside the app places), split into verse, hadith, prayers. */
    private fun autoSpot(): FaithSpot {
        val l = s.slots.minOf { it.f.l }; val t = s.slots.minOf { it.f.t }
        val r = s.slots.maxOf { it.f.r }; val b = s.slots.maxOf { it.f.b }
        val top = minOf(1080, s.clock.b + 12)
        val cands = listOf(
            R4(64, top, 1856, t - 16), R4(64, b + 14, 1856, 1040),
            R4(64, top, l - 16, 1040), R4(r + 16, top, 1856, 1040),
        ).filter { it.w >= 420 && it.h >= 150 }
        val c = cands.maxByOrNull { minOf(it.w, it.h * 3).toLong() * it.h } ?: R4(64, top, 1856, minOf(1040, top + 220))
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
