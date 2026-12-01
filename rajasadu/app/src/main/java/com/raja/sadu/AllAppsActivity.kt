package com.raja.sadu

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView

/** Every installed app in a grid of five per row. */
class AllAppsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            Ui.theme = Themes.of(Prefs.theme(this@AllAppsActivity))
            background = Themes.screen(this@AllAppsActivity)
        }
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.px(100), Ui.px(50), Ui.px(100), Ui.px(70))
            clipChildren = false
            clipToPadding = false
        }
        val cat = intent.getIntExtra("cat", -1)
        val replace = intent.getStringExtra("replace")
        col.addView(Ui.section(this, if (replace != null) "اختر التطبيق اللي يأخذ مكانه" else intent.getStringExtra("title") ?: "كل التطبيقات"))
        scroll.addView(col)
        root.addView(scroll, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        setContentView(root)

        io.execute {
            val apps = MainActivity.installedApps(this).let { l -> if (Prefs.hideSystem(this)) l.filter { !it.system } else l }
                .let { l -> if (cat < 0) l else l.filter { Layouts.category(this, it.pkg) == cat }.ifEmpty { l } }
            uiHandler.post {
                var row: LinearLayout? = null
                apps.forEachIndexed { i, a ->
                    if (i % 5 == 0) {
                        val r = LinearLayout(this).apply {
                            clipChildren = false
                            setPadding(0, Ui.px(14), 0, Ui.px(14))
                        }
                        row = r
                        col.addView(r)
                    }
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(Ui.px(14), Ui.px(14), Ui.px(14), Ui.px(14))
                        contentDescription = a.label
                        setOnClickListener {
                            if (replace == null) { MainActivity.openApp(this@AllAppsActivity, a.pkg, a.label); return@setOnClickListener }
                            // The chosen app takes the picked app's place; the picked one goes where the chosen one was.
                            val order = Prefs.order(this@AllAppsActivity).toMutableList()
                            val i1 = order.indexOf(replace); val i2 = order.indexOf(a.pkg)
                            if (i1 >= 0 && i2 >= 0) { order[i1] = a.pkg; order[i2] = replace; Prefs.setOrder(this@AllAppsActivity, order) }
                            startActivity(Intent(this@AllAppsActivity, MainActivity::class.java).putExtra("reorder", true).putExtra("focus", a.pkg)
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                            finish()
                        }
                    }
                    Ui.card(card)
                    if (a.banner != null) {
                        card.addView(ImageView(this).apply {
                            setImageDrawable(a.banner); scaleType = ImageView.ScaleType.FIT_CENTER
                        }, Ui.lp(Ui.MATCH, Ui.px(118)))
                    } else {
                        card.addView(ImageView(this).apply { setImageDrawable(a.icon) }, Ui.lp(Ui.px(84), Ui.px(84)))
                    }
                    card.addView(Ui.text(this, 26f, Ui.TEXT, bold = true).apply {
                        text = a.label; maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                        gravity = Gravity.CENTER; setPadding(0, Ui.px(10), 0, 0)
                    }, Ui.lp(Ui.MATCH, Ui.WRAP))
                    row?.addView(card, Ui.lp(Ui.px(320), Ui.px(210)).apply { if (i % 5 != 0) marginStart = Ui.px(26) })
                    if (i == 0) card.requestFocus()
                }
            }
        }
    }
}
