package com.raja.os

import android.app.Activity
import android.app.AlertDialog
import android.provider.Settings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.net.ConnectivityManager
import android.os.Bundle
import android.widget.Toast

class MainActivity : Activity() {

    companion object {
        const val RAJA_TV = "com.raja.tv"
    }

    private lateinit var home: HomeView
    private var askedHomeKey = false

    private val timeRx = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { home.tick() }
    }
    private val netRx = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { home.online = isOnline() }
    }
    private val pkgRx = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { loadApps() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        home = HomeView(this)
        setContentView(home)
        home.listener = object : HomeView.Listener {
            override fun onOpen(card: AppCard) = open(card)
            override fun onTab(index: Int) {
                if (index != 0) Toast.makeText(this@MainActivity, "هذا القسم قريبًا", Toast.LENGTH_SHORT).show()
            }
        }
        home.requestFocus()
        registerReceiver(pkgRx, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        })
        loadApps()
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(timeRx, IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        })
        @Suppress("DEPRECATION")
        registerReceiver(netRx, IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION))
        home.tick()
        home.online = isOnline()
        home.requestFocus()
        askHomeKey()
    }

    /** Until the Home-button service is on, offer to open the accessibility settings (once per launch). */
    private fun askHomeKey() {
        if (askedHomeKey || HomeKeyService.isEnabled(this)) return
        askedHomeKey = true
        AlertDialog.Builder(this)
            .setTitle("خلّ زر Home يفتح RAJA OS")
            .setMessage("مرة وحدة بس: من الصفحة الجاية اختر «RAJA OS: زر Home» وفعّله.")
            .setPositiveButton("فتح الإعدادات") { _, _ ->
                try {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {
                    Toast.makeText(this, "افتحها من الإعدادات ← إمكانية الوصول", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("لاحقًا", null)
            .show()
    }

    override fun onPause() {
        super.onPause()
        try { unregisterReceiver(timeRx) } catch (e: Exception) {}
        try { unregisterReceiver(netRx) } catch (e: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(pkgRx) } catch (e: Exception) {}
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        home.resetFocus()
    }

    @Suppress("DEPRECATION")
    private fun isOnline(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.activeNetworkInfo?.isConnected == true
    }

    private fun open(card: AppCard) {
        val pm = packageManager
        val i = pm.getLeanbackLaunchIntentForPackage(card.pkg) ?: pm.getLaunchIntentForPackage(card.pkg)
        if (i == null) {
            Toast.makeText(this, "${card.label} غير مثبّت على الشاشة", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Toast.makeText(this, "تعذّر فتح ${card.label}", Toast.LENGTH_SHORT).show()
        }
    }

    /** Reads the installed apps (TV apps first) off the main thread. */
    private fun loadApps() {
        Thread {
            val pm = packageManager
            val seen = LinkedHashMap<String, ResolveInfo>()
            for (cat in arrayOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
                val q = Intent(Intent.ACTION_MAIN).addCategory(cat)
                for (ri in pm.queryIntentActivities(q, 0)) {
                    val p = ri.activityInfo.packageName
                    if (p != packageName && !seen.containsKey(p)) seen[p] = ri
                }
            }
            val list = ArrayList<AppCard>()
            for ((p, ri) in seen) {
                val label = try { ri.loadLabel(pm).toString() } catch (e: Exception) { p }
                val icon = try { ri.loadIcon(pm) } catch (e: Exception) { null }
                val banner = try { ri.activityInfo.loadBanner(pm) ?: pm.getApplicationBanner(p) } catch (e: Exception) { null }
                list.add(AppCard(p, label, icon, banner, colorFor(p, icon)))
            }
            if (list.none { it.pkg == RAJA_TV }) {
                list.add(AppCard(RAJA_TV, "RAJA TV", null, null, Color.rgb(0x3A, 0x2C, 0x16), installed = false))
            }
            val sorted = list.sortedWith(compareBy<AppCard>({ rank(it) }, { it.label.lowercase() }))
            runOnUiThread { home.cards = sorted }
        }.start()
    }

    /** Order from the approved design: Shahid, RAJA TV, Netflix, YouTube, then the rest. */
    private fun rank(c: AppCard): Int {
        val p = c.pkg.lowercase()
        val l = c.label.lowercase()
        return when {
            p.contains("shahid") || l.contains("shahid") || l.contains("شاهد") -> 0
            p == RAJA_TV -> 1
            p.contains("netflix") -> 2
            p == "com.google.android.youtube.tv" || p == "com.google.android.youtube" -> 3
            p.contains("raja") -> 4
            else -> 10
        }
    }

    /** Card colour: brand colours for the known apps, otherwise a dark tone of the app icon. */
    private fun colorFor(p: String, icon: Drawable?): Int {
        val lp = p.lowercase()
        if (lp.contains("netflix")) return Color.rgb(0x5A, 0x0B, 0x10)
        if (lp.contains("youtube")) return Color.rgb(0x4A, 0x36, 0x24)
        if (lp.contains("shahid")) return Color.rgb(0x0B, 0x3C, 0x46)
        if (lp == RAJA_TV) return Color.rgb(0x3A, 0x2C, 0x16)
        if (icon == null) return Color.rgb(0x2A, 0x2A, 0x2E)
        return try {
            val b = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
            icon.setBounds(0, 0, 8, 8)
            icon.draw(Canvas(b))
            var r = 0L; var g = 0L; var bl = 0L; var n = 0
            for (y in 0 until 8) for (x in 0 until 8) {
                val px = b.getPixel(x, y)
                if (Color.alpha(px) < 128) continue
                r += Color.red(px); g += Color.green(px); bl += Color.blue(px); n++
            }
            b.recycle()
            if (n == 0) return Color.rgb(0x2A, 0x2A, 0x2E)
            val hsv = FloatArray(3)
            Color.colorToHSV(Color.rgb((r / n).toInt(), (g / n).toInt(), (bl / n).toInt()), hsv)
            hsv[1] = minOf(hsv[1], 0.75f)
            hsv[2] = 0.34f
            Color.HSVToColor(hsv)
        } catch (e: Exception) {
            Color.rgb(0x2A, 0x2A, 0x2E)
        }
    }
}
