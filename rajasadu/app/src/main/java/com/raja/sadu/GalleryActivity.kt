package com.raja.sadu

import android.app.Activity
import android.content.Intent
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

/** معرض الواجهات: preview a design, then «تفعيل الواجهة» makes it the home screen. */
class GalleryActivity : Activity() {
    private lateinit var big: ImageView
    private lateinit var bigName: TextView
    private val marks = HashMap<String, TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        val root = FrameLayout(this).apply { layoutDirection = View.LAYOUT_DIRECTION_RTL; setBackgroundColor(Color.rgb(0x0A, 0x0C, 0x12)) }
        val wrap = LinearLayout(this).apply { setPadding(Ui.px(70), Ui.px(40), Ui.px(70), Ui.px(30)) }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(Ui.px(12), Ui.px(12), Ui.px(12), Ui.px(40)) }
        list.addView(Ui.text(this, 48f, Ui.TEXT, bold = true).apply { text = "معرض الواجهات" })
        val keys = Scenes.list.map { it.key }
        list.addView(Ui.text(this, 28f, Ui.TEXT_SOFT).apply { text = Ui.ar(keys.size.toString()) + " واجهة" })
        var focusRow: View? = null
        for (k in keys) {
            val sc = Scenes.of(k)
            val row = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                contentDescription = "scene-option:" + k.ifEmpty { "none" }
                setPadding(Ui.px(14), Ui.px(10), Ui.px(18), Ui.px(10))
                isFocusable = true; isFocusableInTouchMode = true; isClickable = true
                background = Ui.box(Color.argb(0xCC, 0x16, 0x18, 0x20), 18f, Color.argb(0x40, 255, 255, 255), 1.5f)
                setOnFocusChangeListener { v, has ->
                    v.background = Ui.box(Color.argb(0xCC, 0x16, 0x18, 0x20), 18f, if (has) Color.rgb(0xFF, 0xC9, 0x4A) else Color.argb(0x40, 255, 255, 255), if (has) 4f else 1.5f)
                    if (has) preview(k)
                }
                setOnClickListener {
                    if (sc == null || sc.group.isEmpty()) activate(k)
                    else {
                        val prefs = getSharedPreferences("scene_styles", MODE_PRIVATE)
                        android.app.AlertDialog.Builder(this@GalleryActivity)
                            .setTitle(sc.name)
                            .setSingleChoiceItems(if (Cup.active(sc)) Cup.styles else arrayOf("تذاكر ورقية", "شارات مطرّزة"), prefs.getInt(k, if (Cup.active(sc)) Cup.defaultStyle(sc) else 0)) { dialog, style ->
                                prefs.edit().putInt(k, style).apply()
                                dialog.dismiss()
                                activate(k)
                            }.show()
                    }
                }
            }
            row.addView(ImageView(this).apply {
                if (sc != null) setImageResource(sc.previewThumb(this@GalleryActivity)) else setImageResource(R.drawable.layout_00)
                scaleType = ImageView.ScaleType.CENTER_CROP; clipToOutline = true; background = Ui.box(Color.BLACK, 10f)
            }, Ui.lp(Ui.px(192), Ui.px(108)))
            row.addView(Ui.text(this, 30f, Ui.TEXT, bold = true).apply {
                text = sc?.name ?: "بدون معرض (الواجهات العادية)"; setPaddingRelative(Ui.px(18), 0, Ui.px(8), 0); maxLines = 2
            }, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
            val mk = Ui.text(this, 28f, Color.rgb(0xFF, 0xC9, 0x4A), bold = true)
            row.addView(mk); marks[k] = mk
            list.addView(row, Ui.lp(Ui.px(640), Ui.WRAP).apply { topMargin = Ui.px(12) })
            if (k == Prefs.scene(this)) focusRow = row
        }
        wrap.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(list) }, Ui.lp(Ui.px(680), Ui.MATCH))
        val pv = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(Ui.px(36), Ui.px(70), 0, 0) }
        pv.addView(Ui.text(this, 30f, Ui.TEXT_SOFT).apply { text = "معاينة" })
        big = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        pv.addView(big, Ui.lp(Ui.px(1000), Ui.px(563)).apply { topMargin = Ui.px(12) })
        bigName = Ui.text(this, 42f, Ui.TEXT, bold = true)
        pv.addView(bigName, Ui.lp(Ui.WRAP, Ui.WRAP).apply { topMargin = Ui.px(16) })
        pv.addView(Ui.text(this, 32f, Color.rgb(0xFF, 0xC9, 0x4A), bold = true).apply { text = "موافق = تفعيل الواجهة · رجوع للخروج" },
            Ui.lp(Ui.WRAP, Ui.WRAP).apply { topMargin = Ui.px(12) })
        wrap.addView(pv, LinearLayout.LayoutParams(0, Ui.MATCH, 1f))
        root.addView(wrap, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        setContentView(root)
        mark()
        (focusRow ?: list.getChildAt(1))?.requestFocus()
        list.contentDescription = "gallery:" + keys.size
    }

    private fun preview(k: String) {
        val sc = Scenes.of(k)
        // The preview loads the thumbnail first, then the full picture of the chosen design only.
        if (sc != null) big.setImageResource(sc.preview(this)) else big.setImageResource(R.drawable.layout_00)
        bigName.text = sc?.name ?: "الواجهات العادية (حسب تخصيص الواجهة)"
    }

    private fun mark() { val cur = Prefs.scene(this); for ((k, t) in marks) t.text = if (k == cur) "✓ مفعّلة" else "" }

    private fun activate(k: String) {
        Prefs.setScene(this, k)
        mark()
        Toast.makeText(this, "تم تفعيل الواجهة", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }
}
