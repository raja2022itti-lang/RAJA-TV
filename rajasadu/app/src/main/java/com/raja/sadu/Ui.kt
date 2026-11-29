package com.raja.sadu

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** Shared look of RAJA OS (Sadu edition), sized on a 1920×1080 reference screen. */
object Ui {
    /** The active look; set before building a screen. */
    var theme: Theme = Themes.list[0]
    val GOLD: Int get() = theme.accent
    val GOLD_SOFT = Color.rgb(0xC9, 0xA4, 0x5C)
    val TEXT = Color.rgb(0xF3, 0xEE, 0xE2)
    val TEXT_SOFT = Color.rgb(0xCF, 0xC6, 0xB4)
    val CARD: Int get() = theme.card
    val CARD_LINE: Int get() = theme.line

    var s = 1f
        private set

    fun init(a: Activity) {
        val w = a.resources.displayMetrics.widthPixels
        val h = a.resources.displayMetrics.heightPixels
        s = maxOf(w, h) / 1920f
    }

    fun px(v: Float): Int = (v * s).toInt()
    fun px(v: Int): Int = (v * s).toInt()

    private var latin: Typeface? = null
    fun latin(c: Context): Typeface {
        latin?.let { return it }
        val t = try { Typeface.createFromAsset(c.assets, "mont.ttf") } catch (e: Exception) { Typeface.DEFAULT_BOLD }
        latin = t
        return t
    }

    private var arBold: Typeface? = null
    private var arMedium: Typeface? = null
    /** Tajawal (clear on TV screens); the system font when it is missing. */
    fun arabic(c: Context, bold: Boolean): Typeface {
        if (arBold == null) {
            arBold = try { Typeface.createFromAsset(c.assets, "tajawal_bold.ttf") } catch (e: Exception) { Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
            arMedium = try { Typeface.createFromAsset(c.assets, "tajawal_medium.ttf") } catch (e: Exception) { Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
        }
        return (if (bold) arBold else arMedium)!!
    }

    private val AR_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    fun ar(n: Int): String = ar(n.toString())
    fun ar(s: String): String {
        val b = StringBuilder(s.length)
        for (ch in s) b.append(if (ch in '0'..'9') AR_DIGITS[ch - '0'] else ch)
        return b.toString()
    }

    fun text(c: Context, size: Float, color: Int = TEXT, bold: Boolean = false): TextView = TextView(c).apply {
        // Nothing smaller than 30px on the 1080p reference, so it reads from 3 metres.
        setTextSize(TypedValue.COMPLEX_UNIT_PX, maxOf(size, 30f) * s)
        setTextColor(color)
        typeface = arabic(c, bold)
        includeFontPadding = true
        setShadowLayer(8f * s, 0f, 2f * s, Color.argb(0xE6, 0, 0, 0))
    }

    fun icon(c: Context, res: Int, size: Int, tint: Int = TEXT): ImageView = ImageView(c).apply {
        setImageResource(res)
        setColorFilter(tint)
        layoutParams = LinearLayout.LayoutParams(px(size), px(size))
    }

    fun box(color: Int, radius: Float, line: Int = 0, lineW: Float = 0f): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius * s
        if (lineW > 0f) setStroke(maxOf(1, (lineW * s).toInt()), line)
    }

    /** A section title with the gold dash after it, like «تطبيقاتي —». */
    fun section(c: Context, title: String, longLine: Boolean = false): View {
        val row = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, px(34), 0, px(16))
        }
        row.addView(text(c, 38f, if (longLine) GOLD else TEXT, bold = true).apply { this.text = title })
        val line = View(c).apply { setBackgroundColor(GOLD) }
        val lp = if (longLine) LinearLayout.LayoutParams(0, px(3), 1f) else LinearLayout.LayoutParams(px(56), px(3))
        lp.marginStart = px(24)
        row.addView(line, lp)
        return row
    }

    /** Makes a view a remote-friendly card: dark green, gold frame and a small lift when chosen. */
    fun card(v: View, radiusIn: Float = -1f) {
        val radius = if (radiusIn < 0f) theme.radius else radiusIn
        val frame = theme.frame
        v.isFocusable = true
        v.isFocusableInTouchMode = true
        v.isClickable = true
        v.background = box(CARD, radius, CARD_LINE, 1.5f)
        v.setOnFocusChangeListener { view, has ->
            view.background = if (has) box(CARD, radius, GOLD, frame)
            else box(CARD, radius, CARD_LINE, 1.5f)
            view.animate().scaleX(if (has) 1.06f else 1f).scaleY(if (has) 1.06f else 1f).setDuration(160).start()
            view.elevation = if (has) 12f * s else 0f
        }
    }

    private var tile: Bitmap? = null
    /** The Sadu weave covering the whole screen, dimmed by [dim] (0..1) so text stays readable. */
    fun sadu(c: Context, dim: Float): Drawable {
        val b = tile ?: BitmapFactory.decodeResource(c.resources, R.drawable.sadu_tile).also { tile = it }
        return object : Drawable() {
            val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                shader = BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
                    setLocalMatrix(Matrix().apply { setScale(1.7f * s, 1.7f * s) })
                }
            }
            val veil = Paint().apply { color = Color.argb((dim * 255).toInt(), 6, 20, 13) }
            override fun draw(canvas: Canvas) {
                canvas.drawRect(bounds, p)
                canvas.drawRect(bounds, veil)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
        }
    }

    /**
     * Right-to-left rows: Android starts a HorizontalScrollView at its left end, which in Arabic is the END of the
     * row. Once laid out, scroll it to the right end so the first item shows (and keep doing so if it grows).
     */
    fun startAtRight(h: android.widget.HorizontalScrollView) {
        var lastW = -1
        h.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            val sv = v as android.widget.HorizontalScrollView
            val c = sv.getChildAt(0) ?: return@addOnLayoutChangeListener
            if (c.width != lastW) {
                lastW = c.width
                val max = c.width + sv.paddingLeft + sv.paddingRight - sv.width
                // A row holding the focus is scrolled to the focused card by Android itself.
                if (max > 0 && sv.findFocus() == null) sv.post { if (sv.findFocus() == null) sv.scrollTo(max, 0) }
            }
        }
    }

    fun lp(w: Int, h: Int): LinearLayout.LayoutParams = LinearLayout.LayoutParams(w, h)
    val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    fun frame(c: Context): FrameLayout = FrameLayout(c)
}
