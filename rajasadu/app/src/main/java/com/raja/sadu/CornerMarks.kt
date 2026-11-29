package com.raja.sadu

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

/** Four L-shaped marks at the very corners of the picture: all four must be fully visible after fitting. */
class CornerMarks(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFC94A.toInt(); style = Paint.Style.FILL }
    override fun onDraw(cv: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val l = 90f * Ui.s; val t = 12f * Ui.s
        for ((x, y, sx, sy) in listOf(floatArrayOf(0f, 0f, 1f, 1f), floatArrayOf(w, 0f, -1f, 1f), floatArrayOf(0f, h, 1f, -1f), floatArrayOf(w, h, -1f, -1f))) {
            cv.drawRect(minOf(x, x + sx * l), minOf(y, y + sy * t), maxOf(x, x + sx * l), maxOf(y, y + sy * t), p)
            cv.drawRect(minOf(x, x + sx * t), minOf(y, y + sy * l), maxOf(x, x + sx * t), maxOf(y, y + sy * l), p)
        }
    }
}
