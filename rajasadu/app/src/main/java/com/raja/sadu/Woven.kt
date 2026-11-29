package com.raja.sadu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.Drawable

/**
 * App symbols woven into the stall cloth of Souq Okaz: known apps get their own woven symbol (YouTube a film
 * camera, Shahid a stage curtain, Netflix a film strip, Prime a clapperboard); any other app is re-stitched from
 * its own icon in the cloth's cream and gold threads.
 */
object Woven {
    private val cache = HashMap<String, Bitmap>()
    private var tex: Bitmap? = null

    fun symbol(c: Context, pkg: String, label: String): Int {
        val p = (pkg + " " + label).lowercase()
        val name = when {
            "youtube" in p || "يوتيوب" in p -> "youtube"
            "shahid" in p || "شاهد" in p -> "shahid"
            "netflix" in p || "نتفليكس" in p -> "netflix"
            "primevideo" in p || "amazon" in p || "aiv" in p || "prime" in p -> "prime"
            else -> return 0
        }
        return c.resources.getIdentifier("woven_$name", "drawable", c.packageName)
    }

    fun stitch(c: Context, key: String, d: Drawable?, size: Int): Bitmap? {
        if (d == null || size <= 0) return null
        cache[key + size]?.let { return it }
        val t = tex ?: BitmapFactory.decodeResource(c.resources, R.drawable.woven_tex).also { tex = it }
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val dd = d.constantState?.newDrawable()?.mutate() ?: d
        dd.setBounds(0, 0, size, size); dd.draw(Canvas(b))
        val px = IntArray(size * size); b.getPixels(px, 0, size, 0, 0, size, size)
        val lums = ArrayList<Int>()
        for (v in px) if ((v ushr 24) > 60) lums.add(lum(v))
        if (lums.isEmpty()) return null
        lums.sort()
        val lo = lums[(lums.size * 0.35f).toInt().coerceAtMost(lums.size - 1)]
        val hi = lums[(lums.size * 0.70f).toInt().coerceAtMost(lums.size - 1)]
        val tw = t.width; val th = t.height
        for (i in px.indices) {
            val v = px[i]; val a = v ushr 24
            if (a <= 60) { px[i] = 0; continue }
            val l = lum(v)
            val base = when { l >= hi && hi > lo -> 0xEFE0BC; l >= lo -> 0xD39A2A; else -> -1 }
            if (base < 0) { px[i] = 0; continue }
            val x = i % size; val y = i / size
            val g = (t.getPixel(x % tw, y % th) and 0xFF) / 128f
            fun ch(sh: Int) = (((base shr sh) and 0xFF) * g).toInt().coerceIn(0, 255)
            px[i] = (a shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
        b.setPixels(px, 0, size, 0, 0, size, size)
        cache[key + size] = b
        return b
    }

    private fun lum(v: Int) = (((v shr 16) and 0xFF) * 30 + ((v shr 8) and 0xFF) * 59 + (v and 0xFF) * 11) / 100
}
