package com.raja.sadu

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.net.ConnectivityManager
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    class App(val pkg: String, val label: String, val icon: Drawable?, val banner: Drawable?, val system: Boolean = false, val en: String? = null)

    private lateinit var root: FrameLayout
    private lateinit var scroll: ScrollView
    private lateinit var clock: TextView
    private lateinit var wifi: ImageView
    private lateinit var greeting: TextView
    private lateinit var date: TextView
    private lateinit var appsArea: FrameLayout
    private var apps: List<App> = emptyList()
    private var allApps: List<App> = emptyList()
    private var shownTheme = -1
    private var shownHide = false
    private var today: List<Match> = emptyList()
    var uclMatches: List<Match> = emptyList()
        private set
    var tomorrowMatches: List<Match> = emptyList()
        private set
    private var editMode = false
    private var picked: App? = null
    private lateinit var themeChip: TextView
    private lateinit var stage: FrameLayout
    private lateinit var sceneHost: FrameLayout
    private var sceneView: SceneView? = null
    private var shownSceneStyle = 0
    private var shownScene: String? = null
    private var sceneMatches: List<Match> = emptyList()
    private lateinit var calPanel: LinearLayout
    private lateinit var markers: View
    private var calS = 1f; private var calX = 0; private var calY = 0
    private lateinit var gDate: TextView
    private lateinit var navBar: View
    private lateinit var greetRow: View
    private var shownLayout = -1
    private lateinit var inputsTitle: View
    private lateinit var inputsScroll: View
    private lateinit var inputsRow: LinearLayout
    private lateinit var matchesTitle: View
    private lateinit var matchesRow: LinearLayout
    private lateinit var hadithText: TextView
    private lateinit var hadithSource: TextView
    private lateinit var prayer: TextView
    private lateinit var saver: FrameLayout
    private lateinit var saverClock: TextView
    private lateinit var saverDate: TextView
    private lateinit var saverWeather: TextView
    private lateinit var saverPrayer: TextView
    private lateinit var saverHadith: TextView

    var lastTag: String? = null
    private var askedHomeKey = false
    private var resumed = false

    private val tickRun = object : Runnable {
        override fun run() { tick(); uiHandler.postDelayed(this, 20_000) }
    }
    private val fixturesRun = object : Runnable {
        override fun run() { loadFixtures(); uiHandler.postDelayed(this, 15 * 60_000L) }
    }
    private val idleRun = Runnable { if (resumed) showSaver() }

    private val pkgRx = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { loadApps(); loadInputs() }
    }
    private val netRx = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { wifi.alpha = if (isOnline()) 1f else 0.3f }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Cleaner.schedule(this)
        build()
        setContentView(root)
        root.viewTreeObserver.addOnGlobalFocusChangeListener { _, now ->
            val t = now?.tag
            // Remember where the user was in the apps, inputs or matches (not the settings button).
            if (t is String && t.contains(':') && t != "nav:settings") lastTag = t
        }
        registerReceiver(pkgRx, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        })
        readTestExtras(intent)
        loadApps()
        loadInputs()
    }

    /** am start … --ei layout N --ez noprompt true (used by the automatic test on the emulator). */
    private fun readTestExtras(i: Intent?) {
        if (i == null) return
        val l = i.getIntExtra("layout", -1)
        if (l in -1..18 && i.hasExtra("layout")) Prefs.setLayout(this, l)
        if (i.getBooleanExtra("noprompt", false)) askedHomeKey = true
        if (i.hasExtra("hide")) Prefs.setHideSystem(this, i.getBooleanExtra("hide", false))
        val th = i.getIntExtra("theme", -1)
        if (th in 0..18) Prefs.setTheme(this, th)
        if (i.hasExtra("scene")) Prefs.setScene(this, i.getStringExtra("scene").orEmpty())
        if (i.getBooleanExtra("calib", false)) uiHandler.postDelayed({ openCalibration() }, 1500)
        if (i.getBooleanExtra("reorder", false)) { picked = null; i.getStringExtra("focus")?.let { lastTag = "app:$it" }; if (allApps.isNotEmpty()) showApps() }
        if (i.hasExtra("city")) Prefs.setCity(this, i.getIntExtra("city", 0))
        if (i.getBooleanExtra("settings", false)) uiHandler.postDelayed({ startActivity(Intent(this, SettingsActivity::class.java)) }, 1500)
        if (i.getBooleanExtra("sweep", false) && applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0)
            uiHandler.postDelayed({ Thread { CacheSweep.run(applicationContext) }.start() }, 2500)
        if (i.getBooleanExtra("gallery", false)) uiHandler.postDelayed({ startActivity(Intent(this, GalleryActivity::class.java)) }, 1500)
        if (i.getBooleanExtra("edit", false)) { editMode = true; picked = null; if (allApps.isNotEmpty()) showApps() }
    }

    // ---------- layout ----------

    private fun build() {
        root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = Ui.sadu(this@MainActivity, 0.42f)
        }
        scroll = ScrollView(this).apply { isFillViewport = true; isVerticalScrollBarEnabled = false }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.px(100), Ui.px(46), Ui.px(100), Ui.px(70))
        }
        scroll.addView(col)
        // Everything on screen sits in «stage», which the screen fitting scales and shifts as one.
        stage = FrameLayout(this)
        stage.addView(scroll, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        sceneHost = FrameLayout(this).apply { visibility = View.GONE; setBackgroundColor(Color.BLACK) }
        stage.addView(sceneHost, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        markers = CornerMarks(this).apply { visibility = View.GONE }
        stage.addView(markers, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        root.addView(stage, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))

        // Header: logo and name on the right; settings, network and clock on the left.
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(ImageView(this).apply { setImageResource(R.drawable.logo_badge) }, Ui.lp(Ui.px(62), Ui.px(62)))
        head.addView(Ui.text(this, 44f, Ui.GOLD).apply {
            text = "RAJA OS"; typeface = Ui.latin(this@MainActivity); setPaddingRelative(Ui.px(18), 0, 0, 0)
        })
        themeChip = Ui.text(this, 34f, Ui.TEXT, bold = true).apply { setPadding(Ui.px(26), Ui.px(6), Ui.px(26), Ui.px(6)) }
        head.addView(themeChip, Ui.lp(Ui.WRAP, Ui.WRAP).apply { marginStart = Ui.px(30) })
        head.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        val gear = Ui.icon(this, R.drawable.ic_settings, 46).apply {
            tag = "nav:settings"
            contentDescription = "الإعدادات"
            setPadding(Ui.px(10), Ui.px(10), Ui.px(10), Ui.px(10))
            layoutParams = Ui.lp(Ui.px(70), Ui.px(70))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            background = null
            setOnFocusChangeListener { v, has -> v.background = if (has) Ui.box(Color.argb(0x55, 0, 0, 0), 35f, Ui.GOLD, 4f) else null }
            setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
        }
        head.addView(gear)
        wifi = Ui.icon(this, R.drawable.ic_wifi, 44).apply { (layoutParams as LinearLayout.LayoutParams).marginStart = Ui.px(26) }
        head.addView(wifi)
        head.addView(View(this).apply { setBackgroundColor(Color.argb(0x88, 255, 255, 255)) },
            Ui.lp(Ui.px(3), Ui.px(44)).apply { marginStart = Ui.px(26); marginEnd = Ui.px(26) })
        val search = Ui.icon(this, R.drawable.ic_search, 44).apply {
            tag = "nav:search"; contentDescription = "بحث"
            setPadding(Ui.px(10), Ui.px(10), Ui.px(10), Ui.px(10))
            layoutParams = Ui.lp(Ui.px(70), Ui.px(70)).apply { marginEnd = Ui.px(10) }
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true
            setOnFocusChangeListener { v, has -> v.background = if (has) Ui.box(Color.argb(0x55, 0, 0, 0), 35f, Ui.GOLD, 4f) else null }
            setOnClickListener { openAllApps() }
        }
        head.addView(search, head.indexOfChild(gear))
        val clockBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.LEFT }
        clock = Ui.text(this, 50f, Ui.TEXT, bold = true)
        gDate = Ui.text(this, 26f, Ui.TEXT_SOFT)
        clockBox.addView(clock)
        clockBox.addView(gDate)
        head.addView(clockBox)
        col.addView(head)

        // The sections bar of the city looks (الرئيسية، التطبيقات، مباشر، الرياضة، الأفلام، المسلسلات).
        navBar = makeNavBar(false)
        col.addView(navBar, Ui.lp(Ui.MATCH, Ui.WRAP).apply { topMargin = Ui.px(14) })

        // Greeting on the right; on the left the Hijri date, the next prayer and the hadith of the day.
        val second = LinearLayout(this).apply { gravity = Gravity.TOP; setPadding(0, Ui.px(22), 0, 0) }
        greetRow = second
        greeting = Ui.text(this, 70f, Ui.TEXT, bold = true)
        second.addView(greeting)
        second.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        val side = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.LEFT }
        date = Ui.text(this, 40f, Ui.TEXT, bold = true).apply {
            background = Ui.box(Color.argb(0xC8, 0x08, 0x1C, 0x13), 34f, Ui.CARD_LINE, 1.5f)
            setPadding(Ui.px(34), Ui.px(16), Ui.px(34), Ui.px(16))
        }
        side.addView(date)
        prayer = Ui.text(this, 32f, Ui.GOLD, bold = true).apply { setPadding(Ui.px(10), Ui.px(16), Ui.px(10), 0) }
        side.addView(prayer)
        val hadith = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = Ui.box(Color.argb(0xC8, 0x08, 0x1C, 0x13), 22f, Ui.CARD_LINE, 1.5f)
            setPadding(Ui.px(26), Ui.px(14), Ui.px(26), Ui.px(14))
        }
        hadithText = Ui.text(this, 36f, Ui.TEXT, bold = true).apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END; maxWidth = Ui.px(640) }
        hadithSource = Ui.text(this, 26f, Ui.TEXT_SOFT)
        hadith.addView(hadithText)
        hadith.addView(View(this).apply { setBackgroundColor(Ui.GOLD) },
            Ui.lp(Ui.px(3), Ui.px(40)).apply { marginStart = Ui.px(20); marginEnd = Ui.px(20) })
        hadith.addView(hadithSource)
        side.addView(hadith, Ui.lp(Ui.WRAP, Ui.WRAP).apply { topMargin = Ui.px(14) })
        second.addView(side)
        col.addView(second)

        appsArea = FrameLayout(this).apply { clipChildren = false; clipToPadding = false }
        col.addView(appsArea, LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP))

        inputsTitle = Ui.section(this, "المداخل")
        inputsRow = row()
        inputsScroll = hscroll(inputsRow)
        col.addView(inputsTitle)
        col.addView(inputsScroll)

        matchesTitle = Ui.section(this, "المباريات القادمة")
        matchesRow = row()
        col.addView(matchesTitle)
        col.addView(matchesRow)
        matchesTitle.visibility = View.GONE
        matchesRow.visibility = View.GONE

        buildSaver()
        root.addView(saver, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        buildCalibration()
        applyCalibration(Prefs.calScale(this), Prefs.calX(this), Prefs.calY(this))
    }

    private fun row(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        clipChildren = false
        clipToPadding = false
        setPadding(Ui.px(14), Ui.px(14), Ui.px(14), Ui.px(14))
    }

    private fun hscroll(child: View): View = HRow(this, child)

    private fun gapLp(w: Int, h: Int, first: Boolean): LinearLayout.LayoutParams =
        Ui.lp(w, h).apply { if (!first) marginStart = Ui.px(26) }

    // ---------- clock, greeting, date ----------

    private fun tick() {
        sceneView?.tick()
        clock.text = Dates.clock(this, western = shownTheme > 0)
        gDate.text = Dates.gregorian()
        greeting.text = Dates.greeting()
        date.text = Dates.hijri()
        val h = Hadith.today()
        hadithText.text = "«" + h.text + "»"
        hadithSource.text = h.source
        prayer.text = nextPrayer()
        if (saver.visibility == View.VISIBLE) fillSaver()
    }

    @Suppress("DEPRECATION")
    private fun isOnline(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.activeNetworkInfo?.isConnected == true
    }

    // ---------- apps ----------

    private fun loadApps() {
        io.execute {
            val all = installedApps(this)
            uiHandler.post { allApps = all; Emblem.clear(); Material.clear(); showApps() }
        }
    }

    /** The apps in the user's order; system apps left out when «إخفاء تطبيقات النظام» is on. */
    private fun arranged(includeHidden: Boolean): List<App> {
        val order = Prefs.order(this)
        val pos = HashMap<String, Int>()
        order.forEachIndexed { i, p -> pos[p] = i }
        val base = allApps.withIndex().sortedWith(compareBy({ pos[it.value.pkg] ?: (10000 + it.index) })).map { it.value }
        // The order is fixed: a newly installed app goes to the end, and only the user's own arranging moves apps.
        val missing = base.filter { pos[it.pkg] == null }.map { it.pkg }
        if (missing.isNotEmpty() && allApps.isNotEmpty()) Prefs.setOrder(this, order + missing)
        return if (!includeHidden && Prefs.hideSystem(this)) base.filter { !it.system } else base
    }

    /** The sections bar: each item does something real (apps by kind, RAJA TV for live). */
    fun makeNavBar(bottom: Boolean): View {
        val bar = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            if (bottom) { background = Ui.box(Color.argb(0x99, 0, 0, 0), 40f, Ui.CARD_LINE, 1.5f); setPadding(Ui.px(14), Ui.px(8), Ui.px(14), Ui.px(8)) }
        }
        val items = listOf("الرئيسية" to -1, "التطبيقات" to 99, "مباشر" to 0, "الرياضة" to 4, "الأفلام" to 2, "المسلسلات" to 2)
        items.forEachIndexed { i, (name, cat) ->
            val t = Ui.text(this, 32f, if (i == 0) Color.BLACK else Ui.TEXT, bold = true).apply {
                text = name; contentDescription = "tab:$name"; tag = "tab:$i"
                gravity = Gravity.CENTER
                setPadding(Ui.px(30), Ui.px(10), Ui.px(30), Ui.px(10))
                isFocusable = true; isFocusableInTouchMode = true; isClickable = true
                if (i == 0) { background = Ui.box(Ui.GOLD, 40f); setShadowLayer(0f, 0f, 0f, 0) }
                setOnFocusChangeListener { v, has ->
                    v.background = if (i == 0) Ui.box(Ui.GOLD, 40f, if (has) Color.WHITE else Ui.GOLD, if (has) 4f else 0f)
                    else if (has) Ui.box(Color.argb(0x66, 0, 0, 0), 40f, Ui.GOLD, 4f) else null
                }
                setOnClickListener {
                    when (cat) {
                        -1 -> { lastTag = null; restoreFocus() }
                        0 -> openRajaTv()
                        99 -> openAllApps()
                        else -> startActivity(Intent(this@MainActivity, AllAppsActivity::class.java).putExtra("cat", cat).putExtra("title", name))
                    }
                }
            }
            bar.addView(t, Ui.lp(Ui.WRAP, Ui.WRAP).apply { if (i > 0) marginStart = Ui.px(16) })
        }
        return bar
    }

    private fun applyTheme() {
        shownTheme = Prefs.theme(this)
        Ui.theme = Themes.of(shownTheme)
        root.background = Themes.background(this, Ui.theme)
        themeChip.text = Themes.label(shownTheme)
        themeChip.background = Ui.box(Color.argb(0x88, 0, 0, 0), 40f, Ui.GOLD, 2f)
        greetRow.visibility = if (shownTheme == 0) View.VISIBLE else View.GONE
    }

    private fun showApps() {
        val sc = Scenes.of(Prefs.scene(this))
        shownScene = sc?.key ?: ""
        shownSceneStyle = getSharedPreferences("scene_styles", 0).getInt(shownScene, 0)
        if (sc != null) {
            apps = arranged(false)
            shownLayout = Prefs.layout(this); shownTheme = Prefs.theme(this); shownHide = Prefs.hideSystem(this)
            scroll.visibility = View.GONE
            sceneHost.visibility = View.VISIBLE
            sceneHost.removeAllViews()
            // A design that fails to build must never take the home screen down (the TV would restart it in a loop).
            val v = try { SceneView(this, sc, apps, sceneMatches) } catch (e: Exception) {
                android.util.Log.e("RAJA", "design ${sc.key} failed", e)
                if (sc.key != Scenes.DEFAULT) { Prefs.setScene(this, Scenes.DEFAULT); showApps(); return }
                throw e
            }
            sceneView = v
            sceneHost.addView(v, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
            val t = lastTag
            val again = if (t != null) v.findViewWithTag<View>(t) else null
            (again ?: v.getFocusables(View.FOCUS_FORWARD).firstOrNull { (it.tag as? String)?.startsWith("app:") == true })?.requestFocus()
            return
        }
        sceneView = null
        sceneHost.removeAllViews()
        sceneHost.visibility = View.GONE
        scroll.visibility = View.VISIBLE
        applyTheme()
        shownHide = Prefs.hideSystem(this)
        apps = arranged(false)
        shownLayout = Prefs.layout(this)
        // The top sections bar belongs to these layouts (Tabuk has it at the bottom, Riyadh a side rail).
        navBar.visibility = if (shownLayout in setOf(1, 2, 3, 7, 8, 13, 14, 15)) View.VISIBLE else View.GONE
        (navBar as LinearLayout).getChildAt(0)?.background = Ui.box(Ui.GOLD, 40f)
        appsArea.removeAllViews()
        val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false }
        if (editMode) holder.addView(Ui.text(this, 32f, Ui.TEXT, bold = true).apply {
            text = picked?.let { "نقل «${it.label}»: اختر المكان الجديد بالأسهم واضغط موافق للتثبيت · رجوع للإلغاء" }
                ?: "تعديل الأماكن: اختر التطبيق بزر موافق · رجوع لإنهاء التعديل"
            background = Ui.box(Color.argb(0xCC, 0, 0, 0), 20f, Ui.GOLD, 3f)
            setPadding(Ui.px(26), Ui.px(14), Ui.px(26), Ui.px(14))
        }, Ui.lp(Ui.WRAP, Ui.WRAP).apply { topMargin = Ui.px(16) })
        holder.addView(Layouts.build(this, shownLayout, apps, today), LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP))
        appsArea.addView(holder, FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP))
        restoreFocus()
        // Once more after the first layout pass, so the chosen card is surely focused and scrolled into view.
        appsArea.postDelayed({ if (appsArea.findFocus() == null) restoreFocus() }, 400)
    }

    /** OK on an app: opens it, or in «تعديل الأماكن» picks it up and drops it on another app's place (they swap). */
    fun press(app: App) {
        if (!editMode) { openApp(this, app.pkg, app.label); return }
        val p = picked
        when {
            p == null -> { picked = app; lastTag = "app:" + app.pkg; showApps() }
            p.pkg == app.pkg -> { picked = null; showApps() }
            else -> {
                val full = arranged(true).map { it.pkg }.toMutableList()
                val i = full.indexOf(p.pkg); val j = full.indexOf(app.pkg)
                if (i >= 0 && j >= 0) { full[i] = app.pkg; full[j] = p.pkg; Prefs.setOrder(this, full) }
                picked = null
                lastTag = "app:" + p.pkg
                showApps()
                Toast.makeText(this, "تم تثبيت «${p.label}» في مكانه الجديد", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openRajaTv() {
        if (packageManager.getLaunchIntentForPackage("com.raja.tv") == null && packageManager.getLeanbackLaunchIntentForPackage("com.raja.tv") == null) {
            Toast.makeText(this, "ثبّت RAJA TV لمشاهدة المباريات", Toast.LENGTH_SHORT).show()
        } else openApp(this, "com.raja.tv", "RAJA TV")
    }

    // ---------- screen fitting (ضبط الصورة حسب مقاس الشاشة) ----------

    private fun applyCalibration(sc: Float, x: Int, y: Int) {
        calS = sc; calX = x; calY = y
        stage.scaleX = sc; stage.scaleY = sc
        stage.translationX = Ui.px(x).toFloat(); stage.translationY = Ui.px(y).toFloat()
    }

    private fun calRow(name: String, key: String, change: (Int) -> Unit): TextView = Ui.text(this, 34f, Color.WHITE, bold = true).apply {
        contentDescription = "calib:$key"; gravity = Gravity.CENTER
        setPadding(Ui.px(30), Ui.px(14), Ui.px(30), Ui.px(14))
        isFocusable = true; isFocusableInTouchMode = true
        setOnFocusChangeListener { v, has -> v.background = if (has) Ui.box(Color.argb(0x55, 255, 255, 255), 20f, Ui.GOLD, 3f) else null }
        setOnKeyListener { _, code, e ->
            if (e.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
            when (code) {
                KeyEvent.KEYCODE_DPAD_LEFT -> { change(-1); updateCal(); true }
                KeyEvent.KEYCODE_DPAD_RIGHT -> { change(1); updateCal(); true }
                else -> false
            }
        }
        tag = name
    }

    private lateinit var calSize: TextView
    private lateinit var calH: TextView
    private lateinit var calV: TextView

    private fun buildCalibration() {
        calPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = Ui.box(Color.argb(0xEE, 0x08, 0x0A, 0x10), 30f, Color.argb(0x80, 255, 255, 255), 2f)
            setPadding(Ui.px(40), Ui.px(30), Ui.px(40), Ui.px(30))
            visibility = View.GONE
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        calPanel.addView(Ui.text(this, 40f, Color.WHITE, bold = true).apply { text = "ضبط الصورة حسب مقاس الشاشة" })
        calPanel.addView(Ui.text(this, 28f, Ui.TEXT_SOFT).apply { text = "يمين ويسار للتغيير · لازم تشوف العلامات الأربع كاملة"; setPadding(0, Ui.px(8), 0, Ui.px(14)) })
        calSize = calRow("size", "size") { d -> calS = (calS + d * 0.01f).coerceIn(0.80f, 1.0f) }
        calH = calRow("h", "h") { d -> calX = (calX + d * 4).coerceIn(-120, 120) }
        calV = calRow("v", "v") { d -> calY = (calY + d * 4).coerceIn(-120, 120) }
        calPanel.addView(calSize); calPanel.addView(calH); calPanel.addView(calV)
        val btns = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, Ui.px(18), 0, 0) }
        fun btn(t: String, key: String, act: () -> Unit) = Ui.text(this, 30f, Color.WHITE, bold = true).apply {
            text = t; contentDescription = "calib:$key"; gravity = Gravity.CENTER
            setPadding(Ui.px(26), Ui.px(12), Ui.px(26), Ui.px(12))
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true
            background = Ui.box(Color.argb(0x40, 255, 255, 255), 30f)
            setOnFocusChangeListener { v, has -> v.background = Ui.box(Color.argb(if (has) 0x80 else 0x40, 255, 255, 255), 30f, if (has) Ui.GOLD else 0, if (has) 3f else 0f) }
            setOnClickListener { act() }
        }
        btns.addView(btn("ملاءمة تلقائية", "auto") { calS = 0.95f; calX = 0; calY = 0; updateCal() })
        btns.addView(btn("حفظ", "save") { closeCalibration(save = true) }, Ui.lp(Ui.WRAP, Ui.WRAP).apply { marginStart = Ui.px(16) })
        btns.addView(btn("استعادة الافتراضي", "reset") { calS = 1f; calX = 0; calY = 0; updateCal() }, Ui.lp(Ui.WRAP, Ui.WRAP).apply { marginStart = Ui.px(16) })
        calPanel.addView(btns)
        root.addView(calPanel, FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.CENTER))
    }

    private fun updateCal() {
        applyCalibration(calS, calX, calY)
        calSize.text = "الحجم:  ‹ " + Ui.ar(Math.round(calS * 100)) + "٪ ›"
        calH.text = "الإزاحة الأفقية:  ‹ " + Ui.ar(calX) + " ›"
        calV.text = "الإزاحة الرأسية:  ‹ " + Ui.ar(calY) + " ›"
    }

    fun openCalibration() {
        calPanel.visibility = View.VISIBLE
        markers.visibility = View.VISIBLE
        updateCal()
        calSize.requestFocus()
    }

    private fun closeCalibration(save: Boolean) {
        if (save) {
            Prefs.setCal(this, calS, calX, calY)
            Toast.makeText(this, "انحفظ مقاس الشاشة لكل الواجهات", Toast.LENGTH_SHORT).show()
        } else applyCalibration(Prefs.calScale(this), Prefs.calX(this), Prefs.calY(this))
        calPanel.visibility = View.GONE
        markers.visibility = View.GONE
        restoreFocus()
    }

    /** «كل التطبيقات». While arranging with an app picked up, it opens in «استبدال» mode: the chosen app takes that place. */
    fun openAllApps() {
        val p = picked
        startActivity(Intent(this, AllAppsActivity::class.java).apply { if (editMode && p != null) putExtra("replace", p.pkg) })
    }

    fun toggleFavourite(app: App) {
        val added = Prefs.toggleFavourite(this, app.pkg)
        Toast.makeText(this, if (added) "أُضيف ${app.label} للمفضلة" else "أُزيل ${app.label} من المفضلة", Toast.LENGTH_SHORT).show()
        if (shownLayout == 6) showApps()
    }

    // ---------- TV inputs ----------

    private fun loadInputs() {
        inputsRow.removeAllViews()
        val tim = getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
        val list: List<TvInputInfo> = try { tim?.tvInputList ?: emptyList() } catch (e: Exception) { emptyList() }
        val pass = list.filter { it.isPassthroughInput && !safeHidden(it) }
        val byId = pass.associateBy { it.id }
        val parentsWithDevice = pass.mapNotNull { it.parentId }.toSet()
        var first = true
        for (inp in pass) {
            if (inp.id in parentsWithDevice) continue // the connected device's card stands for its port
            val own = label(inp)
            val parent = inp.parentId?.let { byId[it] }
            val name = if (parent != null) own + " • " + label(parent) else own
            val gamer = Regex("(?i)ps\\d|playstation|xbox|nintendo|switch").containsMatchIn(name)
            val card = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                tag = "in:" + inp.id
                setPadding(Ui.px(30), 0, Ui.px(30), 0)
                addView(Ui.icon(this@MainActivity, if (gamer) R.drawable.ic_gamepad else R.drawable.ic_hdmi, 58))
                addView(Ui.text(this@MainActivity, 36f, Ui.TEXT, bold = true).apply {
                    text = name; typeface = Ui.latin(this@MainActivity); maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                    setPaddingRelative(Ui.px(28), 0, 0, 0)
                })
                setOnClickListener { openInput(inp) }
            }
            Ui.card(card)
            inputsRow.addView(card, gapLp(Ui.px(520), Ui.px(112), first))
            first = false
        }
        val show = if (first) View.GONE else View.VISIBLE
        inputsTitle.visibility = show
        inputsScroll.visibility = show
    }

    private fun safeHidden(i: TvInputInfo): Boolean = try { i.isHidden(this) } catch (e: Exception) { false }

    private fun label(i: TvInputInfo): String =
        (try { i.loadCustomLabel(this) } catch (e: Exception) { null })?.toString()?.takeIf { it.isNotBlank() }
            ?: i.loadLabel(this).toString()

    private fun openInput(i: TvInputInfo) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(i.id))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Toast.makeText(this, "الشاشة ما تدعم فتح هذا المدخل من هنا", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------- favourite clubs' next matches ----------

    private fun loadFixtures() {
        val clubs = Prefs.clubs(this)
        if (clubs.isEmpty()) showFixtures(emptyList(), false)
        io.execute {
            val f = if (clubs.isEmpty()) emptyList() else Schedule.fixtures(this, clubs)
            val t = Schedule.today(this)
            val u = Schedule.today(this, "uefa.champions", 7).ifEmpty { t }
            val tm = Schedule.today(this, offset = 1)
            val sk = Scenes.of(Prefs.scene(this))
            val sm = if (sk != null && Cup.active(sk)) Schedule.today(this, days = 7) else when (sk?.group) {
                "sat" -> Schedule.forScene(this, 1)
                "sun" -> Schedule.forScene(this, 2)
                "eng.1", "esp.1", "ksa.1" -> Schedule.today(this, sk.group, 7)
                else -> if (sk != null) t else emptyList()
            }
            uiHandler.post {
                if (clubs.isNotEmpty()) showFixtures(f, true)
                if (sk?.key != Scenes.of(Prefs.scene(this))?.key) return@post
                val changed = t.map { it.id + it.score } != today.map { it.id + it.score } || u.map { it.id } != uclMatches.map { it.id } ||
                    sm.map { listOf(it.id, it.ko, it.score, it.live, it.done, it.tbd, it.homeLogo, it.awayLogo) } !=
                    sceneMatches.map { listOf(it.id, it.ko, it.score, it.live, it.done, it.tbd, it.homeLogo, it.awayLogo) }
                today = t; uclMatches = u; tomorrowMatches = tm; sceneMatches = sm
                if (changed && allApps.isNotEmpty() && !editMode) showApps()
            }
        }
    }

    private fun showFixtures(list: List<Fixture>, hasClubs: Boolean) {
        val hadFocus = matchesRow.hasFocus()
        matchesRow.removeAllViews()
        val show = if (hasClubs) View.VISIBLE else View.GONE
        matchesTitle.visibility = show
        matchesRow.visibility = show
        if (!hasClubs) return
        val clubs = Prefs.clubs(this)
        clubs.forEachIndexed { i, club ->
            val f = list.firstOrNull { it.club.id == club.id }
            matchesRow.addView(matchCard(club, f), gapLp(Ui.px(406), Ui.px(214), i == 0))
        }
        if (hadFocus) restoreFocus()
    }

    private fun matchCard(club: Club, f: Fixture?): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            tag = "match:" + club.id
            setPadding(Ui.px(26), Ui.px(20), Ui.px(26), Ui.px(18))
        }
        Ui.card(card)
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val logo = ImageView(this)
        Logos.into(logo, club.logo)
        top.addView(logo, Ui.lp(Ui.px(58), Ui.px(58)))
        top.addView(Ui.text(this, 34f, Ui.TEXT, bold = true).apply {
            text = club.name; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPaddingRelative(Ui.px(16), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
        card.addView(top)
        if (f == null) {
            card.addView(Ui.text(this, 28f, Ui.TEXT_SOFT).apply { text = "لا توجد مباراة قادمة في الجدول"; setPadding(0, Ui.px(26), 0, 0) })
            return card
        }
        card.addView(Ui.text(this, 30f, Ui.TEXT).apply {
            text = "ضد " + f.opponent; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPadding(0, Ui.px(14), 0, 0)
        })
        card.addView(Ui.text(this, 26f, Ui.TEXT_SOFT).apply {
            text = f.competition; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPadding(0, Ui.px(8), 0, 0)
        })
        val whenTxt = when {
            f.live -> "مباشر الآن"
            f.tbd -> Dates.riyadhDay(f.ko) + " · لم يُحدّد الموعد بعد"
            else -> Dates.riyadhDay(f.ko) + " · " + Dates.riyadhTime(f.ko)
        }
        card.addView(Ui.text(this, 30f, Ui.GOLD, bold = true).apply { text = whenTxt; maxLines = 1; setPadding(0, Ui.px(10), 0, 0) })
        return card
    }

    // ---------- screen saver ----------

    private fun buildSaver() {
        saver = FrameLayout(this).apply {
            background = Ui.sadu(this@MainActivity, 0.66f)
            visibility = View.GONE
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        saverClock = Ui.text(this, 230f, Ui.TEXT, bold = true)
        saverDate = Ui.text(this, 46f, Ui.TEXT, bold = true).apply { setPadding(0, Ui.px(10), 0, 0) }
        saverWeather = Ui.text(this, 38f, Ui.TEXT_SOFT).apply { setPadding(0, Ui.px(24), 0, 0) }
        saverPrayer = Ui.text(this, 40f, Ui.GOLD, bold = true).apply { setPadding(0, Ui.px(18), 0, 0) }
        saverHadith = Ui.text(this, 42f, Ui.TEXT).apply {
            gravity = Gravity.CENTER; setPadding(Ui.px(200), Ui.px(70), Ui.px(200), 0); maxLines = 3
        }
        for (v in arrayOf<View>(saverClock, saverDate, saverWeather, saverPrayer, saverHadith)) {
            (v as TextView).gravity = Gravity.CENTER
            col.addView(v, Ui.lp(Ui.MATCH, Ui.WRAP))
        }
        saver.addView(col, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
    }

    private fun fillSaver() {
        saverClock.text = Dates.clock(this)
        saverDate.text = Dates.hijri()
        saverWeather.text = Weather.text
        saverWeather.visibility = if (Weather.text.isEmpty()) View.GONE else View.VISIBLE
        saverPrayer.text = nextPrayer()
        val h = Hadith.today()
        saverHadith.text = "«" + h.text + "»\n" + h.source
    }

    private fun nextPrayer(): String {
        val city = Cities.list[Prefs.city(this)]
        val (name, at, mins) = Prayer.next(city.lat, city.lng)
        val left = if (mins >= 60) "بعد " + Ui.ar(mins / 60) + " س و" + Ui.ar(mins % 60) + " د" else "بعد " + Ui.ar(mins) + " دقيقة"
        return "الصلاة القادمة: $name $at · $left"
    }

    private fun showSaver() {
        fillSaver()
        saver.alpha = 0f
        saver.visibility = View.VISIBLE
        saver.animate().alpha(1f).setDuration(600).start()
        io.execute { Weather.refresh(this); uiHandler.post { if (saver.visibility == View.VISIBLE) fillSaver() } }
    }

    private fun resetIdle() {
        lastInput = android.os.SystemClock.elapsedRealtime()
        uiHandler.removeCallbacks(idleRun)
        uiHandler.postDelayed(idleRun, 5 * 60_000L)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        resetIdle()
        if (calPanel.visibility == View.VISIBLE && event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP) closeCalibration(save = false)
            return true
        }
        if (saver.visibility == View.VISIBLE) {
            if (event.action == KeyEvent.ACTION_UP) saver.visibility = View.GONE
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (editMode && event.action == KeyEvent.ACTION_UP) {
                if (picked != null) picked = null else editMode = false
                showApps()
            }
            return true // a home screen never closes
        }
        return super.dispatchKeyEvent(event)
    }

    // ---------- lifecycle ----------

    fun restoreFocus() {
        if (calPanel.visibility == View.VISIBLE) { calSize.requestFocus(); return }
        sceneView?.let { v ->
            val t = lastTag
            ((if (t != null) v.findViewWithTag<View>(t) else null)
                ?: v.getFocusables(View.FOCUS_FORWARD).firstOrNull { (it.tag as? String)?.startsWith("app:") == true })?.requestFocus()
            return
        }
        val t = lastTag
        val v = if (t != null) root.findViewWithTag<View>(t) else null
        if (v != null) { v.requestFocus(); return }
        // The first app card (never a scroll container).
        val all = appsArea.getFocusables(View.FOCUS_FORWARD)
        val first = all.firstOrNull { (it.tag as? String)?.let { t -> t.startsWith("hero:") || t.startsWith("app:") || t.startsWith("nav:petals") || t.startsWith("nav:stage") } == true }
            ?: all.firstOrNull { (it.tag as? String)?.contains(':') == true }
        first?.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        resumed = true; onHome = true
        @Suppress("DEPRECATION")
        registerReceiver(netRx, IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION))
        wifi.alpha = if (isOnline()) 1f else 0.3f
        uiHandler.removeCallbacks(tickRun)
        uiHandler.removeCallbacks(fixturesRun)
        tickRun.run()
        fixturesRun.run()
        if (shownLayout != -1 && (Prefs.scene(this) != shownScene || getSharedPreferences("scene_styles", 0).getInt(shownScene, 0) != shownSceneStyle || Prefs.layout(this) != shownLayout || Prefs.theme(this) != shownTheme || Prefs.hideSystem(this) != shownHide)) showApps()
        else if (shownTheme != -1) Ui.theme = Themes.of(shownTheme)
        restoreFocus()
        resetIdle()
        askHomeKey()
    }

    /** Coming back home: from an app (back or home key) the verse and hadith change once; from RAJA OS's own screens they stay. */
    private var ownScreen = false

    override fun startActivity(intent: Intent?) {
        if (intent?.component?.packageName == packageName) ownScreen = true
        super.startActivity(intent)
    }

    override fun onStart() {
        super.onStart()
        // Back home after an app (back key, home key, or after the TV restarted the launcher): a new verse and hadith,
        // once. RAJA OS's own screens (settings, list of designs, all apps) do not count.
        val away = getSharedPreferences("faith", MODE_PRIVATE).getLong("leftAt", 0L)
        val own = ownScreen && !Faith.leftHome
        if (away > 0L && System.currentTimeMillis() - away > 1500 && !own) {
            Faith.advance(this)
            sceneView?.refreshFaith()
        }
        getSharedPreferences("faith", MODE_PRIVATE).edit().putLong("leftAt", 0L).apply()
        Faith.leftHome = false; ownScreen = false
    }

    override fun onStop() {
        super.onStop()
        getSharedPreferences("faith", MODE_PRIVATE).edit().putLong("leftAt", System.currentTimeMillis()).apply()
    }

    override fun onPause() {
        super.onPause()
        resumed = false; onHome = false
        try { unregisterReceiver(netRx) } catch (e: Exception) {}
        uiHandler.removeCallbacks(tickRun)
        uiHandler.removeCallbacks(fixturesRun)
        uiHandler.removeCallbacks(idleRun)
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(pkgRx) } catch (e: Exception) {}
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        readTestExtras(intent)
        saver.visibility = View.GONE
        scroll.smoothScrollTo(0, 0)
    }

    private fun askHomeKey() {
        if (askedHomeKey || HomeKeyService.isEnabled(this)) return
        askedHomeKey = true
        AlertDialog.Builder(this)
            .setTitle("خلّ زر Home يفتح RAJA OS السدو")
            .setMessage("مرة وحدة بس: من الصفحة الجاية اختر «RAJA OS السدو: زر Home» وفعّله.")
            .setPositiveButton("فتح الإعدادات") { _, _ ->
                try {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {
                    Toast.makeText(this, "افتحها من الإعدادات ← إمكانية الوصول", Toast.LENGTH_LONG).show()
                }
            }
            .setNeutralButton("ما قدرت أفعّله") { _, _ ->
                AlertDialog.Builder(this)
                    .setTitle("نعيد تثبيت التطبيق بطريقة تفتح القفل")
                    .setMessage("أندرويد يقفل هذا الإعداد للتطبيقات المثبتة من Downloader. بنحمّل RAJA OS السدو ونثبّته فوق نفسه، وبعدها ارجع لإمكانية الوصول وفعّله. اختياراتك ما تنحذف.")
                    .setPositiveButton("ابدأ") { _, _ -> SelfUpdate.start(this) }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
            .setNegativeButton("لاحقًا", null)
            .show()
    }

    companion object {
        /** The home screen is in front, and since when nobody touched the remote (for the timed deep clean). */
        @Volatile var onHome = false
        @Volatile var lastInput = 0L
        fun homeIdle(minutes: Int) = onHome && android.os.SystemClock.elapsedRealtime() - lastInput > minutes * 60_000L
        /** Installed apps, TV apps first, in the design's order: YouTube, Netflix, Spotify, Shahid, RAJA TV, then A–Z. */
        fun installedApps(c: Context): List<App> {
            val pm = c.packageManager
            val seen = LinkedHashMap<String, ResolveInfo>()
            for (cat in arrayOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
                for (ri in pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                    val p = ri.activityInfo.packageName
                    if (p != c.packageName && p != "com.raja.os" && !seen.containsKey(p)) seen[p] = ri
                }
            }
            val out = seen.map { (p, ri) ->
                val raw = try { ri.loadLabel(pm).toString() } catch (e: Exception) { p }
                App(
                    p,
                    Names.ar(p, raw),
                    try { ri.loadIcon(pm) } catch (e: Exception) { null },
                    try { ri.activityInfo.loadBanner(pm) ?: pm.getApplicationBanner(p) } catch (e: Exception) { null },
                    isSystemTool(p, ri.activityInfo.applicationInfo.flags),
                    Names.en(c, p, raw, ri.activityInfo.applicationInfo),
                )
            }
            fun rank(a: App): Int {
                val p = a.pkg.lowercase()
                return when {
                    p == "com.google.android.youtube.tv" || p == "com.google.android.youtube" -> 0
                    p.contains("netflix") -> 1
                    p.contains("spotify") -> 2
                    p.contains("shahid") -> 3
                    p == "com.raja.tv" -> 4
                    else -> 10
                }
            }
            return out.sortedWith(compareBy<App>({ rank(it) }, { it.label.lowercase() }))
        }

        fun openApp(c: Context, pkg: String, label: String) {
            val pm = c.packageManager
            val i = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
            if (i == null) { Toast.makeText(c, "تعذّر فتح $label", Toast.LENGTH_SHORT).show(); return }
            Faith.leftHome = true
            Warm.setLast(c, pkg)
            try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) {
                Toast.makeText(c, "تعذّر فتح $label", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

/**
 * Only real system tools count as «تطبيقات النظام». Apps the TV maker preloads (YouTube, Netflix, Shahid…) or
 * that update from the Play Store are the user's own apps and never hidden.
 */
internal fun isSystemTool(pkg: String, flags: Int): Boolean {
    if (flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0) return false
    if (flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0) return false
    val p = pkg.lowercase()
    val media = listOf("youtube", "netflix", "amazon", "primevideo", "shahid", "disney", "spotify", "osn", "starzplay",
        "tod", "beinsports", "watchit", "anghami", "twitch", "tiktok", "plex", "vlc", "kodi", "mxtech", "raja")
    return media.none { p.contains(it) }
}

