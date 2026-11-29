package com.raja.sadu

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** الإعدادات ← المظهر ← توزيع التطبيقات: every layout with its picture, number, name and description. */
class LayoutPickerActivity : Activity() {

    private val status = ArrayList<TextView>()
    private val rows = ArrayList<View>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = Ui.sadu(this@LayoutPickerActivity, 0.62f)
        }
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.px(120), Ui.px(50), Ui.px(120), Ui.px(80))
            clipChildren = false
            clipToPadding = false
        }
        col.addView(Ui.text(this, 56f, Ui.TEXT, bold = true).apply { text = "المظهر ← توزيع التطبيقات" })
        col.addView(Ui.text(this, 30f, Ui.TEXT_SOFT).apply {
            text = "اختر توزيعًا واضغط موافق، ويتطبّق على الرئيسية فورًا"
            setPadding(0, Ui.px(10), 0, Ui.px(20))
        })
        for (o in Layouts.options) {
            val row = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                contentDescription = "layout-option:" + o.no.toString().padStart(2, '0')
                setPadding(Ui.px(20), Ui.px(16), Ui.px(28), Ui.px(16))
                setOnClickListener { choose(o.no) }
            }
            Ui.card(row, 24f)
            row.addView(ImageView(this).apply {
                setImageResource(Layouts.thumb(o.no)); scaleType = ImageView.ScaleType.CENTER_CROP
                clipToOutline = true
                background = Ui.box(Color.BLACK, 16f)
            }, Ui.lp(Ui.px(352), Ui.px(198)))
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPaddingRelative(Ui.px(30), 0, Ui.px(20), 0) }
            texts.addView(Ui.text(this, 42f, Ui.TEXT, bold = true).apply { text = Layouts.label(o.no) })
            texts.addView(Ui.text(this, 32f, Ui.TEXT_SOFT).apply { text = o.desc; setPadding(0, Ui.px(10), 0, 0) })
            row.addView(texts, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
            val st = Ui.text(this, 32f, Ui.GOLD, bold = true)
            row.addView(st)
            status.add(st)
            rows.add(row)
            col.addView(row, Ui.lp(Ui.MATCH, Ui.WRAP).apply { topMargin = Ui.px(18) })
        }
        scroll.addView(col)
        root.addView(scroll, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        setContentView(root)
        mark()
        rows[Prefs.layout(this)].requestFocus()
    }

    private fun mark() {
        val cur = Prefs.layout(this)
        for ((i, st) in status.withIndex()) st.text = if (i == cur) "✓ مفعّل" else ""
    }

    private fun choose(no: Int) {
        Prefs.setLayout(this, no)
        mark()
        Toast.makeText(this, "تم تطبيق " + Layouts.label(no), Toast.LENGTH_SHORT).show()
    }
}
