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

    fun stitch(c: Context, key: String, d: Drawable?, size: Int): Bitmap? = render(c, key, d, size, "woven", 0)

    /** The icon redrawn in a design's material: woven threads, rose petals, carved stone or clay, wood, ticket ink, silver. */
    fun render(c: Context, key: String, d: Drawable?, size: Int, kind: String, accent: Int): Bitmap? {
        if (d == null || size <= 0) return null
        cache["$kind:$key:$size"]?.let { return it }
        val (light, mid) = when (kind) {
            "woven" -> 0xEFE0BC to 0xD39A2A
            "rose" -> 0xFFF2F8 to 0xF0609E
            "mountain" -> 0xF4EEDA to 0x7FB85A
            "clay" -> 0xFFE7B8 to 0xC07A3A
            "sandstone" -> 0xFFDCA6 to 0xB45E2A
            "wood" -> 0xF6E7C8 to 0x2CB8AA
            "sea" -> 0xFFFFFF to 0x2FE0D2
            "silver" -> 0xFFFFFF to 0x8EB2E8
            "ticket" -> 0x1C2B4A to (if (lum(accent) > 200) 0xC8102E else accent and 0xFFFFFF)
            else -> 0xFFFFFF to 0xE6C06E
        }
        val carved = kind in setOf("mountain", "clay", "sandstone", "wood")
        val t = if (kind == "woven") (tex ?: BitmapFactory.decodeResource(c.resources, R.drawable.woven_tex).also { tex = it }) else null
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
        val tw = t?.width ?: 1; val th = t?.height ?: 1
        for (i in px.indices) {
            val v = px[i]; val a = v ushr 24
            if (a <= 60) { px[i] = 0; continue }
            val l = lum(v)
            val base = when { l >= hi && hi > lo -> light; l >= lo -> mid; else -> -1 }
            if (base < 0) { px[i] = 0; continue }
            val x = i % size; val y = i / size
            val g = if (t != null) (t.getPixel(x % tw, y % th) and 0xFF) / 128f else 1f
            fun ch(sh: Int) = (((base shr sh) and 0xFF) * g).toInt().coerceIn(0, 255)
            px[i] = (a shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
        b.setPixels(px, 0, size, 0, 0, size, size)
        val out = if (carved || kind == "rose" || kind == "silver" || kind == "sea") {
            // Carved: a dark cut below-right and a lit edge above-left; petals and silver get a soft glow.
            val o = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val cv = Canvas(o)
            fun tint(col: Int) = android.graphics.Paint().apply { colorFilter = android.graphics.PorterDuffColorFilter(col, android.graphics.PorterDuff.Mode.SRC_IN) }
            val sh = (size / 60f).coerceAtLeast(2f)
            if (carved) {
                cv.drawBitmap(b, sh, sh, tint(0xA0200C04.toInt()))
                cv.drawBitmap(b, -sh * 0.7f, -sh * 0.7f, tint(0x70FFFFFF))
            } else {
                val glow = tint(if (kind == "rose") 0x90FF4F9A.toInt() else 0x80FFFFFF.toInt()).apply { maskFilter = android.graphics.BlurMaskFilter(sh * 3, android.graphics.BlurMaskFilter.Blur.NORMAL) }
                cv.drawBitmap(b, 0f, 0f, glow)
            }
            cv.drawBitmap(b, 0f, 0f, null)
            o
        } else b
        cache["$kind:$key:$size"] = out
        return out
    }

    private fun lum(v: Int) = (((v shr 16) and 0xFF) * 30 + ((v shr 8) and 0xFF) * 59 + (v and 0xFF) * 11) / 100
}
