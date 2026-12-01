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
 * An approved design as the home screen. The emptied picture fills the screen; each app place is a real button
 * over the picture's own place. RAJA TV, YouTube, Netflix and Shahid show the design's own symbol for them (ink,
 * embroidery, engraving…); any other app shows its real icon, in its own colours and proportions, on a local plate,
 * with its name in the design's ink. Places never move: the arrows only move the frame, and the apps that do
 * not fit open from «كل التطبيقات».
 */
class SceneView(
    private val a: MainActivity,
    private val s: Scene,
    private val apps: List<App>,
    @Suppress("UNUSED_PARAMETER") matches: List<Match>,
) : FrameLayout(a) {

    private val W = 1920f * Ui.s
    private val k = W / 1920f
    private val slotViews = ArrayList<FrameLayout>()
    private val clockText = Ui.text(a, 44f, s.clockInk, bold = true)
    private val GOLD = Color.rgb(0xFF, 0xC9, 0x4A)

    private fun px(v: Int) = (v * k).toInt()

    private fun put(v: View, r: R4, parent: FrameLayout = this, origin: R4? = null) {
        val lp = LayoutParams(px(r.w), px(r.h)).apply { leftMargin = px(r.l - (origin?.l ?: 0)); topMargin = px(r.t - (origin?.t ?: 0)) }
        parent.addView(v, lp)
    }

    init {
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        clipChildren = false
        contentDescription = "scene:" + s.key
        addView(ImageView(a).apply { setImageResource(s.image(a)); scaleType = ImageView.ScaleType.FIT_XY },
            LayoutParams(W.toInt(), (1080 * k).toInt()))
        // Live clock where the design shows the time.
        clockText.gravity = Gravity.CENTER
        clockText.maxLines = 1
        if (android.os.Build.VERSION.SDK_INT >= 26) clockText.setAutoSizeTextTypeUniformWithConfiguration(14, 60, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        if (s.clockBlank != null) put(ImageView(a).apply { setImageResource(s.res(a, s.clockBlank)); scaleType = ImageView.ScaleType.FIT_XY }, s.clock)
        put(clockText, R4(s.clock.l, s.clock.t, s.clock.r, s.clock.t + minOf(s.clock.h, 90)))
        // Settings, next to the clock.
        val gs = 70
        put(ImageView(a).apply {
            setImageDrawable(a.getDrawable(R.drawable.ic_settings)?.mutate()?.apply { setTint(s.clockInk) })
            setPadding(Ui.px(14), Ui.px(14), Ui.px(14), Ui.px(14))
            tag = "nav:settings"; contentDescription = "الإعدادات"
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true
            setOnFocusChangeListener { v, has -> v.foreground = if (has) edge(35f) else null }
            setOnClickListener { a.startActivity(Intent(a, SettingsActivity::class.java)) }
        }, R4(s.clock.l - gs - 16, s.clock.t + 10, s.clock.l - 16, s.clock.t + 10 + gs))
        // «كل التطبيقات» for designs that have no place for it: the rest of the apps open from here.
        if (s.allSlot < 0) put(Ui.text(a, 28f, s.clockInk, bold = true).apply {
            text = "كل التطبيقات"; gravity = Gravity.CENTER; tag = "nav:all"; contentDescription = "كل التطبيقات"
            background = Ui.box(Color.argb(0x8C, 0, 0, 0), 30f)
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true
            setOnFocusChangeListener { v, has -> v.foreground = if (has) edge(30f) else null }
            setOnClickListener { a.openAllApps() }
        }, R4(s.clock.l - 86 - 250, s.clock.t + 12, s.clock.l - 96, s.clock.t + 72))
        // App places.
        s.slots.forEachIndexed { i, sl ->
            val f = FrameLayout(a).apply { clipChildren = false }
            slotViews.add(f)
            put(f, sl.f)
            style(f)
            if (i == s.allSlot) {
                f.tag = "nav:all"; f.contentDescription = "كل التطبيقات"
                // A design with its symbols printed already shows «التطبيقات» in this place.
                if (!s.printed) put(ImageView(a).apply { setImageResource(s.glyph(a, "apps", sl)); scaleType = ImageView.ScaleType.FIT_CENTER }, sl.b, f, sl.f)
                f.setOnClickListener { a.openAllApps() }
            }
        }
        bind()
        tick()
    }

    fun tick() { clockText.text = Dates.hhmm(System.currentTimeMillis()) }

    /** The chosen place: its edge lights up (gold with a dark rim), the symbol itself is left untouched. */
    private fun style(f: FrameLayout) {
        f.isFocusable = true; f.isFocusableInTouchMode = true; f.isClickable = true
        f.setOnFocusChangeListener { v, has -> v.foreground = if (has) edge(22f) else null }
    }

    private fun edge(radius: Float): Drawable = object : Drawable() {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        override fun draw(c: Canvas) {
            val r = RectF(bounds); val rad = radius * Ui.s
            p.color = Color.argb(0xB0, 0x06, 0x0C, 0x1E); p.strokeWidth = 12f * Ui.s
            r.inset(6f * Ui.s, 6f * Ui.s); c.drawRoundRect(r, rad, rad, p)
            p.color = GOLD; p.strokeWidth = 6f * Ui.s
            c.drawRoundRect(r, rad, rad, p)
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** Shows apps[offset…] in the places, in the user's order. */
    private fun bind() {
        var n = 0
        slotViews.forEachIndexed { i, f ->
            if (i == s.allSlot) return@forEachIndexed
            val sl = s.slots[i]
            val app = apps.getOrNull(n)
            n++
            f.removeAllViews()
            if (app == null) {
                f.tag = null; f.contentDescription = null; f.isFocusable = false
                f.setOnClickListener(null); f.setOnKeyListener(null)
                if (s.printed) put(ImageView(a).apply { setImageResource(s.res(a, sl.blank)); scaleType = ImageView.ScaleType.FIT_XY }, sl.b, f, sl.f)
                return@forEachIndexed
            }
            f.isFocusable = true
            f.tag = "app:" + app.pkg; f.contentDescription = app.label
            val area = FrameLayout(a)
            put(area, sl.b, f, sl.f)
            val sym = Scenes.symbolOf(app.pkg)
            if (s.printed) {
                // The picture already shows this place's own app; another app first covers it with the
                // place's empty material, then draws its own symbol cut from this design.
                if (sym == sl.app) { wire(f, i, app); return@forEachIndexed }
                area.addView(ImageView(a).apply { setImageResource(s.res(a, sl.blank)); scaleType = ImageView.ScaleType.FIT_XY },
                    LayoutParams(Ui.MATCH, Ui.MATCH))
            }
            val res = if (sym != null) s.glyph(a, sym, sl) else 0
            if (res != 0) {
                area.addView(ImageView(a).apply { setImageResource(res); scaleType = ImageView.ScaleType.FIT_CENTER },
                    LayoutParams(Ui.MATCH, Ui.MATCH))
            } else area.addView(realIcon(app, sl), LayoutParams(Ui.MATCH, Ui.MATCH))
            wire(f, i, app)
        }
    }

    /** At the last place in a direction the selection simply stays; nothing moves, scrolls or slides. */
    private fun atEdge(v: View, code: Int, e: KeyEvent): Boolean {
        if (e.action != KeyEvent.ACTION_DOWN) return false
        val dir = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> View.FOCUS_LEFT; KeyEvent.KEYCODE_DPAD_RIGHT -> View.FOCUS_RIGHT
            KeyEvent.KEYCODE_DPAD_UP -> View.FOCUS_UP; KeyEvent.KEYCODE_DPAD_DOWN -> View.FOCUS_DOWN
            else -> return false
        }
        val next = v.focusSearch(dir)
        return next == null || !isDescendant(next)
    }

    private fun isDescendant(x: View): Boolean {
        var p: android.view.ViewParent? = x.parent
        while (p != null) { if (p === this) return true; p = p.parent }
        return false
    }

    private fun wire(f: FrameLayout, idx: Int, app: App) {
        f.setOnClickListener { a.press(app) }
        f.setOnKeyListener { v, code, e -> atEdge(v, code, e) || Layouts.favHandle(a, v, code, e, app) }
    }

    /** Any other app: its real icon (not recoloured, not stretched) on a plate, and its name in the design's ink. */
    private fun realIcon(app: App, sl: Slot): View {
        val bw = px(sl.b.w); val bh = px(sl.b.h)
        val wide = bw > bh * 1.6f
        val box = LinearLayout(a).apply {
            orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val size = if (wide) (bh * 0.78f).toInt() else (minOf(bw * 0.62f, bh * 0.58f)).toInt()
        val plate = FrameLayout(a).apply {
            background = Ui.box(Color.rgb(0xF6, 0xF2, 0xE8), 14f * size / Ui.px(100), Color.argb(0x50, 0, 0, 0), 1f)
            elevation = 6f
        }
        val icon = app.icon
        if (icon != null) {
            val pad = (size * 0.12f).toInt()
            plate.addView(ImageView(a).apply { setImageDrawable(icon); scaleType = ImageView.ScaleType.FIT_CENTER },
                LayoutParams(Ui.MATCH, Ui.MATCH).apply { setMargins(pad, pad, pad, pad) })
        } else {
            plate.addView(Ui.text(a, 60f, Color.rgb(0x14, 0x1C, 0x30), bold = true).apply {
                text = app.label.trim().take(1); gravity = Gravity.CENTER
            }, LayoutParams(Ui.MATCH, Ui.MATCH))
        }
        box.addView(plate, LinearLayout.LayoutParams(size, size))
        val name = Ui.text(a, 40f, sl.ink, bold = true).apply {
            text = app.label; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER
            if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(16, 44, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            setShadowLayer(4f, 0f, 1f, if (sl.darkBg) Color.argb(0xC0, 0, 0, 0) else Color.argb(0x60, 255, 255, 255))
        }
        if (wide) box.addView(name, LinearLayout.LayoutParams(0, (bh * 0.7f).toInt(), 1f).apply { marginStart = Ui.px(14) })
        else box.addView(name, LinearLayout.LayoutParams(Ui.MATCH, (bh * 0.3f).toInt()).apply { topMargin = Ui.px(6) })
        return box
    }
}
