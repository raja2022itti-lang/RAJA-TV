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

    fun tick() { clockText.text = Dates.hhmm(System.currentTimeMillis()) }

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
            background = Ui.box(if (sl.dark) Color.argb(0x8C, 0, 0, 0) else Color.argb(0xB4, 0xFF, 0xFB, 0xF2), 16f)
            setPadding(Ui.px(10), Ui.px(2), Ui.px(10), Ui.px(4))
        }
        val ink = if (sl.dark) Color.rgb(0xFA, 0xF4, 0xE6) else Color.rgb(0x16, 0x12, 0x10)
        if (ar != null) names.addView(nameLine(ar, 40, ink, rtl = true))
        if (en != null) names.addView(nameLine(en, if (ar == null) 40 else 30, ink, rtl = false))
        val lp = if (wide) LinearLayout.LayoutParams(0, (fh * 0.78f).toInt(), 1f).apply { marginStart = Ui.px(12) }
        else LinearLayout.LayoutParams(Ui.MATCH, 0, 1f).apply { topMargin = Ui.px(6) }
        box.addView(names, lp)
        f.addView(box, LayoutParams(Ui.MATCH, Ui.MATCH))
    }

    private fun nameLine(t: String, sp: Int, color: Int, rtl: Boolean): TextView = Ui.text(a, sp.toFloat(), color, bold = true).apply {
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
}
