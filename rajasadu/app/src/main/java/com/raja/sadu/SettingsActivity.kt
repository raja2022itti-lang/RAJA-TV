package com.raja.sadu

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Settings: favourite clubs (up to 4) and the city used for prayer times and weather. */
class SettingsActivity : Activity() {

    private lateinit var counter: TextView
    private lateinit var layoutCard: TextView
    private lateinit var chosenRow: LinearLayout
    private lateinit var results: LinearLayout
    private lateinit var search: EditText
    private lateinit var cityRow: LinearLayout
    private var all: List<Club> = emptyList()
    private var chosen = mutableListOf<Club>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        chosen = Prefs.clubs(this).toMutableList()

        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            Ui.theme = Themes.of(Prefs.theme(this@SettingsActivity))
            background = Themes.screen(this@SettingsActivity)
        }
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.px(120), Ui.px(50), Ui.px(120), Ui.px(80))
        }
        scroll.addView(col)
        root.addView(scroll, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        setContentView(root)

        col.addView(Ui.text(this, 64f, Ui.TEXT, bold = true).apply { text = "الإعدادات" })

        // Appearance → app layout.
        col.addView(Ui.section(this, "الواجهة"))
        layoutCard = Ui.text(this, 34f, Ui.TEXT, bold = true).apply {
            contentDescription = "تخصيص الواجهة"
            gravity = Gravity.CENTER_VERTICAL
            setPadding(Ui.px(36), 0, Ui.px(36), 0)
            setOnClickListener { startActivity(android.content.Intent(this@SettingsActivity, CustomizeActivity::class.java)) }
        }
        Ui.card(layoutCard, 24f)
        col.addView(layoutCard, Ui.lp(Ui.px(820), Ui.px(96)).apply { leftMargin = Ui.px(10); rightMargin = Ui.px(10) })

        // Favourite clubs.
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(Ui.section(this, "أنديتي المفضلة"))
        head.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        counter = Ui.text(this, 34f, Ui.GOLD, bold = true)
        head.addView(counter)
        col.addView(head)

        chosenRow = LinearLayout(this).apply { clipChildren = false; clipToPadding = false; setPadding(Ui.px(10), Ui.px(10), Ui.px(10), Ui.px(10)) }
        col.addView(HRow(this, chosenRow))

        search = EditText(this).apply {
            hint = "ابحث باسم النادي… مثل الهلال أو Real Madrid"
            setHintTextColor(Ui.TEXT_SOFT)
            setTextColor(Ui.TEXT)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, 36f * Ui.s)
            isSingleLine = true
            typeface = Ui.arabic(this@SettingsActivity, false)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(Ui.px(30), Ui.px(20), Ui.px(30), Ui.px(20))
            background = Ui.box(Ui.CARD, 22f, Ui.CARD_LINE, 1.5f)
            setOnFocusChangeListener { v, has -> v.background = if (has) Ui.box(Ui.CARD, 22f, Ui.GOLD, 4f) else Ui.box(Ui.CARD, 22f, Ui.CARD_LINE, 1.5f) }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) { showResults() }
            })
        }
        col.addView(search, Ui.lp(Ui.MATCH, Ui.WRAP).apply { topMargin = Ui.px(20) })

        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, Ui.px(10), 0, 0) }
        col.addView(results)
        results.addView(Ui.text(this, 30f, Ui.TEXT_SOFT).apply { text = "جارٍ تحميل قائمة الأندية…"; setPadding(0, Ui.px(20), 0, 0) })

        // City for prayer times and weather.
        col.addView(Ui.section(this, "المدينة (لأوقات الصلاة والطقس)"))
        cityRow = LinearLayout(this).apply { clipChildren = false; clipToPadding = false; setPadding(Ui.px(10), Ui.px(10), Ui.px(10), Ui.px(10)) }
        col.addView(HRow(this, cityRow))
        showCities()

        // Memory and temporary files: clean now, or by itself every 10 minutes up to every 24 hours.
        col.addView(Ui.section(this, "تنظيف الذاكرة المؤقتة وتخفيف النظام"))
        val cleanNow = Ui.text(this, 32f, Ui.TEXT, bold = true).apply {
            text = "🧹 نظّف الحين"; gravity = Gravity.CENTER; contentDescription = "clean:now"
            setPadding(Ui.px(36), 0, Ui.px(36), 0)
            setOnClickListener { v ->
                (v as android.widget.TextView).text = "جارٍ التنظيف…"; v.isEnabled = false
                Emblem.clear(); Material.clear()
                io.execute {
                    val r = Cleaner.run(this@SettingsActivity)
                    uiHandler.post {
                        v.text = "🧹 نظّف الحين"; v.isEnabled = true; showCleanInfo()
                        android.widget.Toast.makeText(this@SettingsActivity,
                            "تم التنظيف: تحرّر " + r.freedMb + " ميجا من الذاكرة، ومسحت " + r.cacheMb + " ميجا ملفات مؤقتة، وأوقفت " + r.apps + " تطبيق شغّال بالخلفية",
                            android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        Ui.card(cleanNow, 40f)
        col.addView(cleanNow, Ui.lp(Ui.WRAP, Ui.px(90)).apply { leftMargin = Ui.px(10); topMargin = Ui.px(6) })
        // The TV's own temporary files: every app's cache, through the TV's settings.
        val deep = Ui.text(this, 32f, Ui.TEXT, bold = true).apply {
            text = "🗂️ امسح الذاكرة المؤقتة لكل تطبيقات الشاشة"; gravity = Gravity.CENTER; contentDescription = "clean:cache"
            setPadding(Ui.px(36), 0, Ui.px(36), 0)
            setOnClickListener {
                if (!CacheSweep.ready(this@SettingsActivity)) {
                    android.widget.Toast.makeText(this@SettingsActivity,
                        "فعّل خدمة «RAJA OS» من إعدادات إمكانية الوصول أولاً (نفس خدمة زر Home)، وبعدها ارجع واضغط مرة ثانية",
                        android.widget.Toast.LENGTH_LONG).show()
                    try { startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) } catch (_: Exception) {}
                    return@setOnClickListener
                }
                android.widget.Toast.makeText(this@SettingsActivity, "بدأ المسح: بتتنقّل الشاشة بين التطبيقات دقيقة أو دقيقتين، لا تلمس الريموت", android.widget.Toast.LENGTH_LONG).show()
                val app = applicationContext
                Thread {
                    val r = CacheSweep.run(app)
                    uiHandler.post {
                        android.widget.Toast.makeText(app,
                            if (r == null) "المسح شغّال من قبل" else "تم مسح الذاكرة المؤقتة لـ " + r.apps + " تطبيق، وتوفّر " + r.freedMb + " ميجا",
                            android.widget.Toast.LENGTH_LONG).show()
                    }
                }.start()
            }
        }
        Ui.card(deep, 40f)
        col.addView(deep, Ui.lp(Ui.WRAP, Ui.px(90)).apply { leftMargin = Ui.px(10); topMargin = Ui.px(14) })
        col.addView(Ui.text(this, 28f, Ui.TEXT_SOFT).apply { text = "التنظيف التلقائي (مسح ذاكرة التطبيقات يصير بس لما الشاشة على الرئيسية والريموت متروك ٥ دقائق):"; setPadding(Ui.px(10), Ui.px(18), 0, 0) })
        cleanRow = LinearLayout(this).apply { clipChildren = false; clipToPadding = false; setPadding(Ui.px(10), Ui.px(10), Ui.px(10), Ui.px(10)) }
        col.addView(HRow(this, cleanRow))
        cleanInfo = Ui.text(this, 26f, Ui.TEXT_SOFT).apply { setPadding(Ui.px(10), Ui.px(4), 0, 0) }
        col.addView(cleanInfo)
        showCleanChoices()

        // Apps that stay ready: never cleaned or stopped, so they open fast.
        col.addView(Ui.text(this, 28f, Ui.TEXT_SOFT).apply { text = "تطبيقات تبقى جاهزة (ما ينظفها ولا يوقفها، فتفتح أسرع):"; setPadding(Ui.px(10), Ui.px(22), 0, 0) })
        warmMode = LinearLayout(this).apply { clipChildren = false; clipToPadding = false; setPadding(Ui.px(10), Ui.px(10), Ui.px(10), Ui.px(10)) }
        col.addView(HRow(this, warmMode))
        warmList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(Ui.px(10), 0, Ui.px(10), 0) }
        col.addView(warmList)
        showWarm()

        // Update / re-install (also unlocks the Home-button setting after a Downloader install).
        col.addView(Ui.section(this, "التطبيق"))
        val upd = Ui.text(this, 32f, Ui.TEXT, bold = true).apply {
            text = "تحديث RAJA OS السدو وفتح قفل زر Home"
            gravity = Gravity.CENTER
            setPadding(Ui.px(36), 0, Ui.px(36), 0)
            setOnClickListener { SelfUpdate.start(this@SettingsActivity) }
        }
        Ui.card(upd, 40f)
        col.addView(upd, Ui.lp(Ui.WRAP, Ui.px(90)).apply { leftMargin = Ui.px(10); topMargin = Ui.px(6) })

        showChosen()
        io.execute {
            val list = Schedule.clubs(this)
            // Clubs with an Arabic name first (Saudi, Gulf and the big European clubs), then the rest.
            val sorted = list.sortedWith(compareBy<Club>({ if (it.name != it.en) 0 else 1 }, { it.name }))
            uiHandler.post {
                all = sorted
                if (all.isEmpty()) {
                    results.removeAllViews()
                    results.addView(Ui.text(this, 30f, Ui.TEXT_SOFT).apply {
                        text = "تعذّر تحميل قائمة الأندية. تأكد من الاتصال بالإنترنت وارجع للصفحة."
                        setPadding(0, Ui.px(20), 0, 0)
                    })
                } else showResults()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        layoutCard.text = "تخصيص الواجهة:  " + Themes.label(Prefs.theme(this))
    }

    private fun showChosen() {
        counter.text = Ui.ar(chosen.size) + " من " + Ui.ar(4)
        chosenRow.removeAllViews()
        if (chosen.isEmpty()) {
            chosenRow.addView(Ui.text(this, 30f, Ui.TEXT_SOFT).apply { text = "ما اخترت أندية بعد. ابحث تحت واضغط موافق للإضافة." })
            return
        }
        chosen.forEachIndexed { i, club ->
            val chip = LinearLayout(this).apply {
                tag = "chip:" + club.id
                gravity = Gravity.CENTER_VERTICAL
                setPadding(Ui.px(22), 0, Ui.px(22), 0)
                setOnClickListener {
                    chosen.removeAll { it.id == club.id }
                    save()
                    Toast.makeText(this@SettingsActivity, "حُذف ${club.name}", Toast.LENGTH_SHORT).show()
                }
            }
            Ui.card(chip)
            val logo = ImageView(this)
            Logos.into(logo, club.logo)
            chip.addView(logo, Ui.lp(Ui.px(52), Ui.px(52)))
            chip.addView(Ui.text(this, 30f, Ui.TEXT, bold = true).apply {
                text = club.name; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPadding(Ui.px(14), 0, Ui.px(14), 0)
            }, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
            chip.addView(Ui.text(this, 26f, Color.rgb(0xF0, 0x9A, 0x8A), bold = true).apply { text = "✕ حذف" })
            chosenRow.addView(chip, Ui.lp(Ui.px(400), Ui.px(96)).apply { if (i > 0) marginStart = Ui.px(22) })
        }
    }

    private fun save() {
        Prefs.setClubs(this, chosen)
        val tag = currentFocus?.tag
        val hadChip = chosenRow.hasFocus()
        showChosen()
        showResults()
        val again = if (tag != null) window.decorView.findViewWithTag<View>(tag) else null
        when {
            again != null -> again.requestFocus()
            hadChip && chosen.isNotEmpty() -> chosenRow.getChildAt(0).requestFocus()
            else -> search.requestFocus()
        }
    }

    private fun showResults() {
        if (all.isEmpty()) return
        val q = Schedule.key(search.text.toString())
        val found = (if (q.isEmpty()) all else all.filter { Schedule.key(it.name).contains(q) || Schedule.key(it.en).contains(q) }).take(12)
        results.removeAllViews()
        if (found.isEmpty()) {
            results.addView(Ui.text(this, 30f, Ui.TEXT_SOFT).apply {
                text = "ما لقينا نادي بهذا الاسم في جدول المباريات الحالي."; setPadding(0, Ui.px(20), 0, 0)
            })
            return
        }
        for (club in found) {
            val added = chosen.any { it.id == club.id }
            val row = LinearLayout(this).apply {
                tag = "club:" + club.id
                gravity = Gravity.CENTER_VERTICAL
                setPadding(Ui.px(24), 0, Ui.px(24), 0)
                setOnClickListener {
                    when {
                        chosen.any { it.id == club.id } -> Toast.makeText(this@SettingsActivity, "${club.name} مضاف من قبل", Toast.LENGTH_SHORT).show()
                        chosen.size >= 4 -> Toast.makeText(this@SettingsActivity, "الحد ٤ أندية. احذف نادي أولًا", Toast.LENGTH_SHORT).show()
                        else -> { chosen.add(club); save() }
                    }
                }
            }
            Ui.card(row, 18f)
            val logo = ImageView(this)
            Logos.into(logo, club.logo)
            row.addView(logo, Ui.lp(Ui.px(50), Ui.px(50)))
            row.addView(Ui.text(this, 32f, Ui.TEXT, bold = true).apply { text = club.name; setPadding(Ui.px(18), 0, Ui.px(18), 0) })
            if (club.name != club.en) row.addView(Ui.text(this, 24f, Ui.TEXT_SOFT).apply { text = club.en })
            row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            row.addView(Ui.text(this, 28f, if (added) Ui.TEXT_SOFT else Ui.GOLD, bold = true).apply { text = if (added) "مضاف ✓" else "+ إضافة" })
            results.addView(row, Ui.lp(Ui.MATCH, Ui.px(84)).apply { topMargin = Ui.px(12) })
        }
    }

    private lateinit var cleanRow: LinearLayout
    private lateinit var cleanInfo: android.widget.TextView

    private lateinit var warmMode: LinearLayout
    private lateinit var warmList: LinearLayout

    private fun showWarm() {
        warmMode.removeAllViews()
        val m = Warm.mode(this)
        listOf("التطبيقات اللي أختارها", "آخر تطبيق فتحته بس").forEachIndexed { i, n ->
            val chip = Ui.text(this, 30f, if (i == m) Ui.GOLD else Ui.TEXT, bold = true).apply {
                text = if (i == m) "✓ " + n else n; gravity = Gravity.CENTER; contentDescription = "warm:mode$i"
                setPadding(Ui.px(30), 0, Ui.px(30), 0)
                setOnClickListener { Warm.setMode(this@SettingsActivity, i); showWarm(); warmMode.getChildAt(i)?.requestFocus() }
            }
            Ui.card(chip, 40f)
            warmMode.addView(chip, Ui.lp(Ui.WRAP, Ui.px(80)).apply { if (i > 0) marginStart = Ui.px(18) })
        }
        warmList.removeAllViews()
        if (m == 1) {
            val last = Warm.last(this)
            val name = last?.let { l -> Warm.apps(this).firstOrNull { it.first == l }?.second } ?: "ما فتحت تطبيق للحين"
            warmList.addView(Ui.text(this, 28f, Ui.TEXT_SOFT).apply { text = "الجاهز الحين: " + name; setPadding(0, Ui.px(6), 0, 0) })
            return
        }
        val on = Warm.list(this)
        // any number of apps, three to a row
        var row: LinearLayout? = null
        Warm.apps(this).forEachIndexed { i, (pkg, label) ->
            if (i % 3 == 0) { row = LinearLayout(this).apply { clipChildren = false; clipToPadding = false }; warmList.addView(row, Ui.lp(Ui.MATCH, Ui.px(84)).apply { topMargin = Ui.px(12) }) }
            val chip = Ui.text(this, 28f, if (pkg in on) Ui.GOLD else Ui.TEXT, bold = pkg in on).apply {
                text = (if (pkg in on) "☑  " else "☐  ") + label; gravity = Gravity.CENTER_VERTICAL or Gravity.START
                maxLines = 1; ellipsize = TextUtils.TruncateAt.END; contentDescription = "warm:" + pkg
                setPadding(Ui.px(24), 0, Ui.px(24), 0)
                setOnClickListener { v ->
                    val now = Warm.toggle(this@SettingsActivity, pkg)
                    (v as android.widget.TextView).text = (if (now) "☑  " else "☐  ") + label
                    v.setTextColor(if (now) Ui.GOLD else Ui.TEXT)
                }
            }
            Ui.card(chip, 30f)
            row!!.addView(chip, LinearLayout.LayoutParams(0, Ui.MATCH, 1f).apply { if (i % 3 > 0) marginStart = Ui.px(16) })
        }
    }

    private fun showCleanInfo() {
        val last = Cleaner.lastRun(this)
        cleanInfo.text = if (last == 0L) "ما تم التنظيف للحين" else "آخر تنظيف: " + java.text.SimpleDateFormat("h:mm a  d/M", java.util.Locale("ar")).format(java.util.Date(last))
    }

    private fun showCleanChoices() {
        cleanRow.removeAllViews()
        val sel = Cleaner.choice(this)
        Cleaner.names.forEachIndexed { i, n ->
            val chip = Ui.text(this, 30f, if (i == sel) Ui.GOLD else Ui.TEXT, bold = true).apply {
                text = if (i == sel) "✓ " + n else n
                gravity = Gravity.CENTER; contentDescription = "clean:" + Cleaner.every[i]
                setPadding(Ui.px(30), 0, Ui.px(30), 0)
                setOnClickListener {
                    Cleaner.setChoice(this@SettingsActivity, i)
                    showCleanChoices()
                    cleanRow.getChildAt(i)?.requestFocus()
                }
            }
            Ui.card(chip, 40f)
            cleanRow.addView(chip, Ui.lp(Ui.WRAP, Ui.px(80)).apply { if (i > 0) marginStart = Ui.px(18) })
        }
        showCleanInfo()
    }

    private fun showCities() {
        cityRow.removeAllViews()
        val sel = Prefs.city(this)
        Cities.list.forEachIndexed { i, c ->
            val chip = Ui.text(this, 30f, if (i == sel) Ui.GOLD else Ui.TEXT, bold = true).apply {
                text = if (i == sel) "✓ " + c.name else c.name
                gravity = Gravity.CENTER
                setPadding(Ui.px(30), 0, Ui.px(30), 0)
                setOnClickListener {
                    Prefs.setCity(this@SettingsActivity, i)
                    showCities()
                    cityRow.getChildAt(i)?.requestFocus()
                }
            }
            Ui.card(chip, 40f)
            cityRow.addView(chip, Ui.lp(Ui.WRAP, Ui.px(80)).apply { if (i > 0) marginStart = Ui.px(18) })
        }
    }
}
