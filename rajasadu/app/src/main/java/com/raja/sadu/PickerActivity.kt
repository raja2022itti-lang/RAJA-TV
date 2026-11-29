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

/**
 * Picks a look (mode=theme) or an app layout (mode=layout). The list is on the right; the focused option's
 * picture is shown large on the left before anything is saved. OK saves.
 */
class PickerActivity : Activity() {
    private val marks = HashMap<Int, TextView>()
    private lateinit var big: ImageView
    private lateinit var bigName: TextView
    private lateinit var bigDesc: TextView
    private var theme = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        theme = intent.getStringExtra("mode") != "layout"
        Ui.theme = Themes.of(Prefs.theme(this))
        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = Themes.background(this@PickerActivity, Ui.theme)
        }
        val wrap = LinearLayout(this).apply { setPadding(Ui.px(80), Ui.px(44), Ui.px(80), Ui.px(40)) }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(Ui.px(12), Ui.px(12), Ui.px(12), Ui.px(40)) }
        list.addView(Ui.text(this, 48f, Ui.TEXT, bold = true).apply { text = if (theme) "شكل الواجهة" else "توزيع التطبيقات" })
        val ids = ArrayList<Int>()
        if (!theme) ids.add(-1)
        for (i in 0..18) ids.add(i)
        var focusRow: View? = null
        val current = if (theme) Prefs.theme(this) else Prefs.layoutChoice(this)
        for (id in ids) {
            val row = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                contentDescription = (if (theme) "theme-option:" else "layout-option:") + id
                setPadding(Ui.px(16), Ui.px(10), Ui.px(20), Ui.px(10))
                setOnClickListener { choose(id) }
            }
            Ui.card(row)
            row.addView(ImageView(this).apply {
                setImageResource(Themes.thumb(if (id < 0) Prefs.theme(this@PickerActivity) else id)); scaleType = ImageView.ScaleType.CENTER_CROP
                clipToOutline = true; background = Ui.box(Color.BLACK, 10f)
            }, Ui.lp(Ui.px(176), Ui.px(99)))
            row.addView(Ui.text(this, 32f, Ui.TEXT, bold = true).apply {
                text = name(id); setPaddingRelative(Ui.px(20), 0, Ui.px(10), 0); maxLines = 2
            }, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
            val mk = Ui.text(this, 30f, Ui.GOLD, bold = true)
            row.addView(mk); marks[id] = mk
            row.setOnFocusChangeListener { v, has ->
                v.background = if (has) Ui.box(Ui.CARD, Ui.theme.radius, Ui.GOLD, Ui.theme.frame) else Ui.box(Ui.CARD, Ui.theme.radius, Ui.CARD_LINE, 1.5f)
                if (has) preview(id)
            }
            list.addView(row, Ui.lp(Ui.px(620), Ui.WRAP).apply { topMargin = Ui.px(14) })
            if (id == current) focusRow = row
        }
        wrap.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(list) }, Ui.lp(Ui.px(660), Ui.MATCH))
        val pv = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(Ui.px(40), Ui.px(70), 0, 0) }
        pv.addView(Ui.text(this, 30f, Ui.TEXT_SOFT).apply { text = "معاينة قبل الحفظ" })
        big = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; clipToOutline = true; background = Ui.box(Color.BLACK, 20f) }
        pv.addView(big, Ui.lp(Ui.px(960), Ui.px(540)).apply { topMargin = Ui.px(16) })
        bigName = Ui.text(this, 44f, Ui.TEXT, bold = true)
        bigDesc = Ui.text(this, 30f, Ui.TEXT_SOFT).apply { gravity = Gravity.CENTER }
        pv.addView(bigName, Ui.lp(Ui.WRAP, Ui.WRAP).apply { topMargin = Ui.px(20) })
        pv.addView(bigDesc, Ui.lp(Ui.px(900), Ui.WRAP).apply { topMargin = Ui.px(8) })
        pv.addView(Ui.text(this, 30f, Ui.GOLD, bold = true).apply { text = "اضغط موافق للحفظ · رجوع للخروج بدون تغيير" }, Ui.lp(Ui.WRAP, Ui.WRAP).apply { topMargin = Ui.px(16) })
        wrap.addView(pv, LinearLayout.LayoutParams(0, Ui.MATCH, 1f))
        root.addView(wrap, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        setContentView(root)
        mark()
        (focusRow ?: list.getChildAt(1))?.requestFocus()
    }

    private fun name(id: Int): String = when {
        id < 0 -> "حسب الهوية"
        theme -> Themes.label(id)
        else -> Layouts.label(id)
    }

    private fun preview(id: Int) {
        val shown = if (id < 0) Prefs.theme(this) else id
        big.setImageResource(Themes.thumb(shown))
        bigName.text = name(id)
        bigDesc.text = if (theme) Themes.of(shown).sub + " — الخلفية والألوان وشكل التحديد"
        else (Layouts.options.firstOrNull { it.no == shown }?.desc ?: "")
    }

    private fun mark() {
        val cur = if (theme) Prefs.theme(this) else Prefs.layoutChoice(this)
        for ((id, t) in marks) t.text = if (id == cur) "✓ مفعّل" else ""
    }

    private fun choose(id: Int) {
        if (theme) Prefs.setTheme(this, id) else Prefs.setLayoutChoice(this, id)
        mark()
        Toast.makeText(this, "تم الحفظ: " + name(id), Toast.LENGTH_SHORT).show()
    }
}
