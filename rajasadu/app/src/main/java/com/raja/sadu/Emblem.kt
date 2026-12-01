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
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * Draws any app's mark in a design's material: the mark's shape is taken from the app's own icon (the part that
 * stands out from the icon's background: Kick's K, Downloader's arrow…), then filled with the design's material
 * (threads, ink, metal, stone…) and, for carved or raised materials, given depth.
 *
 * The old turquoise squares came from recolouring every icon pixel, background included, into one theme colour;
 * here only the mark's own shape is filled, and the icon's background is dropped.
 */
object Emblem {
    private val cache = HashMap<String, Bitmap?>()

    fun clear() = cache.clear()

    fun draw(c: Context, s: Scene, key: String, icon: Drawable?, size: Int): Bitmap? {
        if (icon == null || size < 16) return null
        val id = "${s.key}|$key|$size"
        if (cache.containsKey(id)) return cache[id]
        val out = make(c, s, icon, size)
        cache[id] = out
        return out
    }

    private fun make(c: Context, s: Scene, icon: Drawable, size: Int): Bitmap? {
        val src = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val d = icon.constantState?.newDrawable()?.mutate() ?: icon
        d.setBounds(0, 0, size, size); d.draw(Canvas(src))
        val px = IntArray(size * size); src.getPixels(px, 0, size, 0, 0, size, size)
        val mask = shape(px, size) ?: return null
        // The mark as an alpha-only bitmap.
        val m = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val mp = IntArray(size * size) { if (mask[it]) Color.WHITE else 0 }
        m.setPixels(mp, 0, size, 0, 0, size, size)
        val texRes = s.texture(c)
        val tex = if (texRes != 0) BitmapFactory.decodeResource(c.resources, texRes) else null
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        val dpt = (size / 40f).coerceAtLeast(2f)
        run {  // every mark is cut into its material
            cv.drawBitmap(m, dpt, dpt, Paint().apply { colorFilter = PorterDuffColorFilter(0xB0140A04.toInt(), PorterDuff.Mode.SRC_IN) })
            cv.drawBitmap(m, -dpt * 0.6f, -dpt * 0.6f, Paint().apply { colorFilter = PorterDuffColorFilter(0x70FFFFFF, PorterDuff.Mode.SRC_IN) })
        }
        // Fill the mark with the material.
        val layer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val lc = Canvas(layer)
        lc.drawBitmap(m, 0f, 0f, null)
        val fill = Paint().apply {
            xfermode = android.graphics.PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            if (tex != null) shader = BitmapShader(tex, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR) else color = s.slots.firstOrNull()?.ink ?: Color.WHITE
        }
        lc.drawRect(0f, 0f, size.toFloat(), size.toFloat(), fill)
        cv.drawBitmap(layer, 0f, 0f, null)
        return out
    }

    /** The mark's shape from an app icon, as a white alpha bitmap (null when the icon has no clear mark). */
    fun shapeOf(icon: Drawable?, n: Int): Bitmap? {
        if (icon == null) return null
        val src = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val d = icon.constantState?.newDrawable()?.mutate() ?: icon
        d.setBounds(0, 0, n, n); d.draw(Canvas(src))
        val px = IntArray(n * n); src.getPixels(px, 0, n, 0, 0, n, n)
        val mask = shape(px, n) ?: return null
        val out = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        out.setPixels(IntArray(n * n) { if (mask[it]) Color.WHITE else 0 }, 0, n, 0, 0, n, n)
        return out
    }

    /** The pixels that make up the mark: different from the icon's own background colour. */
    private fun shape(px: IntArray, n: Int): BooleanArray? {
        // Background: the most common colour on the icon's edge (or transparency).
        val edge = ArrayList<Int>()
        for (i in 0 until n) { edge.add(px[i]); edge.add(px[(n - 1) * n + i]); edge.add(px[i * n]); edge.add(px[i * n + n - 1]) }
        val clear = edge.count { (it ushr 24) < 60 } > edge.size / 2
        val bg = if (clear) 0 else edge.filter { (it ushr 24) > 200 }.groupingBy { quant(it) }.eachCount().maxByOrNull { it.value }?.key ?: 0
        var mask = BooleanArray(n * n) { i ->
            val v = px[i]; val a = v ushr 24
            if (a < 90) false else if (clear) true else dist(v, bg) > 70
        }
        var cover = mask.count { it }.toFloat() / (n * n)
        if (cover < 0.02f || cover > 0.85f) {
            // One flat colour: split by brightness and keep the smaller side (the mark).
            val lum = IntArray(n * n) { lum(px[it]) }
            val opaque = lum.indices.filter { (px[it] ushr 24) > 90 }
            if (opaque.isEmpty()) return null
            val mean = opaque.sumOf { lum[it] } / opaque.size
            val hi = BooleanArray(n * n) { (px[it] ushr 24) > 90 && lum[it] > mean + 25 }
            val lo = BooleanArray(n * n) { (px[it] ushr 24) > 90 && lum[it] < mean - 25 }
            val ch = hi.count { it }; val cl = lo.count { it }
            mask = if (ch in 1 until cl || cl == 0) hi else lo
            cover = mask.count { it }.toFloat() / (n * n)
            if (cover < 0.02f || cover > 0.85f) return null
        }
        return mask
    }

    private fun quant(v: Int) = ((v shr 16 and 0xF0) shl 16) or ((v shr 8 and 0xF0) shl 8) or (v and 0xF0)
    private fun lum(v: Int) = ((v shr 16 and 0xFF) * 30 + (v shr 8 and 0xFF) * 59 + (v and 0xFF) * 11) / 100
    private fun dist(a: Int, b: Int): Int {
        val dr = (a shr 16 and 0xFF) - (b shr 16 and 0xFF); val dg = (a shr 8 and 0xFF) - (b shr 8 and 0xFF); val db = (a and 0xFF) - (b and 0xFF)
        return kotlin.math.abs(dr) + kotlin.math.abs(dg) + kotlin.math.abs(db)
    }
}
