package com.raja.lite

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** City for the prayers, and the factory apps that are stopped (by hand or every 30 minutes). */
class SettingsActivity : Activity() {
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var col: LinearLayout
    private lateinit var cityRow: LinearLayout
    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private lateinit var serviceBtn: TextView
    private lateinit var autoBtn: TextView
    private var chosen = HashSet<String>()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Lite.init(this)
        val scroll = ScrollView(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.rgb(0x22, 0x28, 0x38), Color.rgb(0x08, 0x09, 0x0D)))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(Lite.px(110), Lite.px(60), Lite.px(110), Lite.px(80)) }
        scroll.addView(col)
        setContentView(scroll)

        col.addView(Lite.text(this, 52f, Lite.WHITE, bold = true).apply { text = "الإعدادات" })

        section("المدينة (لمواقيت الصلاة)")
        cityRow = LinearLayout(this).apply { setPadding(0, Lite.px(10), 0, Lite.px(10)) }
        col.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(cityRow) })
        showCities()

        section("تنظيف الذاكرة المؤقتة")
        col.addView(Lite.text(this, 26f, Lite.SOFT).apply {
            text = "«نظّف الذاكرة» يضغط «إيقاف إجباري» على كل تطبيق شغّال (غير التطبيقات الجاهزة) ويحسب الذاكرة اللي تحرّرت فعلاً. «امسح الملفات المؤقتة» يمر على كل تطبيق ويمسح ذاكرته المؤقتة من إعدادات الشاشة."
            setLineSpacing(0f, 1.2f)
        })
        val cleanRow1 = LinearLayout(this)
        cleanRow1.addView(button("🧹  نظّف الذاكرة الحين") { cleanNow() }.also { (it.parent as? LinearLayout)?.removeView(it) })
        cleanRow1.addView(button("🗂️  امسح الملفات المؤقتة للتطبيقات") { sweepNow() }.also { (it.parent as? LinearLayout)?.removeView(it) },
            LinearLayout.LayoutParams(-2, Lite.px(84)).apply { marginStart = Lite.px(20) })
        col.addView(cleanRow1, LinearLayout.LayoutParams(-1, Lite.px(84)).apply { topMargin = Lite.px(16) })
        col.addView(Lite.text(this, 26f, Lite.SOFT).apply { text = "التنظيف التلقائي (يصير بس لما الشاشة على الرئيسية والريموت متروك ٥ دقائق):"; setPadding(0, Lite.px(18), 0, 0) })
        cleanChoices = LinearLayout(this).apply { setPadding(0, Lite.px(10), 0, Lite.px(10)) }
        col.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(cleanChoices) })
        cleanInfo = Lite.text(this, 26f, Lite.FAINT)
        col.addView(cleanInfo)
        showCleanChoices()

        section("حاجب الإعلانات")
        col.addView(Lite.text(this, 26f, Lite.SOFT).apply {
            text = "يحجب سيرفرات الإعلانات والتتبع لكل التطبيقات في الشاشة (عن طريق AdGuard DNS). ما يمر من خلاله إلا البحث عن العناوين، " +
                "فما يبطّئ الفيديو. إعلانات يوتيوب ما ينحجب أي شي منها، لأنها تجي من نفس سيرفرات الفيديو."
            setLineSpacing(0f, 1.2f)
        })
        adBtn = button("") { toggleAdBlock() }
        adStatus = Lite.text(this, 26f, Lite.FAINT).apply { setPadding(0, Lite.px(10), 0, 0) }
        col.addView(adStatus)

        section("إيقاف تطبيقات المصنع والتتبع")
        col.addView(Lite.text(this, 26f, Lite.SOFT).apply {
            text = "يضغط «إيقاف إجباري» بدالك في إعدادات الشاشة لكل تطبيق مختار. ما يحذف شي، والتطبيق يرجع لو فتحته بنفسك. " +
                "الصورة والصوت ومداخل HDMI والريموت والشبكة وقوقل بلاي والبحث الصوتي ما تنلمس."
            setLineSpacing(0f, 1.2f)
        })
        serviceBtn = button("") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        val actions = LinearLayout(this)
        actions.addView(button("⏹  أوقفها الحين") { stopNow() }.also { (it.parent as? LinearLayout)?.removeView(it) })
        autoBtn = button("") { Prefs.setAutoStop(this, !Prefs.autoStop(this)); Stopper.schedule(this); showState() }
        (autoBtn.parent as? LinearLayout)?.removeView(autoBtn)
        actions.addView(autoBtn, LinearLayout.LayoutParams(-2, Lite.px(84)).apply { marginStart = Lite.px(20) })
        col.addView(actions, LinearLayout.LayoutParams(-1, Lite.px(84)).apply { topMargin = Lite.px(16) })
        val forever = LinearLayout(this)
        forever.addView(button("⛔  عطّلها نهائياً") { disableNow() }.also { (it.parent as? LinearLayout)?.removeView(it) })
        forever.addView(button("↩  رجّع الكل") { restoreNow() }.also { (it.parent as? LinearLayout)?.removeView(it) },
            LinearLayout.LayoutParams(-2, Lite.px(84)).apply { marginStart = Lite.px(20) })
        col.addView(forever, LinearLayout.LayoutParams(-1, Lite.px(84)).apply { topMargin = Lite.px(16) })
        status = Lite.text(this, 26f, Lite.FAINT).apply { setPadding(0, Lite.px(12), 0, 0) }
        col.addView(status)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, Lite.px(16), 0, 0) }
        col.addView(list)

        section("تطبيقات تبقى جاهزة (ما تنوقف، فتفتح أسرع)")
        warmMode = LinearLayout(this).apply { setPadding(0, Lite.px(10), 0, Lite.px(10)) }
        col.addView(warmMode)
        warmList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(warmList)
        showWarm()

        section("التتبع من قوقل")
        col.addView(Lite.text(this, 26f, Lite.SOFT).apply {
            text = "طفّ «الاستخدام والتشخيص» و«تخصيص الإعلانات» مرة وحدة من إعدادات الشاشة، ويبقون مطفيين."
        })
        val priv = LinearLayout(this)
        // Google TV refuses the direct privacy/ads screens from other apps, so open the TV's settings home with a hint.
        fun tvSettings(hint: String) {
            Toast.makeText(this, hint, Toast.LENGTH_LONG).show()
            try { startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
        }
        priv.addView(button("الخصوصية") { tvSettings("اختر «الخصوصية» ← «الاستخدام والتشخيص» وطفّه") }.also { (it.parent as? LinearLayout)?.removeView(it) })
        priv.addView(button("الإعلانات") { tvSettings("اختر «الخصوصية» ← «الإعلانات» ← «حذف معرّف الإعلانات»") }
            .also { (it.parent as? LinearLayout)?.removeView(it) }, LinearLayout.LayoutParams(-2, Lite.px(84)).apply { marginStart = Lite.px(20) })
        col.addView(priv, LinearLayout.LayoutParams(-1, Lite.px(84)).apply { topMargin = Lite.px(16) })

        io.execute {
            val c = Stopper.candidates(this); val sel = Stopper.chosen(this)
            ui.post { chosen = HashSet(sel); showList(c) }
        }
    }

    override fun onResume() { super.onResume(); showState(); showAd() }

    private lateinit var adBtn: TextView
    private lateinit var adStatus: TextView

    private fun showAd() {
        val on = Prefs.adBlock(this)
        adBtn.text = if (on) "✓ حاجب الإعلانات شغّال (اضغط للإيقاف)" else "🛡  شغّل حاجب الإعلانات"
        adStatus.text = if (on && AdBlockService.running) "يشتغل الحين، ويرجع يشتغل لحاله لما تشغّل الشاشة" else if (on) "يبدأ خلال ثواني…" else "مطفي"
    }

    private fun toggleAdBlock() {
        if (Prefs.adBlock(this)) { Prefs.setAdBlock(this, false); AdBlockService.stop(this); ui.postDelayed({ showAd() }, 500); return }
        val ask = android.net.VpnService.prepare(this)
        if (ask != null) {
            Toast.makeText(this, "وافق على طلب «الاتصال» اللي بيطلع: هو بس لحجب الإعلانات داخل الشاشة", Toast.LENGTH_LONG).show()
            try { startActivityForResult(ask, 41) } catch (_: Exception) { Toast.makeText(this, "الشاشة ما تسمح بالحاجب", Toast.LENGTH_LONG).show() }
            return
        }
        startAd()
    }

    private fun startAd() {
        Prefs.setAdBlock(this, true); AdBlockService.startIfOn(this)
        showAd(); ui.postDelayed({ showAd() }, 1500)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == 41 && res == RESULT_OK) startAd()
        else if (req == 41) Toast.makeText(this, "ما تمت الموافقة، الحاجب مطفي", Toast.LENGTH_SHORT).show()
    }

    private fun open(action: String) {
        try { startActivity(Intent(action)) } catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }

    private fun section(t: String) {
        col.addView(Lite.text(this, 34f, Lite.WHITE, bold = true).apply { text = t }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = Lite.px(50); bottomMargin = Lite.px(10) })
    }

    private fun pill(v: TextView, on: Boolean) {
        v.background = Lite.box(if (on) Color.WHITE else Color.argb(0x22, 255, 255, 255), 40f)
        v.setTextColor(if (on) Color.rgb(0x10, 0x12, 0x18) else Lite.WHITE)
    }

    private fun button(t: String, act: () -> Unit): TextView {
        val v = Lite.text(this, 30f, Lite.WHITE, bold = true).apply {
            text = t; gravity = Gravity.CENTER; isFocusable = true
            setPadding(Lite.px(40), 0, Lite.px(40), 0)
            setOnClickListener { act() }
            setOnFocusChangeListener { v, has -> pill(v as TextView, has); v.animate().scaleX(if (has) 1.06f else 1f).scaleY(if (has) 1.06f else 1f).setDuration(120).start() }
        }
        pill(v, false)
        col.addView(v, LinearLayout.LayoutParams(-2, Lite.px(84)).apply { topMargin = Lite.px(16) })
        return v
    }

    private fun showState() {
        val ready = Stopper.ready(this)
        serviceBtn.text = if (ready) "✓ خدمة RAJA OS Lite مفعّلة" else "① فعّل خدمة RAJA OS Lite (إمكانية الوصول)"
        autoBtn.text = if (Prefs.autoStop(this)) "✓ تلقائي كل ٣٠ دقيقة" else "التلقائي: مطفي"
        val last = Prefs.lastStop(this)
        status.text = (if (last == 0L) "ما تم الإيقاف للحين" else "آخر إيقاف: " + SimpleDateFormat("h:mm a", Locale("ar")).format(Date(last)) +
            " (" + Lite.ar(Prefs.lastStopCount(this)) + " تطبيق)") + "  ·  التلقائي يشتغل بس لما الشاشة على الرئيسية والريموت متروك ٣ دقائق"
    }

    private fun needService(): Boolean {
        if (Stopper.ready(this)) return false
        Toast.makeText(this, "فعّل خدمة RAJA OS Lite من إمكانية الوصول أول، وارجع اضغط مرة ثانية", Toast.LENGTH_LONG).show()
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); return true
    }

    private fun disableNow() {
        if (needService()) return
        Prefs.setStopList(this, chosen)
        Toast.makeText(this, "بدأ التعطيل: الشاشة بتتنقل بين التطبيقات شوي، لا تلمس الريموت", Toast.LENGTH_LONG).show()
        val app = applicationContext; val pick = chosen.toList()
        Thread {
            val r = Stopper.disableAll(app, pick)
            ui.post {
                Toast.makeText(app, if (r == null) "فيه عملية شغّالة من قبل" else
                    "تعطّل نهائياً " + Lite.ar(r.disabled) + " تطبيق" + (if (r.stopped > 0) "، و" + Lite.ar(r.stopped) + " ما فيها زر تعطيل فانوقفت بس" else ""),
                    Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun restoreNow() {
        if (needService()) return
        if (Prefs.disabled(this).isEmpty()) { Toast.makeText(this, "ما فيه تطبيقات معطّلة من RAJA OS Lite", Toast.LENGTH_SHORT).show(); return }
        Toast.makeText(this, "أرجّع التطبيقات المعطّلة… لا تلمس الريموت", Toast.LENGTH_LONG).show()
        val app = applicationContext
        Thread {
            val n = Stopper.restoreAll(app)
            ui.post { Toast.makeText(app, if (n == null) "فيه عملية شغّالة من قبل" else "رجع " + Lite.ar(n) + " تطبيق", Toast.LENGTH_LONG).show() }
        }.start()
    }

    private fun stopNow() {
        if (!Stopper.ready(this)) {
            Toast.makeText(this, "فعّل خدمة RAJA OS Lite من إمكانية الوصول أول، وارجع اضغط مرة ثانية", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); return
        }
        Prefs.setStopList(this, chosen)
        Toast.makeText(this, "بدأ الإيقاف: الشاشة بتتنقل بين التطبيقات شوي، لا تلمس الريموت", Toast.LENGTH_LONG).show()
        val app = applicationContext; val pick = chosen.toList()
        Thread {
            val n = Stopper.run(app, pick)
            ui.post { Toast.makeText(app, if (n == null) "الإيقاف شغّال من قبل" else "تم إيقاف " + Lite.ar(n) + " تطبيق من تطبيقات المصنع", Toast.LENGTH_LONG).show(); if (n == 0) seen() }
        }.start()
    }

    private fun showList(c: List<Stopper.App>) {
        list.removeAllViews()
        if (c.isEmpty()) { list.addView(Lite.text(this, 28f, Lite.SOFT).apply { text = "ما لقيت تطبيقات مصنع زايدة" }); return }
        for (app in c) {
            val v = Lite.text(this, 28f, Lite.WHITE).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.START; isFocusable = true
                setPadding(Lite.px(28), 0, Lite.px(28), 0)
                fun paint(has: Boolean) {
                    val on = app.pkg in chosen
                    text = (if (on) "☑  " else "☐  ") + app.label + "   ·   " + app.pkg + if (app.suggested) "   (مقترح)" else ""
                    background = Lite.box(if (has) Color.argb(0x40, 255, 255, 255) else Color.argb(0x12, 255, 255, 255), 20f)
                }
                paint(false)
                setOnFocusChangeListener { _, has -> paint(has) }
                setOnClickListener { if (!chosen.remove(app.pkg)) chosen.add(app.pkg); Prefs.setStopList(this@SettingsActivity, chosen); paint(true) }
            }
            list.addView(v, LinearLayout.LayoutParams(-1, Lite.px(72)).apply { topMargin = Lite.px(10) })
        }
    }

    private lateinit var warmMode: LinearLayout
    private lateinit var warmList: LinearLayout

    private fun showWarm() {
        warmMode.removeAllViews()
        val m = Warm.mode(this)
        listOf("التطبيقات اللي أختارها", "آخر تطبيق فتحته بس").forEachIndexed { i, n ->
            val v = Lite.text(this, 28f, Lite.WHITE, bold = true).apply {
                text = (if (i == m) "✓ " else "") + n; gravity = Gravity.CENTER; isFocusable = true
                setPadding(Lite.px(30), 0, Lite.px(30), 0)
                background = Lite.box(if (i == m) Color.argb(0x55, 255, 255, 255) else Color.argb(0x18, 255, 255, 255), 36f)
                setOnFocusChangeListener { v, has -> (v as TextView).setTextColor(if (has) Color.rgb(0x10, 0x12, 0x18) else Lite.WHITE)
                    v.background = Lite.box(if (has) Color.WHITE else if (i == m) Color.argb(0x55, 255, 255, 255) else Color.argb(0x18, 255, 255, 255), 36f) }
                setOnClickListener { Warm.setMode(this@SettingsActivity, i); showWarm(); warmMode.getChildAt(i)?.requestFocus() }
            }
            warmMode.addView(v, LinearLayout.LayoutParams(-2, Lite.px(72)).apply { if (i > 0) marginStart = Lite.px(14) })
        }
        warmList.removeAllViews()
        if (m == 1) {
            val last = Warm.last(this)
            val name = last?.let { l -> Warm.apps(this).firstOrNull { it.first == l }?.second } ?: "ما فتحت تطبيق للحين"
            warmList.addView(Lite.text(this, 26f, Lite.SOFT).apply { text = "الجاهز الحين: " + name; setPadding(0, Lite.px(6), 0, 0) })
            return
        }
        val on = Warm.list(this).toMutableSet()
        var row: LinearLayout? = null
        Warm.apps(this).forEachIndexed { i, (pkg, label) ->
            if (i % 3 == 0) { row = LinearLayout(this); warmList.addView(row, LinearLayout.LayoutParams(-1, Lite.px(72)).apply { topMargin = Lite.px(10) }) }
            val v = Lite.text(this, 26f, Lite.WHITE).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.START; isFocusable = true; maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END; setPadding(Lite.px(24), 0, Lite.px(24), 0)
                fun paint(has: Boolean) {
                    text = (if (pkg in on) "☑  " else "☐  ") + label
                    background = Lite.box(if (has) Color.argb(0x40, 255, 255, 255) else Color.argb(0x12, 255, 255, 255), 20f)
                }
                paint(false)
                setOnFocusChangeListener { _, has -> paint(has) }
                setOnClickListener { if (Warm.toggle(this@SettingsActivity, pkg)) on.add(pkg) else on.remove(pkg); paint(true) }
            }
            row!!.addView(v, LinearLayout.LayoutParams(0, -1, 1f).apply { if (i % 3 > 0) marginStart = Lite.px(14) })
        }
    }

    private lateinit var cleanChoices: LinearLayout
    private lateinit var cleanInfo: TextView

    private fun showCleanChoices() {
        cleanChoices.removeAllViews()
        val sel = Cleaner.choice(this)
        Cleaner.names.forEachIndexed { i, n ->
            val v = Lite.text(this, 28f, Lite.WHITE, bold = true).apply {
                text = (if (i == sel) "✓ " else "") + n; gravity = Gravity.CENTER; isFocusable = true
                setPadding(Lite.px(30), 0, Lite.px(30), 0)
                background = Lite.box(if (i == sel) Color.argb(0x55, 255, 255, 255) else Color.argb(0x18, 255, 255, 255), 36f)
                setOnFocusChangeListener { v, has -> (v as TextView).setTextColor(if (has) Color.rgb(0x10, 0x12, 0x18) else Lite.WHITE)
                    v.background = Lite.box(if (has) Color.WHITE else if (i == sel) Color.argb(0x55, 255, 255, 255) else Color.argb(0x18, 255, 255, 255), 36f) }
                setOnClickListener { Cleaner.setChoice(this@SettingsActivity, i); showCleanChoices(); cleanChoices.getChildAt(i)?.requestFocus() }
            }
            cleanChoices.addView(v, LinearLayout.LayoutParams(-2, Lite.px(72)).apply { if (i > 0) marginStart = Lite.px(14) })
        }
        val last = Cleaner.lastRun(this)
        cleanInfo.text = if (last == 0L) "ما تم التنظيف للحين" else "آخر تنظيف: " + SimpleDateFormat("h:mm a  d/M", Locale("ar")).format(Date(last))
    }

    private fun cleanNow() {
        if (needService()) return
        Toast.makeText(this, "بدأ التنظيف: يوقف التطبيقات الشغّالة من إعدادات الشاشة، دقيقة تقريباً، لا تلمس الريموت", Toast.LENGTH_LONG).show()
        val app = applicationContext
        Thread {
            val r = Cleaner.deep(app)
            ui.post {
                Toast.makeText(app, if (r == null) "فيه عملية شغّالة من قبل" else
                    "تم: انوقف " + Lite.ar(r.apps) + " تطبيق كان شغّال، وتحرّر " + Lite.ar(r.freedMb.toInt()) + " ميجا من الذاكرة", Toast.LENGTH_LONG).show()
                if (r != null && r.apps == 0) seen()
            }
        }.start()
    }

    /** When nothing was pressed: show what the TV's page said, so the words can be matched to this TV. */
    private fun seen() {
        if (Stopper.lastSeen.isEmpty()) return
        status.text = "ما لقيت الزر. الكلمات اللي ظهرت في صفحة التطبيق: " + Stopper.lastSeen
        status.setTextColor(Color.rgb(0xFF, 0xD0, 0x80))
    }

    private fun sweepNow() {
        if (needService()) return
        Toast.makeText(this, "بدأ المسح: الشاشة بتتنقل بين التطبيقات دقيقة أو دقيقتين، لا تلمس الريموت", Toast.LENGTH_LONG).show()
        val app = applicationContext
        Thread {
            val r = CacheSweep.run(app)
            ui.post { Toast.makeText(app, if (r == null) "فيه عملية شغّالة من قبل" else "تم مسح الملفات المؤقتة لـ " + Lite.ar(r.apps) + " تطبيق، وتوفّر " + Lite.ar(r.freedMb.toInt()) + " ميجا", Toast.LENGTH_LONG).show() }
        }.start()
    }

    private fun showCities() {
        cityRow.removeAllViews()
        val sel = Prefs.city(this)
        Cities.list.forEachIndexed { i, c ->
            val v = Lite.text(this, 28f, Lite.WHITE, bold = true).apply {
                text = (if (i == sel) "✓ " else "") + c.name; gravity = Gravity.CENTER; isFocusable = true
                setPadding(Lite.px(30), 0, Lite.px(30), 0)
                background = Lite.box(if (i == sel) Color.argb(0x55, 255, 255, 255) else Color.argb(0x18, 255, 255, 255), 36f)
                setOnFocusChangeListener { v, has -> v.animate().scaleX(if (has) 1.08f else 1f).scaleY(if (has) 1.08f else 1f).setDuration(120).start()
                    (v as TextView).setTextColor(if (has) Color.rgb(0x10, 0x12, 0x18) else Lite.WHITE)
                    v.background = Lite.box(if (has) Color.WHITE else if (i == sel) Color.argb(0x55, 255, 255, 255) else Color.argb(0x18, 255, 255, 255), 36f) }
                setOnClickListener { Prefs.setCity(this@SettingsActivity, i); showCities(); cityRow.getChildAt(i)?.requestFocus() }
            }
            cityRow.addView(v, LinearLayout.LayoutParams(-2, Lite.px(72)).apply { if (i > 0) marginStart = Lite.px(14) })
        }
    }
}
