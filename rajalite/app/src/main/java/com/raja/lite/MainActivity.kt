package com.raja.lite

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.IntentFilter
import android.os.Build
import android.util.LruCache
import android.view.Choreographer
import android.view.ViewTreeObserver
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

    class App(val pkg: String, val label: String, val comp: ComponentName, val stamp: Long)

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
    private var dirty = false            // an app was installed, removed or updated while we were away
    private var loading = false
    private var building = 0             // bumps to cancel an older row-by-row build
    private var focusPending = false     // put the remembered focus back once its row exists
    private var createdAt = 0L
    private var firstRowMs = -1L
    private val labels = HashMap<String, String>()          // pkg:stamp -> label, kept between refreshes
    private val bmps = LruCache<String, Bitmap>(64)         // ready icons, kept between refreshes

    // latency meter (hold BACK about 1 s on the home screen to show or hide it)
    private var latOn = false
    private var latView: TextView? = null
    private var keyAt = 0L
    private var keyArrived = 0L
    private var swallowBack = false
    private val lat = ArrayList<Long>()
    private var latLast = 0L; private var latMax = 0L
    private var latIn = 0L; private var latUi = 0L
    private var longFrames = 0; private var worstFrame = 0L; private var lastFrameNs = 0L
    private val frameCb = object : Choreographer.FrameCallback {
        override fun doFrame(ns: Long) {
            if (lastFrameNs != 0L) {
                val gap = (ns - lastFrameNs) / 1_000_000
                if (gap > 100) { longFrames++; if (gap > worstFrame) worstFrame = gap }
            }
            lastFrameNs = ns
            if (latOn) Choreographer.getInstance().postFrameCallback(this)
        }
    }
    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { dirty = true; if (onHome) refresh() }
    }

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
        createdAt = SystemClock.uptimeMillis()
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED); addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(pkgReceiver, f, Context.RECEIVER_NOT_EXPORTED) else registerReceiver(pkgReceiver, f)
        refresh()
    }

    override fun onDestroy() { try { unregisterReceiver(pkgReceiver) } catch (_: Exception) {}; super.onDestroy() }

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

    /** Finds the installed apps (names only: fast), keeps the ready icons, and redraws only if something really changed. */
    private fun refresh() {
        if (loading) { dirty = true; return }
        loading = true; dirty = false
        io.execute {
            val pm = packageManager
            val seen = HashSet<String>()
            val list = ArrayList<App>()
            for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
                for (ri in pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                    val ai = ri.activityInfo
                    val pkg = ai.packageName
                    if (pkg == packageName || !seen.add(pkg)) continue
                    val stamp = try { pm.getPackageInfo(pkg, 0).lastUpdateTime } catch (_: Exception) { 0L }
                    val key = pkg + ":" + stamp
                    var label = synchronized(labels) { labels[key] }
                    if (label == null) { label = ri.loadLabel(pm).toString(); synchronized(labels) { labels[key] = label } }
                    list.add(App(pkg, label, ComponentName(pkg, ai.name), stamp))
                }
            }
            // the user's order first (kept as it is), new apps after it in A-Z
            val saved = Prefs.order(this)
            val known = list.associateBy { it.pkg }
            val ordered = saved.mapNotNull { known[it] } + list.filter { it.pkg !in saved }.sortedBy { it.label }
            val pkgs = ordered.map { it.pkg }
            if (pkgs != saved) Prefs.setOrder(this, pkgs)
            val keys = ordered.map { it.pkg + ":" + it.stamp }
            ui.post {
                loading = false
                if (keys != apps.map { it.pkg + ":" + it.stamp }) { apps = ordered; showApps() }
                if (dirty) refresh()
            }
        }
    }

    /** The first row is built at once; the others follow one per frame, so the remote answers from the first moment. */
    private fun showApps() {
        val gen = ++building
        grid.removeAllViews()
        lastRow = -1
        val items = apps.map { it as Any } + "settings"
        val rows = items.chunked(COLS)
        focusPending = lastFocus != null
        fun build(r: Int) {
            if (gen != building) return
            if (r >= rows.size) { focusPending = false; return }
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; clipChildren = false; clipToPadding = false }
            rows[r].forEachIndexed { i, item ->
                row.addView(card(item), LinearLayout.LayoutParams(Lite.px(CARD_W), -1).apply { if (i > 0) marginStart = Lite.px(GAP) })
            }
            grid.addView(row, LinearLayout.LayoutParams(-1, Lite.px(ROW_H)).apply { if (r > 0) topMargin = Lite.px(20) })
            if (r == 0) {
                if (firstRowMs < 0) firstRowMs = SystemClock.uptimeMillis() - createdAt
                val back = lastFocus?.let { grid.findViewWithTag<View>(it) }
                if (back != null) { back.requestFocus(); focusPending = false } else (row.getChildAt(0))?.requestFocus()
            } else if (focusPending) {
                lastFocus?.let { t -> grid.findViewWithTag<View>(t) }?.let { it.requestFocus(); focusPending = false }
            }
            ui.post { build(r + 1) }
        }
        build(0)
    }

    private fun card(item: Any): View {
        val app = item as? App
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false; gravity = Gravity.CENTER_HORIZONTAL }
        val tile = FrameLayout(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.argb(0x2E, 255, 255, 255)) }
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
            clipToOutline = true
        }
        val img = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        if (app != null) {
            tile.addView(img, FrameLayout.LayoutParams(Lite.px(TILE - 28), Lite.px(TILE - 28), Gravity.CENTER))
            iconFor(app, img)
        } else {
            img.setImageResource(android.R.drawable.ic_menu_manage); img.setColorFilter(Color.WHITE)
            tile.addView(img, FrameLayout.LayoutParams(Lite.px(56), Lite.px(56), Gravity.CENTER))
        }
        wrap.addView(tile, LinearLayout.LayoutParams(Lite.px(TILE), Lite.px(TILE)))
        val name = Lite.text(this, 24f, Lite.WHITE, bold = true).apply {
            text = app?.label ?: "الإعدادات"; gravity = Gravity.CENTER; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; alpha = 0f
        }
        wrap.addView(name, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Lite.px(14) })
        wrap.isFocusable = true
        wrap.tag = app?.pkg ?: "settings"
        wrap.contentDescription = app?.label ?: "الإعدادات"
        // one white ring per card, made once; the icon never changes size, the ring just appears on the chosen one
        val ring = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.TRANSPARENT); setStroke(Lite.px(6f).toInt().coerceAtLeast(2), Color.WHITE) }
        wrap.setOnFocusChangeListener { _, has ->
            tile.foreground = if (has) ring else null
            name.alpha = if (has) 1f else 0f
            if (has) { lastFocus = wrap.tag as String; scrollTo(wrap); markFocused() }
        }
        wrap.setOnClickListener {
            if (app == null) startActivity(Intent(this, SettingsActivity::class.java)) else open(app)
        }
        wrap.setOnLongClickListener { if (app != null) pinFirst(app); true }
        return wrap
    }

    /** Icon from the cache, or made once on a worker thread and kept. */
    private fun iconFor(app: App, into: ImageView) {
        val key = app.pkg + ":" + app.stamp
        into.tag = key
        bmps.get(key)?.let { into.setImageBitmap(it); return }
        io.execute {
            val b = try {
                val d = packageManager.getActivityIcon(app.comp)
                val sz = Lite.px(TILE - 28).coerceAtLeast(8)
                val bm = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
                d.setBounds(0, 0, sz, sz); d.draw(Canvas(bm)); bm
            } catch (_: Exception) { null }
            if (b != null) { bmps.put(key, b); ui.post { if (into.tag == key) into.setImageBitmap(b) } }
        }
    }

    // ---------- latency meter ----------

    /** Called when an arrow press has moved the focus: measure until the next frame starts to draw. */
    private fun markFocused() {
        if (!latOn || keyAt == 0L) return
        val t = keyAt; val arrived = keyArrived; keyAt = 0L
        val v = root
        v.viewTreeObserver.addOnDrawListener(object : ViewTreeObserver.OnDrawListener {
            override fun onDraw() {
                val now = SystemClock.uptimeMillis()
                v.post { v.viewTreeObserver.removeOnDrawListener(this) }
                latLast = now - t; latIn = arrived - t; latUi = now - arrived
                lat.add(latLast); if (lat.size > 20) lat.removeAt(0)
                if (latLast > latMax) latMax = latLast
                showLat()
            }
        })
        v.invalidate()
    }

    private fun showLat() {
        val v = latView ?: return
        val avg = if (lat.isEmpty()) 0 else lat.sum() / lat.size
        v.text = "آخر سهم: " + latLast + " ms  (طابور النظام " + latIn + " + التطبيق " + latUi + ")\n" +
            "المتوسط: " + avg + "   الأعلى: " + latMax + "   لقطات بطيئة: " + longFrames + " (أبطأ " + worstFrame + " ms)\n" +
            "ظهور أول صف: " + firstRowMs + " ms"
    }

    private fun toggleLat() {
        latOn = !latOn
        if (latOn) {
            lat.clear(); latMax = 0; latLast = 0; longFrames = 0; worstFrame = 0; lastFrameNs = 0
            if (latView == null) {
                latView = Lite.text(this, 24f, Color.WHITE).apply {
                    setBackgroundColor(Color.argb(0xB0, 0, 0, 0)); setPadding(Lite.px(16), Lite.px(10), Lite.px(16), Lite.px(10))
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                }
                root.addView(latView, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END))
            }
            latView!!.visibility = View.VISIBLE
            showLat()
            Choreographer.getInstance().postFrameCallback(frameCb)
        } else latView?.visibility = View.GONE
    }

    private fun scrollTo(v: View) {
        val row = v.parent as? View ?: return
        val r = grid.indexOfChild(row)
        if (r == lastRow) return
        if (r > 0 && row.top == 0) { v.post { scrollTo(v) }; return }   // row not laid out yet: try again next frame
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
        if (trimmed) { trimmed = false; showApps() }
        if (dirty) refresh()   // only when an app was installed, removed or updated while away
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
    override fun onStop() {
        super.onStop(); leftAt = SystemClock.elapsedRealtime()
        if (latOn) toggleLat()   // the meter must not keep drawing frames while another app is on screen
    }

    private var trimmed = false
    /** Only under real memory pressure: let go of the cards and pictures, and rebuild them when we come back. */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND && !onHome) {
            building++; grid.removeAllViews(); bmps.evictAll(); trimmed = true
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent?.getBooleanExtra("reload", false) == true) refresh()
        scroll.smoothScrollTo(0, 0)
        ((grid.getChildAt(0) as? ViewGroup)?.getChildAt(0))?.requestFocus()
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        lastInput = SystemClock.elapsedRealtime()
        if (e.keyCode == KeyEvent.KEYCODE_BACK) {
            // hold BACK about a second: show or hide the latency meter
            if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 3) { swallowBack = true; toggleLat(); return true }
            if (e.action == KeyEvent.ACTION_UP && swallowBack) { swallowBack = false; return true }
        }
        if (e.action == KeyEvent.ACTION_DOWN && (e.keyCode == KeyEvent.KEYCODE_DPAD_LEFT || e.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                e.keyCode == KeyEvent.KEYCODE_DPAD_UP || e.keyCode == KeyEvent.KEYCODE_DPAD_DOWN)) {
            focusPending = false
            keyAt = e.eventTime; keyArrived = SystemClock.uptimeMillis()
        }
        if (e.action == KeyEvent.ACTION_DOWN && e.keyCode == KeyEvent.KEYCODE_MENU) {
            val f = currentFocus?.tag as? String
            apps.firstOrNull { it.pkg == f }?.let { pinFirst(it); return true }
        }
        return super.dispatchKeyEvent(e)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { scroll.smoothScrollTo(0, 0); ((grid.getChildAt(0) as? ViewGroup)?.getChildAt(0))?.requestFocus() }

    companion object {
        const val COLS = 8
        const val TILE = 132
        const val CARD_W = 170
        const val GAP = 48
        const val ROW_H = 190
        @Volatile var onHome = false
        @Volatile var lastInput = 0L
        @Volatile var leftHome = false
        fun homeIdle(minutes: Int) = onHome && SystemClock.elapsedRealtime() - lastInput > minutes * 60_000L
    }
}
