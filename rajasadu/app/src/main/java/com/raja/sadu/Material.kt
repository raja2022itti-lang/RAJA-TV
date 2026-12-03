package com.raja.sadu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable

/**
 * How a design draws everything on its places: app marks, app names, the verse, hadith and prayer panel.
 * One shape (the mark or the letters) is turned into the design's own material:
 *  - CARVED: cut into wood, stone, clay, leather, brass (dark recess with a lit lower lip)
 *  - PERFORATED: punched through metal as rows of holes
 *  - THREAD: stitched in thread on cloth
 *  - INK: printed in ink on paper
 *  - PAINT: painted on porcelain, enamel or glass
 */
object Material {
    enum class Style { CARVED, PERFORATED, THREAD, INK, PAINT }

    fun style(key: String): Style = when (key) {
        "riyadh_metro", "makkah_copper" -> Style.PERFORATED
        "scarf", "locker", "taif_okaz", "sharq_khobar", "sharq_qatif", "sharq_ahsa", "madinah_palm" -> Style.THREAD
        "newspaper", "evening", "archive", "morning", "film", "tactics", "tickets", "t10", "t12", "t15", "madinah_rail", "scoreboard", "t16" -> Style.INK
        "riyadh_shabab", "taif_hada", "taif_rose", "hada", "t11", "t13", "t14", "t18", "riyadh_glass", "parade", "tunnel" -> Style.PAINT
        else -> Style.CARVED
    }

    private val cache = HashMap<String, Bitmap>()
    private val tex = HashMap<String, Bitmap?>()
    fun clear() = cache.clear()

    fun font(c: Context, s: Scene): Typeface = if (s.key == "taif_road") amiri(c) else when (style(s.key)) {
        Style.INK -> amiri(c)
        Style.CARVED, Style.PERFORATED -> kufi(c)
        else -> Ui.arabic(c, true)
    }

    private var amiriTf: Typeface? = null
    private var kufiTf: Typeface? = null
    fun amiri(c: Context): Typeface = amiriTf ?: (try { Typeface.createFromAsset(c.assets, "amiri_bold.ttf") } catch (e: Exception) { Ui.arabic(c, true) }).also { amiriTf = it }
    fun kufi(c: Context): Typeface = kufiTf ?: (try { Typeface.create(Typeface.createFromAsset(c.assets, "reemkufi.ttf"), Typeface.BOLD) } catch (e: Exception) { Ui.arabic(c, true) }).also { kufiTf = it }

    private fun texture(c: Context, s: Scene): Bitmap? = tex.getOrPut(s.key) {
        val r = s.texture(c); if (r == 0) null else BitmapFactory.decodeResource(c.resources, r)
    }

    /** The material's main colour (the average of its swatch). */
    fun tone(c: Context, s: Scene): Int {
        val t = texture(c, s) ?: return Color.GRAY
        var r = 0L; var g = 0L; var b = 0L; var n = 0
        var y = 0; while (y < t.height) { var x = 0; while (x < t.width) { val p = t.getPixel(x, y); r += Color.red(p); g += Color.green(p); b += Color.blue(p); n++; x += 4 }; y += 4 }
        return Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
    }

    private fun lum(c: Int) = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
    private fun mix(c: Int, t: Int, f: Float) = Color.rgb((Color.red(c) * (1 - f) + Color.red(t) * f).toInt(),
        (Color.green(c) * (1 - f) + Color.green(t) * f).toInt(), (Color.blue(c) * (1 - f) + Color.blue(t) * f).toInt())

    /** Ink colour that reads on this place: the material's tone, deepened on light places and lifted on dark ones. */
    fun ink(c: Context, s: Scene, darkPlace: Boolean): Int {
        val t = tone(c, s)
        return when (style(s.key)) {
            Style.INK, Style.PAINT -> if (darkPlace) mix(t, Color.WHITE, if (lum(t) < 150) 0.75f else 0.2f) else mix(t, Color.BLACK, if (lum(t) > 110) 0.7f else 0.15f)
            else -> if (darkPlace) mix(t, Color.WHITE, 0.55f) else mix(t, Color.BLACK, 0.62f)
        }
    }

    /** A mark or a name (given as an alpha shape) rendered in the design's material. */
    fun render(c: Context, s: Scene, id: String, shape: Bitmap, darkPlace: Boolean): Bitmap {
        val key = "${s.key}|$id|${shape.width}x${shape.height}|$darkPlace"
        cache[key]?.let { return it }
        val w = shape.width; val h = shape.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        val ink = ink(c, s, darkPlace)
        val d = (minOf(w, h) / 70f).coerceIn(1.5f, 5f)
        fun tint(col: Int) = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(col, PorterDuff.Mode.SRC_IN) }
        val surface = if (s.group.isEmpty()) style(s.key) else if (darkPlace) Style.THREAD else Style.INK
        when (surface) {
            Style.CARVED -> {
                // lit lower lip, then the dark recess on top
                cv.drawBitmap(shape, d, d, tint(Color.argb(0x90, 0xFF, 0xF4, 0xDC)))
                cv.drawBitmap(shape, 0f, 0f, tint(ink))
                fillTexture(c, s, cv, shape, 0.35f)
            }
            Style.PERFORATED -> {
                val step = (minOf(w, h) / 22f).coerceIn(4f, 11f); val rad = step * 0.36f
                val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(0xF2, 0x10, 0x08, 0x04) }
                val lit = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(0x80, 0xFF, 0xE8, 0xC0) }
                var y = step / 2
                while (y < h) {
                    var x = step / 2 + if (((y / step).toInt()) % 2 == 0) 0f else step / 2
                    while (x < w) {
                        if (Color.alpha(shape.getPixel(x.toInt().coerceIn(0, w - 1), y.toInt().coerceIn(0, h - 1))) > 110) {
                            cv.drawCircle(x + rad * 0.25f, y + rad * 0.25f, rad, lit); cv.drawCircle(x, y, rad, dark)
                        }
                        x += step
                    }
                    y += step
                }
            }
            Style.THREAD -> {
                cv.drawBitmap(shape, d * 0.8f, d * 0.8f, tint(Color.argb(0xA0, 0, 0, 0)))
                cv.drawBitmap(shape, 0f, 0f, tint(ink))
                // stitches: fine diagonal threads across the shape
                val st = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val sc = Canvas(st)
                sc.drawBitmap(shape, 0f, 0f, null)
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(0x55, 0, 0, 0); strokeWidth = (d * 0.5f).coerceAtLeast(1f); xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP) }
                val gap = (d * 2.4f).coerceAtLeast(3f); var x = -h.toFloat()
                while (x < w) { sc.drawLine(x, h.toFloat(), x + h, 0f, line); x += gap }
                cv.drawBitmap(st, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY) })
            }
            Style.INK -> {
                cv.drawBitmap(shape, 0f, 0f, tint(Color.argb(0xEE, Color.red(ink), Color.green(ink), Color.blue(ink))))
            }
            Style.PAINT -> {
                cv.drawBitmap(shape, d * 0.6f, d * 0.6f, tint(Color.argb(0x70, 0, 0, 0)))
                cv.drawBitmap(shape, 0f, 0f, tint(ink))
                fillTexture(c, s, cv, shape, 0.18f)
            }
        }
        cache[key] = out
        return out
    }

    /** Lays the material's grain over the shape (without changing its colour much). */
    private fun fillTexture(c: Context, s: Scene, cv: Canvas, shape: Bitmap, amount: Float) {
        val t = texture(c, s) ?: return
        val layer = Bitmap.createBitmap(shape.width, shape.height, Bitmap.Config.ARGB_8888)
        val lc = Canvas(layer); lc.drawBitmap(shape, 0f, 0f, null)
        lc.drawRect(0f, 0f, shape.width.toFloat(), shape.height.toFloat(), Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN); shader = BitmapShader(t, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR)
        })
        cv.drawBitmap(layer, 0f, 0f, Paint().apply { alpha = (255 * amount).toInt(); xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY) })
    }

    /** Two lines of letters (Arabic, then English) as an alpha shape that fills [w]×[h]. */
    fun nameShape(c: Context, s: Scene, ar: String?, en: String?, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w.coerceAtLeast(8), h.coerceAtLeast(8), Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val lines = listOfNotNull(ar?.let { it to font(c, s) }, en?.let { it to Ui.latin(c) })
        if (lines.isEmpty()) return bmp
        val weights = if (lines.size == 2) floatArrayOf(0.58f, 0.42f) else floatArrayOf(1f)
        var top = 0f
        lines.forEachIndexed { i, (t, tf) ->
            val lh = h * weights[i]
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; color = Color.WHITE; textAlign = Paint.Align.CENTER }
            p.textSize = lh * 0.78f
            val tw = p.measureText(t)
            if (tw > w * 0.94f) p.textSize *= (w * 0.94f) / tw
            val fm = p.fontMetrics
            val base = top + lh / 2 - (fm.ascent + fm.descent) / 2
            cv.drawText(t, w / 2f, base, p)
            top += lh
        }
        return bmp
    }

    /** A mark's shape: the clean drawn masks (RAJA TV, YouTube, Shahid, Downloader, all apps), «N» for Netflix,
     *  otherwise the shape taken from the app's own icon. */
    fun markShape(c: Context, sym: String?, icon: Drawable?, size: Int): Bitmap? {
        val n = size.coerceAtLeast(16)
        val res = when (sym) { "raja", "youtube", "shahid", "downloader", "apps" -> c.resources.getIdentifier("m_$sym", "drawable", c.packageName); else -> 0 }
        if (res != 0) {
            val src = BitmapFactory.decodeResource(c.resources, res) ?: return null
            val sc = minOf(n.toFloat() / src.width, n.toFloat() / src.height)
            val out = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
            val dw = src.width * sc; val dh = src.height * sc
            Canvas(out).drawBitmap(src, null, RectF((n - dw) / 2, (n - dh) / 2, (n + dw) / 2, (n + dh) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
            return out
        }
        if (sym == "netflix") {
            val out = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textSize = n * 0.95f; textAlign = Paint.Align.CENTER; color = Color.WHITE }
            val fm = p.fontMetrics
            Canvas(out).drawText("N", n / 2f, n / 2f - (fm.ascent + fm.descent) / 2, p)
            return out
        }
        return Emblem.shapeOf(icon, n)
    }
}
