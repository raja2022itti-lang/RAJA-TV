package com.raja.sadu

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable

/**
 * A look (شكل الواجهة): background, colours and the remote's selection frame. Independent of the app layout
 * (توزيع التطبيقات); each look has its own layout as the default.
 */
class Theme(
    val id: Int,
    val city: String,
    val sub: String,
    val bg: Int,          // 0 = the Sadu weave
    val accent: Int,
    val card: Int,
    val line: Int,
    val radius: Float,
    val frame: Float,     // selection frame width
    val veil: Float,
)

object Themes {
    private fun c(hex: Long) = hex.toInt()

    val list = listOf(
        Theme(0, "السدو", "الهوية الأصلية", 0, c(0xFFE6C06E), c(0xEB0E261B), c(0x40E6C06E), 24f, 5f, 0.42f),
    )

    fun of(id: Int): Theme = list.firstOrNull { it.id == id } ?: list[0]

    fun label(id: Int): String = "السدو"

    fun thumb(id: Int): Int = R.drawable.layout_00

    /** The Sadu weave under its veil. */
    fun background(c: Context, t: Theme): Drawable = Ui.sadu(c, t.veil)

    /** Background of the settings and app screens: the chosen gallery design (darkened), or the Sadu weave. */
    fun screen(c: Context): Drawable {
        val sc = Scenes.of(Prefs.scene(c)) ?: return Ui.sadu(c, list[0].veil)
        val b = BitmapFactory.decodeResource(c.resources, sc.image(c)) ?: return Ui.sadu(c, list[0].veil)
        return object : Drawable() {
            val p = Paint(Paint.FILTER_BITMAP_FLAG)
            val veil = Paint().apply { color = Color.argb(0x99, 0, 0, 0) }
            val src = Rect(); val dst = RectF()
            override fun draw(canvas: Canvas) {
                val r = bounds; val bw = b.width.toFloat(); val bh = b.height.toFloat()
                val sc2 = maxOf(r.width() / bw, r.height() / bh)
                val sw = (r.width() / sc2).toInt(); val sh = (r.height() / sc2).toInt()
                src.set(((bw - sw) / 2).toInt(), ((bh - sh) / 2).toInt(), ((bw + sw) / 2).toInt(), ((bh + sh) / 2).toInt())
                dst.set(r); canvas.drawBitmap(b, src, dst, p); canvas.drawRect(r, veil)
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.OPAQUE
        }
    }
}
