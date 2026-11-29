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

    class App(val pkg: String, val label: String, val icon: Drawable?, val banner: Drawable?)

    private lateinit var root: FrameLayout
    private lateinit var scroll: ScrollView
    private lateinit var clock: TextView
    private lateinit var wifi: ImageView
    private lateinit var greeting: TextView
    private lateinit var date: TextView
    private lateinit var appsRow: LinearLayout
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

    private var lastTag: String? = null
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
        build()
        setContentView(root)
        root.viewTreeObserver.addOnGlobalFocusChangeListener { _, now ->
            val t = now?.tag
            if (t is String && t.contains(':')) lastTag = t
        }
        registerReceiver(pkgRx, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        })
        loadApps()
        loadInputs()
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
        root.addView(scroll, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))

        // Header: logo and name on the right; settings, network and clock on the left.
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(ImageView(this).apply { setImageResource(R.drawable.logo_badge) }, Ui.lp(Ui.px(62), Ui.px(62)))
        head.addView(Ui.text(this, 44f, Ui.GOLD).apply {
            text = "RAJA OS"; typeface = Ui.latin(this@MainActivity); setPadding(Ui.px(18), 0, 0, 0)
        })
        head.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        val gear = Ui.icon(this, R.drawable.ic_settings, 46).apply {
            tag = "nav:settings"
            setPadding(Ui.px(10), Ui.px(10), Ui.px(10), Ui.px(10))
            layoutParams = Ui.lp(Ui.px(70), Ui.px(70))
            isFocusable = true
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
        clock = Ui.text(this, 50f, Ui.TEXT, bold = true)
        head.addView(clock)
        col.addView(head)

        // Greeting on the right; on the left the Hijri date, the next prayer and the hadith of the day.
        val second = LinearLayout(this).apply { gravity = Gravity.TOP; setPadding(0, Ui.px(22), 0, 0) }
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

        col.addView(Ui.section(this, "تطبيقاتي"))
        appsRow = row()
        col.addView(hscroll(appsRow))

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
    }

    private fun row(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        clipChildren = false
        clipToPadding = false
        setPadding(Ui.px(14), Ui.px(14), Ui.px(14), Ui.px(14))
    }

    private fun hscroll(child: View): HorizontalScrollView = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        clipChildren = false
        clipToPadding = false
        addView(child)
    }

    private fun gapLp(w: Int, h: Int, first: Boolean): LinearLayout.LayoutParams =
        Ui.lp(w, h).apply { if (!first) marginStart = Ui.px(26) }

    // ---------- clock, greeting, date ----------

    private fun tick() {
        clock.text = Dates.clock(this)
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
            val apps = installedApps(this)
            uiHandler.post { showApps(apps) }
        }
    }

    private fun showApps(apps: List<App>) {
        appsRow.removeAllViews()
        val shown = apps.take(8)
        shown.forEachIndexed { i, a -> appsRow.addView(appCard(a), gapLp(Ui.px(380), Ui.px(170), i == 0)) }
        val all = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            tag = "nav:all"
            addView(Ui.icon(this@MainActivity, R.drawable.ic_grid, 58))
            addView(Ui.text(this@MainActivity, 30f, Ui.TEXT, bold = true).apply { text = "كل التطبيقات"; setPadding(0, Ui.px(12), 0, 0) })
            setOnClickListener { startActivity(Intent(this@MainActivity, AllAppsActivity::class.java)) }
        }
        Ui.card(all)
        appsRow.addView(all, gapLp(Ui.px(280), Ui.px(170), shown.isEmpty()))
        restoreFocus()
    }

    private fun appCard(a: App): View {
        val box = FrameLayout(this).apply { tag = "app:" + a.pkg }
        Ui.card(box)
        if (a.banner != null) {
            box.addView(ImageView(this).apply {
                setImageDrawable(a.banner)
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(Ui.px(22), Ui.px(16), Ui.px(22), Ui.px(16))
            }, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        } else {
            val l = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
            l.addView(ImageView(this).apply { setImageDrawable(a.icon) }, Ui.lp(Ui.px(84), Ui.px(84)))
            l.addView(Ui.text(this, 32f, Ui.TEXT, bold = true).apply {
                text = a.label; maxLines = 2; ellipsize = TextUtils.TruncateAt.END; setPadding(Ui.px(18), 0, 0, 0)
            }, LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
            l.setPadding(Ui.px(24), 0, Ui.px(24), 0)
            box.addView(l, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        }
        box.setOnClickListener { openApp(this, a.pkg, a.label) }
        return box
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
                    setPadding(Ui.px(28), 0, 0, 0)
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
        if (clubs.isEmpty()) { showFixtures(emptyList(), false); return }
        io.execute {
            val f = Schedule.fixtures(this, clubs)
            uiHandler.post { showFixtures(f, true) }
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
            text = club.name; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPadding(Ui.px(16), 0, 0, 0)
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
        uiHandler.removeCallbacks(idleRun)
        uiHandler.postDelayed(idleRun, 5 * 60_000L)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        resetIdle()
        if (saver.visibility == View.VISIBLE) {
            if (event.action == KeyEvent.ACTION_UP) saver.visibility = View.GONE
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_BACK) return true // a home screen never closes
        return super.dispatchKeyEvent(event)
    }

    // ---------- lifecycle ----------

    private fun restoreFocus() {
        val t = lastTag
        val v = if (t != null) root.findViewWithTag<View>(t) else null
        if (v != null && v.isShown) { v.requestFocus(); return }
        val first = (0 until appsRow.childCount).map { appsRow.getChildAt(it) }.firstOrNull()
        if (root.findFocus() == null || t == null) first?.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        @Suppress("DEPRECATION")
        registerReceiver(netRx, IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION))
        wifi.alpha = if (isOnline()) 1f else 0.3f
        uiHandler.removeCallbacks(tickRun)
        uiHandler.removeCallbacks(fixturesRun)
        tickRun.run()
        fixturesRun.run()
        restoreFocus()
        resetIdle()
        askHomeKey()
    }

    override fun onPause() {
        super.onPause()
        resumed = false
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
                App(
                    p,
                    try { ri.loadLabel(pm).toString() } catch (e: Exception) { p },
                    try { ri.loadIcon(pm) } catch (e: Exception) { null },
                    try { ri.activityInfo.loadBanner(pm) ?: pm.getApplicationBanner(p) } catch (e: Exception) { null },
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
            try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) {
                Toast.makeText(c, "تعذّر فتح $label", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
