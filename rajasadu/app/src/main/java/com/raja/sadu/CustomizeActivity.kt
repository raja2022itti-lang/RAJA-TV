package com.raja.sadu

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** الإعدادات ← تخصيص الواجهة: look, app layout, moving apps, hiding system apps, TV settings. */
class CustomizeActivity : Activity() {
    private lateinit var themeRow: TextView
    private lateinit var layoutRow: TextView
    private lateinit var hideRow: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.theme = Themes.of(Prefs.theme(this))
        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = Themes.background(this@CustomizeActivity, Ui.theme)
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(Ui.px(120), Ui.px(50), Ui.px(120), Ui.px(60)) }
        col.addView(Ui.text(this, 60f, Ui.TEXT, bold = true).apply { text = "تخصيص الواجهة" })
        item(col, "gallery") { startActivity(Intent(this, GalleryActivity::class.java)) }.text = "معرض الواجهات  ·  واجهات المدن والمباريات"
        item(col, "calib").text = "ضبط الصورة حسب مقاس الشاشة"
        themeRow = item(col, "theme") { startActivity(Intent(this, PickerActivity::class.java).putExtra("mode", "theme")) }
        layoutRow = item(col, "layout") { startActivity(Intent(this, PickerActivity::class.java).putExtra("mode", "layout")) }
        item(col, "edit").text = "تعديل الأماكن  ·  حرّك تطبيقاتك بالريموت"
        hideRow = item(col, "hide") {
            Prefs.setHideSystem(this, !Prefs.hideSystem(this)); refresh()
            Toast.makeText(this, if (Prefs.hideSystem(this)) "تطبيقات النظام مخفية" else "رجعت تطبيقات النظام لأماكنها", Toast.LENGTH_SHORT).show()
        }
        item(col, "tv").text = "إعدادات التلفزيون"
        item(col, "credits") { showCredits() }.text = "مصادر صور المعالم"
        val scroll = ScrollView(this).apply { addView(col) }
        root.addView(scroll, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        setContentView(root)
        refresh()
        themeRow.requestFocus()
    }

    private fun item(col: LinearLayout, key: String, act: (() -> Unit)? = null): TextView {
        val t = Ui.text(this, 36f, Ui.TEXT, bold = true).apply {
            contentDescription = "customize:$key"
            gravity = Gravity.CENTER_VERTICAL
            setPadding(Ui.px(40), 0, Ui.px(40), 0)
            setOnClickListener {
                when (key) {
                    "edit" -> {
                        startActivity(Intent(this@CustomizeActivity, MainActivity::class.java).putExtra("edit", true)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                        finish()
                    }
                    "calib" -> {
                        startActivity(Intent(this@CustomizeActivity, MainActivity::class.java).putExtra("calib", true)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                        finish()
                    }
                    "tv" -> try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (e: Exception) {}
                    else -> act?.invoke()
                }
            }
        }
        Ui.card(t)
        col.addView(t, Ui.lp(Ui.px(1100), Ui.px(104)).apply { topMargin = Ui.px(22) })
        return t
    }

    /** Authors and licences of the landmark photos (Wikimedia Commons), as their licences require. */
    private fun showCredits() {
        val txt = try {
            assets.open("photo_credits.txt").bufferedReader().readLines().filter { it.isNotBlank() }.joinToString("\n\n") { l ->
                val f = l.split('\t')
                f.getOrElse(1) { "" } + "\n" + f.getOrElse(3) { "" } + " — " + f.getOrElse(4) { "" } + "\nWikimedia Commons: " + f.getOrElse(2) { "" }
            }
        } catch (e: Exception) { "" }
        android.app.AlertDialog.Builder(this).setTitle("مصادر صور المعالم").setMessage(txt.ifEmpty { "—" })
            .setPositiveButton("تم", null).show()
    }

    private fun refresh() {
        themeRow.text = "شكل الواجهة:  " + Themes.label(Prefs.theme(this))
        val lc = Prefs.layoutChoice(this)
        layoutRow.text = "توزيع التطبيقات:  " + if (lc < 0) "حسب الهوية (" + Layouts.label(Prefs.theme(this)) + ")" else Layouts.label(lc)
        hideRow.text = "إخفاء تطبيقات النظام:  " + if (Prefs.hideSystem(this)) "مفعّل ✓" else "متوقف"
    }

    override fun onResume() { super.onResume(); Ui.theme = Themes.of(Prefs.theme(this)); refresh() }
}
