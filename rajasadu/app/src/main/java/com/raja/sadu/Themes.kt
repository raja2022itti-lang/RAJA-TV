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
}
