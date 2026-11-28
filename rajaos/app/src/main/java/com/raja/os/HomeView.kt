package com.raja.os

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.format.DateFormat
import android.view.KeyEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.round

/** An app on the home row. */
class AppCard(
    val pkg: String,
    val label: String,
    val icon: Drawable?,
    val banner: Drawable?,
    val color: Int,
    val installed: Boolean = true,
)

/**
 * The RAJA OS home screen, drawn on a 1920×1080 reference canvas and scaled to the screen.
 * Remote: left/right move along the card row (the chosen card slides to the middle and grows),
 * up goes to the section tabs, down comes back to the cards, OK opens.
 */
class HomeView(context: Context) : View(context) {

    interface Listener {
        fun onOpen(card: AppCard)
        fun onTab(index: Int)
    }

    var listener: Listener? = null

    private enum class Area { TABS, CARDS }

    // Reference layout (1920×1080), measured from the approved design.
    private val x0 = 1063f
    private val cy = 618f
    private val bigW = 910f
    private val bigH = 520f
    private val sideW = 330f
    private val sideH = 450f
    private val gap = 18f
    private val radius = 26f

    private val tabs = arrayOf("الرئيسية", "التطبيقات", "التلفزيون المباشر", "الأفلام", "المسلسلات", "المفضلة")
    private val tabX = floatArrayOf(1725f, 1444f, 1106f, 798f, 522f, 237f)

    private val gold = Color.rgb(0xE6, 0xC0, 0x6E)
    private val goldBright = Color.rgb(0xF4, 0xD4, 0x86)
    private val textMain = Color.rgb(0xF2, 0xEE, 0xE6)
    private val textSoft = Color.rgb(0xC9, 0xC2, 0xB6)

    private val latin: Typeface = try {
        Typeface.createFromAsset(context.assets, "fonts/mont.ttf")
    } catch (e: Exception) {
        Typeface.DEFAULT_BOLD
    }
    private val arabicBold: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val arabic: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()
    private val rect = RectF()
    private val tmp = RectF()
    private val src = Rect()

    private val logo: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.logo_badge)
    private val hero: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.hero_rajatv)
    private val icSettings = tinted(R.drawable.ic_settings)
    private val icWifi = tinted(R.drawable.ic_wifi)
    private val icBell = tinted(R.drawable.ic_bell)

    private val bgShader = LinearGradient(
        0f, 0f, 0f, 1080f,
        intArrayOf(Color.rgb(0x1C, 0x1C, 0x1F), Color.rgb(0x13, 0x13, 0x15), Color.rgb(0x0B, 0x0B, 0x0C)),
        floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
    )
    private val glowShader = RadialGradient(
        x0, cy + 40f, 760f,
        Color.argb(0x26, 0xE6, 0xC0, 0x6E), Color.argb(0, 0xE6, 0xC0, 0x6E), Shader.TileMode.CLAMP,
    )

    private var area = Area.CARDS
    private var tabIndex = 0
    private var tabFocus = 0
    private var target = 0
    private var focusF = 0f
    private var anim: ValueAnimator? = null

    private var timeStr = ""
    private var dateStr = ""

    var online = true
        set(v) { if (field != v) { field = v; invalidate() } }

    var cards: List<AppCard> = emptyList()
        set(v) {
            val keep = cards.getOrNull(current())?.pkg
            field = v
            var idx = v.indexOfFirst { it.pkg == keep }
            if (idx < 0) idx = v.indexOfFirst { it.pkg == MainActivity.RAJA_TV }.coerceAtLeast(0)
            anim?.cancel()
            target = idx
            focusF = idx.toFloat()
            invalidate()
        }

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        tick()
    }

    private fun tinted(res: Int): Drawable =
        context.getDrawable(res)!!.mutate().apply { setTint(textMain) }

    /** Refresh the clock and date from the device. */
    fun tick() {
        val c = Calendar.getInstance()
        val h = c.get(Calendar.HOUR_OF_DAY)
        val m = c.get(Calendar.MINUTE)
        val hh = if (DateFormat.is24HourFormat(context)) h else (if (h % 12 == 0) 12 else h % 12)
        timeStr = String.format(java.util.Locale.US, "%02d:%02d", hh, m)
        dateStr = DAYS[c.get(Calendar.DAY_OF_WEEK) - 1] + " " + c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(Calendar.MONTH)]
        invalidate()
    }

    /** Back to the cards with RAJA TV in the middle (Home pressed again). */
    fun resetFocus() {
        area = Area.CARDS
        tabIndex = 0
        val idx = cards.indexOfFirst { it.pkg == MainActivity.RAJA_TV }
        if (idx >= 0 && cards.isNotEmpty() && idx != current()) {
            anim?.cancel()
            target = idx
            focusF = idx.toFloat()
        }
        invalidate()
    }

    private fun current(): Int {
        val n = cards.size
        if (n == 0) return 0
        return ((target % n) + n) % n
    }

    private fun move(delta: Int) {
        if (cards.size < 2) return
        target += delta
        anim?.cancel()
        anim = ValueAnimator.ofFloat(focusF, target.toFloat()).apply {
            duration = 320
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener { focusF = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                if (area == Area.CARDS) move(1) else if (tabFocus < tabs.size - 1) { tabFocus++; invalidate() }
                return true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (area == Area.CARDS) move(-1) else if (tabFocus > 0) { tabFocus--; invalidate() }
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (area == Area.CARDS) { area = Area.TABS; tabFocus = tabIndex; invalidate() }
                return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (area == Area.TABS) { area = Area.CARDS; invalidate() }
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A -> {
                if (event.repeatCount > 0) return true
                if (area == Area.CARDS) {
                    cards.getOrNull(current())?.let { listener?.onOpen(it) }
                } else {
                    tabIndex = tabFocus
                    invalidate()
                    listener?.onTab(tabIndex)
                }
                return true
            }
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                if (area == Area.TABS) { area = Area.CARDS; invalidate() }
                return true // a home screen never closes
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDraw(c: Canvas) {
        val s = width / 1920f
        if (s <= 0f) return
        val oy = (height / s - 1080f) / 2f
        c.drawColor(Color.rgb(0x12, 0x12, 0x14))
        c.save()
        c.scale(s, s)
        c.translate(0f, oy)
        paint.color = Color.WHITE
        paint.shader = bgShader
        c.drawRect(0f, -oy, 1920f, 1080f + oy, paint)
        paint.shader = glowShader
        c.drawRect(0f, 0f, 1920f, 1080f, paint)
        paint.shader = null
        drawHeader(c)
        drawTabs(c)
        drawCards(c)
        c.restore()
    }

    private fun drawHeader(c: Canvas) {
        paint.alpha = 255
        tmp.set(1432f, 62f, 1528f, 158f)
        c.drawBitmap(logo, null, tmp, paint)

        text.typeface = latin
        text.color = textMain
        text.textSize = 64f
        text.textAlign = Paint.Align.LEFT
        c.drawText("RAJA OS", 1556f, 133f, text)

        text.textAlign = Paint.Align.CENTER
        c.drawText(timeStr, 485f, 112f, text)
        text.typeface = arabic
        text.textSize = 28f
        text.color = textSoft
        c.drawText(dateStr, 485f, 153f, text)

        paint.color = Color.argb(0x40, 255, 255, 255)
        c.drawRect(360f, 72f, 362.5f, 150f, paint)

        icon(c, icSettings, 109f, 108f, 255)
        icon(c, icWifi, 204f, 108f, if (online) 255 else 80)
        icon(c, icBell, 294f, 108f, 255)
    }

    private fun icon(c: Canvas, d: Drawable, x: Float, y: Float, alpha: Int) {
        val h = 24
        d.setBounds((x - h).toInt(), (y - h).toInt(), (x + h).toInt(), (y + h).toInt())
        d.alpha = alpha
        d.draw(c)
    }

    private fun drawTabs(c: Canvas) {
        text.typeface = arabicBold
        text.textSize = 38f
        text.textAlign = Paint.Align.CENTER
        for (i in tabs.indices) {
            val x = tabX[i]
            val w = text.measureText(tabs[i])
            if (area == Area.TABS && i == tabFocus) {
                paint.color = Color.argb(0x2A, 255, 255, 255)
                tmp.set(x - w / 2 - 30f, 210f, x + w / 2 + 30f, 274f)
                c.drawRoundRect(tmp, 32f, 32f, paint)
                stroke.color = goldBright
                stroke.strokeWidth = 3f
                c.drawRoundRect(tmp, 32f, 32f, stroke)
            }
            text.color = if (i == tabIndex) gold else textMain
            c.drawText(tabs[i], x, 256f, text)
            if (i == tabIndex) {
                paint.color = gold
                tmp.set(x - w / 2 - 10f, 286f, x + w / 2 + 10f, 292f)
                c.drawRoundRect(tmp, 3f, 3f, paint)
            }
        }
    }

    private fun dist(i: Int): Float {
        val n = cards.size
        val raw = i - focusF
        return raw - n * round(raw / n)
    }

    private fun drawCards(c: Canvas) {
        val n = cards.size
        if (n == 0) {
            text.typeface = arabic
            text.textSize = 32f
            text.color = textSoft
            text.textAlign = Paint.Align.CENTER
            c.drawText("جارٍ تحميل التطبيقات…", 960f, cy, text)
            return
        }
        // Far cards first, the focused one last so it sits on top.
        val order = (0 until n).map { it to dist(it) }
            .filter { abs(it.second) < 3.2f }
            .sortedByDescending { abs(it.second) }
        for ((i, d) in order) drawCard(c, cards[i], d)
    }

    private fun drawCard(c: Canvas, card: AppCard, d: Float) {
        val t = min(abs(d), 1f)
        val w = bigW + (sideW - bigW) * t
        val h = bigH + (sideH - bigH) * t
        val step0 = bigW / 2 + gap + sideW / 2
        val off = if (abs(d) <= 1f) abs(d) * step0 else step0 + (abs(d) - 1f) * (sideW + gap)
        val sign = if (d >= 0f) 1f else -1f // later items sit to the left (right-to-left row)
        val cx = x0 - sign * off
        rect.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)

        c.save()
        path.reset()
        path.addRoundRect(rect, radius, radius, Path.Direction.CW)
        c.clipPath(path)

        drawFace(c, card, t)
        if (card.pkg == MainActivity.RAJA_TV && t < 1f) {
            paint.alpha = ((1f - t) * 255).toInt()
            drawCover(c, hero, rect)
            paint.alpha = 255
        }
        if (t > 0f) {
            paint.color = Color.argb((t * 85).toInt(), 0, 0, 0)
            c.drawRect(rect, paint)
        }
        c.restore()

        val focusAlpha = (1f - t) * (if (area == Area.CARDS) 1f else 0.45f)
        if (focusAlpha > 0.01f) {
            stroke.color = goldBright
            for (k in GLOW_W.indices) {
                stroke.strokeWidth = GLOW_W[k]
                stroke.alpha = (GLOW_A[k] * focusAlpha * 255).toInt()
                c.drawRoundRect(rect, radius, radius, stroke)
            }
            stroke.strokeWidth = 7f
            stroke.alpha = (focusAlpha * 255).toInt()
            c.drawRoundRect(rect, radius, radius, stroke)
        } else {
            stroke.color = Color.argb(0x24, 255, 255, 255)
            stroke.strokeWidth = 2f
            c.drawRoundRect(rect, radius, radius, stroke)
        }
    }

    private fun drawFace(c: Canvas, card: AppCard, t: Float) {
        paint.color = Color.WHITE
        paint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            card.color, darker(card.color), Shader.TileMode.CLAMP,
        )
        c.drawRect(rect, paint)
        paint.shader = null

        val banner = card.banner
        val lift = (1f - t) * 24f
        if (banner != null) {
            val bw = min(rect.width() * 0.8f, 560f)
            val bh = bw * 9f / 16f
            val x = rect.centerX()
            val y = rect.centerY() - lift
            banner.setBounds((x - bw / 2).toInt(), (y - bh / 2).toInt(), (x + bw / 2).toInt(), (y + bh / 2).toInt())
            banner.alpha = 255
            banner.draw(c)
        } else if (card.icon != null) {
            val sz = min(rect.width(), rect.height()) * 0.34f
            val x = rect.centerX()
            val y = rect.centerY() - lift
            card.icon.setBounds((x - sz / 2).toInt(), (y - sz / 2).toInt(), (x + sz / 2).toInt(), (y + sz / 2).toInt())
            card.icon.alpha = 255
            card.icon.draw(c)
        } else {
            tmp.set(rect.centerX() - 70f, rect.centerY() - 70f - lift, rect.centerX() + 70f, rect.centerY() + 70f - lift)
            c.drawBitmap(logo, null, tmp, paint)
        }
        if (t < 1f) {
            text.typeface = arabicBold
            text.textSize = 34f
            text.textAlign = Paint.Align.CENTER
            text.color = textMain
            text.alpha = ((1f - t) * 255).toInt()
            c.drawText(card.label, rect.centerX(), rect.bottom - 42f, text)
            text.alpha = 255
        }
    }

    /** Draws a bitmap filling the rect (centre crop). Uses paint's current alpha. */
    private fun drawCover(c: Canvas, b: Bitmap, r: RectF) {
        val rb = b.width.toFloat() / b.height
        val rr = r.width() / r.height()
        if (rb > rr) {
            val sw = (b.height * rr).toInt()
            val x = (b.width - sw) / 2
            src.set(x, 0, x + sw, b.height)
        } else {
            val sh = (b.width / rr).toInt()
            val y = (b.height - sh) / 2
            src.set(0, y, b.width, y + sh)
        }
        c.drawBitmap(b, src, r, paint)
    }

    private fun darker(color: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[2] *= 0.45f
        return Color.HSVToColor(hsv)
    }

    companion object {
        private val GLOW_W = floatArrayOf(30f, 20f, 12f)
        private val GLOW_A = floatArrayOf(0.08f, 0.16f, 0.32f)
        private val DAYS = arrayOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
        private val MONTHS = arrayOf(
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
        )
    }
}
