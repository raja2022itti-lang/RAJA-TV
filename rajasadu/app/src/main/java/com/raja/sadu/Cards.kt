package com.raja.sadu

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/** See-through app cards that suit each design: glass, rose, mountain stone or a match ticket. */
object Cards {
    fun style(key: String): String = when (key) {
        "okaz" -> "woven"
        "shubra", "shafa" -> "rose"
        "dheeayn", "hegra" -> "mountain"
        "street", "seats", "cafe", "tram", "gate", "hall" -> "ticket"
        else -> "glass"
    }

    /** The material the app symbols are drawn in, per design. */
    fun material(key: String): String = when (key) {
        "okaz" -> "woven"
        "shubra", "shafa" -> "rose"
        "dheeayn" -> "mountain"
        "masmak" -> "clay"
        "hegra" -> "sandstone"
        "balad" -> "wood"
        "farasan" -> "sea"
        "gate", "hall" -> "silver"
        "street", "seats", "cafe", "tram" -> "ticket"
        else -> "glass"
    }

    fun bg(kind: String, accent: Int, radius: Float, focused: Boolean): Drawable = object : Drawable() {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val shine = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: Canvas) {
            val r = RectF(bounds); val w = r.width(); val h = r.height()
            val (top, bot, edge) = when (kind) {
                "rose" -> Triple(Color.argb(0x70, 0xFF, 0xB6, 0xD5), Color.argb(0x50, 0xC2, 0x3A, 0x7A), Color.argb(0xB0, 0xFF, 0xD0, 0xE4))
                "mountain" -> Triple(Color.argb(0x66, 0xC9, 0xE8, 0xB0), Color.argb(0x55, 0x3A, 0x55, 0x30), Color.argb(0xA0, 0xE8, 0xE2, 0xC8))
                "ticket" -> Triple(Color.argb(0x6A, 0xFF, 0xFF, 0xFF), Color.argb(0x40, 0x20, 0x30, 0x50), Color.argb(0xC0, 0xFF, 0xFF, 0xFF))
                else -> Triple(Color.argb(0x5A, 0xFF, 0xFF, 0xFF), Color.argb(0x22, 0xFF, 0xFF, 0xFF), Color.argb(0x99, 0xFF, 0xFF, 0xFF))
            }
            fill.shader = LinearGradient(0f, r.top, 0f, r.bottom, top, bot, Shader.TileMode.CLAMP)
            line.color = if (focused) accent else edge
            line.strokeWidth = if (focused) 6f * Ui.s else 2f * Ui.s
            val path = Path()
            if (kind == "ticket") {
                val n = h * 0.14f
                path.addRoundRect(r, radius, radius, Path.Direction.CW)
                val holes = Path().apply {
                    addCircle(r.left, r.centerY(), n, Path.Direction.CW)
                    addCircle(r.right, r.centerY(), n, Path.Direction.CW)
                }
                path.op(holes, Path.Op.DIFFERENCE)
            } else path.addRoundRect(r, radius, radius, Path.Direction.CW)
            if (focused) { fill.setShadowLayer(18f * Ui.s, 0f, 0f, accent) }
            c.drawPath(path, fill)
            // Glassy shine on the upper half.
            shine.shader = LinearGradient(0f, r.top, 0f, r.top + h * 0.5f, Color.argb(0x40, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.save(); c.clipPath(path); c.drawRect(r.left, r.top, r.right, r.top + h * 0.5f, shine); c.restore()
            c.drawPath(path, line)
            if (kind == "ticket") {
                val x = r.left + w * 0.2f
                val d = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; color = edge; strokeWidth = 2f * Ui.s
                    pathEffect = DashPathEffect(floatArrayOf(8f * Ui.s, 6f * Ui.s), 0f) }
                c.drawLine(x, r.top + h * 0.1f, x, r.bottom - h * 0.1f, d)
            }
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
