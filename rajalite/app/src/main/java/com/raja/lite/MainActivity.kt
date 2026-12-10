package com.raja.lite

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * RAJA OS Lite: a light home screen in the spirit of Apple TV. A calm top shelf (clock, dates, next prayer, the five
 * prayers, a verse and a hadith that change each time you come back home), then the apps as rounded cards that grow
 * when chosen. No pictures in the background, nothing running on its own: easy on the TV.
 */
class MainActivity : Activity() {

    class App(val pkg: String, val label: String, val banner: Drawable?, val icon: Drawable?)

    private val ui = Handler(Looper.getMainLooper())
    private lateinit var root: FrameLayout
    private lateinit var clock: TextView
    private lateinit var dates: TextView
    private lateinit var nextPrayer: TextView
    private lateinit var prayers: LinearLayout
    private lateinit var verse: TextView
    private lateinit var verseRef: TextView
    private lateinit var hadith: TextView
    private lateinit var grid: LinearLayout
    private lateinit var scroll: ScrollView
    private var apps: List<App> = emptyList()
    private var leftAt = 0L
    private var lastFocus: String? = null
    private var lastRow = -1
    private var shelfKey = ""

    private val tickRun = object : Runnable {
        override fun run() { tick(); ui.postDelayed(this, 20_000) }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Lite.init(this)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        build()
        setContentView(root)
        Stopper.schedule(this)
        Cleaner.schedule(this)
        loadApps()
    }

    private fun build() {
        root = FrameLayout(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.rgb(0x26, 0x2D, 0x40), Color.rgb(0x12, 0x15, 0x1E), Color.rgb(0x07, 0x08, 0x0C)))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false; isFillViewport = true; clipChildren = false; clipToPadding = false }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false
            setPadding(Lite.px(110), Lite.px(56), Lite.px(110), Lite.px(80))
        }
        scroll.addView(col)
        root.addView(scroll, FrameLayout.LayoutParams(-1, -1))

        // ---- top shelf ----
        val shelf = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = Lite.box(Color.argb(0x1C, 255, 255, 255), 40f, Color.argb(0x22, 255, 255, 255), 1.5f)
            setPadding(Lite.px(56), Lite.px(40), Lite.px(56), Lite.px(36))
        }
        // time side (right in Arabic)
        val timeCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.START or Gravity.CENTER_VERTICAL }
        clock = Lite.text(this, 132f, Lite.WHITE).apply { typeface = android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL) }
        dates = Lite.text(this, 30f, Lite.SOFT)
        nextPrayer = Lite.text(this, 32f, Lite.WHITE, bold = true).apply { setPadding(Lite.px(22), Lite.px(10), Lite.px(22), Lite.px(10)) }
        nextPrayer.background = Lite.box(Color.argb(0x2A, 255, 255, 255), 30f)
        timeCol.addView(clock)
        timeCol.addView(dates, LinearLayout.LayoutParams(-2, -2).apply { topMargin = Lite.px(6) })
        timeCol.addView(nextPrayer, LinearLayout.LayoutParams(-2, -2).apply { topMargin = Lite.px(22) })
        shelf.addView(timeCol, LinearLayout.LayoutParams(Lite.px(560), -1))
        shelf.addView(View(this).apply { setBackgroundColor(Color.argb(0x26, 255, 255, 255)) },
            LinearLayout.LayoutParams(Lite.px(2), -1).apply { marginStart = Lite.px(30); marginEnd = Lite.px(46) })
        // words side
        val words = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
        verse = Lite.text(this, 46f, Lite.WHITE, bold = true, serif = true).apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END; setLineSpacing(0f, 1.15f) }
        verseRef = Lite.text(this, 24f, Lite.FAINT)
        hadith = Lite.text(this, 32f, Lite.SOFT, serif = true).apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END; setLineSpacing(0f, 1.15f) }
        words.addView(verse); words.addView(verseRef, LinearLayout.LayoutParams(-2, -2).apply { topMargin = Lite.px(8) })
        words.addView(hadith, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Lite.px(26) })
        prayers = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        words.addView(prayers, LinearLayout.LayoutParams(-1, Lite.px(64)).apply { topMargin = Lite.px(30) })
        shelf.addView(words, LinearLayout.LayoutParams(0, -1, 1f))
        col.addView(shelf, LinearLayout.LayoutParams(-1, Lite.px(430)))

        // ---- apps ----
        grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false }
        col.addView(grid, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Lite.px(54) })
    }

    // ---------- time, prayers, words ----------

    private fun tick() {
        val now = Date()
        clock.text = Lite.ar(SimpleDateFormat("h:mm", Locale.US).format(now))
        dates.text = SimpleDateFormat("EEEE d MMMM", Locale("ar")).format(now) + "  ·  " + Lite.hijriText()
        val d = Faith.prayers(this)
        val key = d.city + d.next + d.times.joinToString()
        if (key != shelfKey) { shelfKey = key; buildPrayers(d) }
        val city = Cities.list[Prefs.city(this)]
        val (name, time, left) = Prayer.next(city.lat, city.lng)
        val l = if (left >= 60) Lite.ar(left / 60) + " س " + Lite.ar(left % 60) + " د" else Lite.ar(left) + " د"
        val np = name + " " + time + "  ·  بعد " + l
        if (nextPrayer.text.toString() != np) nextPrayer.text = np
    }

    private fun buildPrayers(d: Faith.Day) {
        prayers.removeAllViews()
        prayers.addView(Lite.text(this, 24f, Lite.FAINT).apply { text = d.city; gravity = Gravity.CENTER_VERTICAL },
            LinearLayout.LayoutParams(-2, -1).apply { marginEnd = Lite.px(18) })
        d.names.forEachIndexed { i, n ->
            val next = i == d.next
            prayers.addView(Lite.text(this, 26f, if (next) Color.rgb(0x10, 0x12, 0x18) else Lite.SOFT, bold = next).apply {
                text = n + "  " + d.times[i]; gravity = Gravity.CENTER; maxLines = 1
                setPadding(Lite.px(16), 0, Lite.px(16), 0)
                if (next) background = Lite.box(Color.WHITE, 32f)
            }, LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = Lite.px(4); marginEnd = Lite.px(4) })
        }
    }

    private fun showWords() {
        val (ay, hd) = Faith.current(this)
        verse.text = "﴿" + ay.text + "﴾"
        verseRef.text = ay.ref
        hadith.text = "«" + hd.text + "»  ·  " + hd.source
    }

    // ---------- apps ----------

    private fun loadApps() {
        io.execute {
            val pm = packageManager
            val seen = HashSet<String>()
            val list = ArrayList<App>()
            for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
                for (ri in pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                    val pkg = ri.activityInfo.packageName
                    if (pkg == packageName || !seen.add(pkg)) continue
                    val ai = ri.activityInfo.applicationInfo
                    val banner = try { ri.activityInfo.loadBanner(pm) ?: ai.loadBanner(pm) } catch (_: Exception) { null }
                    val icon = try { ri.loadIcon(pm) } catch (_: Exception) { null }
                    // shrink to the card's real size: big banners/icons cost memory and make the TV stutter
                    list.add(App(pkg, ri.loadLabel(pm).toString(), small(banner, 300, 169), small(icon, 104, 104)))
                }
            }
            // the user's order first (kept as it is), new apps after it in A–Z
            val saved = Prefs.order(this)
            val known = list.associateBy { it.pkg }
            val ordered = saved.mapNotNull { known[it] } + list.filter { it.pkg !in saved }.sortedBy { it.label }
            Prefs.setOrder(this, ordered.map { it.pkg })
            ui.post { if (ordered.map { it.pkg } != apps.map { it.pkg }) { apps = ordered; showApps() } }
        }
    }

    private fun small(d: Drawable?, w: Int, h: Int): Drawable? {
        if (d == null) return null
        return try {
            val bw = Lite.px(w).coerceAtLeast(1); val bh = Lite.px(h).coerceAtLeast(1)
            val b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, bw, bh); d.draw(Canvas(b))
            android.graphics.drawable.BitmapDrawable(resources, b)
        } catch (_: Exception) { d }
    }

    private fun showApps() {
        grid.removeAllViews()
        lastRow = -1
        val cols = 5
        val items = apps.map { it as Any } + "settings"
        var row: LinearLayout? = null
        items.forEachIndexed { i, item ->
            if (i % cols == 0) {
                row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; clipChildren = false; clipToPadding = false }
                grid.addView(row, LinearLayout.LayoutParams(-1, Lite.px(250)).apply { if (i > 0) topMargin = Lite.px(18) })
            }
            row!!.addView(card(item), LinearLayout.LayoutParams(Lite.px(300), -1).apply { if (i % cols > 0) marginStart = Lite.px(40) })
        }
        restoreFocus()
    }

    private fun card(item: Any): View {
        val app = item as? App
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false; gravity = Gravity.CENTER_HORIZONTAL }
        val tile = FrameLayout(this).apply {
            clipToOutline = true
            background = Lite.box(if (app == null) Color.argb(0x30, 255, 255, 255) else tint(app.icon), 26f)
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
        }
        if (app?.banner != null) tile.addView(ImageView(this).apply { setImageDrawable(app.banner); scaleType = ImageView.ScaleType.CENTER_CROP },
            FrameLayout.LayoutParams(-1, -1))
        else tile.addView(ImageView(this).apply {
            if (app != null) setImageDrawable(app.icon) else { setImageResource(android.R.drawable.ic_menu_manage); setColorFilter(Color.WHITE) }
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, FrameLayout.LayoutParams(Lite.px(104), Lite.px(104), Gravity.CENTER))
        wrap.addView(tile, LinearLayout.LayoutParams(-1, Lite.px(169)))
        val name = Lite.text(this, 26f, Lite.WHITE, bold = true).apply {
            text = app?.label ?: "الإعدادات"; gravity = Gravity.CENTER; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; alpha = 0f
        }
        wrap.addView(name, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Lite.px(22) })
        wrap.isFocusable = true
        wrap.tag = app?.pkg ?: "settings"
        wrap.contentDescription = app?.label ?: "الإعدادات"
        val frame = Lite.box(Color.TRANSPARENT, 26f, Color.argb(0xE6, 255, 255, 255), 4f)
        wrap.setOnFocusChangeListener { _, has ->
            // Apple TV: the chosen card grows, its name shows under it (light: no shadow, no new objects per move)
            val sc = if (has) 1.1f else 1f
            tile.scaleX = sc; tile.scaleY = sc   // instant: no animation frames to draw
            tile.foreground = if (has) frame else null
            name.alpha = if (has) 1f else 0f
            if (has) { lastFocus = wrap.tag as String; scrollTo(wrap) }
        }
        wrap.setOnClickListener {
            if (app == null) startActivity(Intent(this, SettingsActivity::class.java)) else open(app)
        }
        wrap.setOnLongClickListener { if (app != null) pinFirst(app); true }
        return wrap
    }

    /** A soft colour from the app's icon, for apps without a TV banner. */
    private fun tint(d: Drawable?): Int {
        if (d == null) return Color.argb(0x40, 255, 255, 255)
        return try {
            val b = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888); val cv = Canvas(b)
            d.setBounds(0, 0, 8, 8); d.draw(cv)
            var r = 0; var g = 0; var bl = 0; var n = 0
            for (x in 0 until 8) for (y in 0 until 8) { val p = b.getPixel(x, y); if (Color.alpha(p) > 128) { r += Color.red(p); g += Color.green(p); bl += Color.blue(p); n++ } }
            b.recycle()
            if (n == 0) Color.argb(0x40, 255, 255, 255) else Color.rgb((r / n * 0.55).toInt(), (g / n * 0.55).toInt(), (bl / n * 0.55).toInt())
        } catch (_: Exception) { Color.argb(0x40, 255, 255, 255) }
    }

    private fun scrollTo(v: View) {
        val row = v.parent as? View ?: return
        val r = grid.indexOfChild(row)
        if (r == lastRow) return
        lastRow = r
        val y = row.top + grid.top - Lite.px(120)
        scroll.scrollTo(0, if (r == 0) 0 else y.coerceAtLeast(0))
    }

    private fun pinFirst(app: App) {
        val o = apps.toMutableList(); o.remove(app); o.add(0, app)
        apps = o; Prefs.setOrder(this, o.map { it.pkg }); lastFocus = app.pkg
        Toast.makeText(this, app.label + " صار أول تطبيق", Toast.LENGTH_SHORT).show()
        showApps()
    }

    private fun open(app: App) {
        val pm = packageManager
        val i = pm.getLeanbackLaunchIntentForPackage(app.pkg) ?: pm.getLaunchIntentForPackage(app.pkg)
        if (i == null) { Toast.makeText(this, "ما قدرت أفتح " + app.label, Toast.LENGTH_SHORT).show(); return }
        leftHome = true
        Warm.setLast(this, app.pkg)
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
    }

    private fun restoreFocus() {
        val v = lastFocus?.let { grid.findViewWithTag<View>(it) } ?: (grid.getChildAt(0) as? ViewGroup)?.getChildAt(0)
        v?.requestFocus()
    }

    // ---------- life ----------

    override fun onStart() {
        super.onStart()
        if (leftHome && leftAt > 0 && SystemClock.elapsedRealtime() - leftAt > 1500) Faith.advance(this)
        if (leftAt > 0) loadApps()   // apps added or removed while away
        leftHome = false
        showWords()
    }

    override fun onResume() {
        super.onResume()
        onHome = true; lastInput = SystemClock.elapsedRealtime()
        ui.removeCallbacks(tickRun); tickRun.run()
        AdBlockService.startIfOn(this)
        restoreFocus()
    }

    override fun onPause() { super.onPause(); onHome = false; ui.removeCallbacks(tickRun) }
    override fun onStop() { super.onStop(); leftAt = SystemClock.elapsedRealtime() }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent?.getBooleanExtra("reload", false) == true) loadApps()
        scroll.smoothScrollTo(0, 0)
        ((grid.getChildAt(0) as? ViewGroup)?.getChildAt(0))?.requestFocus()
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        lastInput = SystemClock.elapsedRealtime()
        if (e.action == KeyEvent.ACTION_DOWN && e.keyCode == KeyEvent.KEYCODE_MENU) {
            val f = currentFocus?.tag as? String
            apps.firstOrNull { it.pkg == f }?.let { pinFirst(it); return true }
        }
        return super.dispatchKeyEvent(e)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { scroll.smoothScrollTo(0, 0); ((grid.getChildAt(0) as? ViewGroup)?.getChildAt(0))?.requestFocus() }

    companion object {
        @Volatile var onHome = false
        @Volatile var lastInput = 0L
        @Volatile var leftHome = false
        fun homeIdle(minutes: Int) = onHome && SystemClock.elapsedRealtime() - lastInput > minutes * 60_000L
    }
}
