package com.raja.lite

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.SystemClock

/** Frees memory and temporary files: RAJA OS Lite's own cache and pictures, and the apps resting in the background
 *  (only apps the user installed; system services and the app on screen are left alone). It can run by itself
 *  every 10 minutes up to every 24 hours. */
object Cleaner {
    /** Choices for running by itself, in minutes; 0 = off. */
    val every = intArrayOf(0, 10, 30, 60, 180, 360, 720, 1440)
    val names = arrayOf("إيقاف", "كل ١٠ دقائق", "كل ٣٠ دقيقة", "كل ساعة", "كل ٣ ساعات", "كل ٦ ساعات", "كل ١٢ ساعة", "كل ٢٤ ساعة")

    class Result(val freedMb: Long, val apps: Int, val cacheMb: Long)

    fun availMb(c: Context): Long {
        val am = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.availMem / 1_048_576L
    }

    /** The apps a person opens (what fills the memory), except the ready ones, RAJA OS Lite and the TV's settings. */
    fun appsToStop(c: Context): List<String> {
        val warm = Warm.keep(c)
        return Warm.apps(c).map { it.first }.filter { it !in warm && it != c.packageName && !it.contains("settings") }
    }

    class Deep(val apps: Int, val freedMb: Long)

    /** Real cleaning: presses «إيقاف إجباري» on every running app (as a person would), then measures the memory freed. */
    fun deep(c: Context): Deep? {
        val before = availMb(c)
        try { wipe(c.cacheDir); wipe(c.externalCacheDir) } catch (_: Exception) {}
        val n = Stopper.run(c, appsToStop(c)) ?: return null
        Runtime.getRuntime().gc()
        try { Thread.sleep(1500) } catch (_: Exception) {}
        p(c).edit().putLong("last", System.currentTimeMillis()).apply()
        return Deep(n, (availMb(c) - before).coerceAtLeast(0))
    }

    private fun p(c: Context) = c.getSharedPreferences("cleaner", Context.MODE_PRIVATE)
    fun choice(c: Context): Int = p(c).getInt("every", 0).coerceIn(0, every.size - 1)
    fun lastRun(c: Context): Long = p(c).getLong("last", 0L)

    fun setChoice(c: Context, i: Int) {
        p(c).edit().putInt("every", i).apply()
        schedule(c)
    }

    /** (Re)sets the timer from the saved choice. */
    fun schedule(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(c, 7, Intent(c, CleanReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.cancel(pi)
        val min = every[choice(c)]
        if (min == 0) return
        val ms = min * 60_000L
        am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + ms, ms, pi)
    }

    private fun sizeOf(f: java.io.File?): Long = if (f == null || !f.exists()) 0L else if (f.isFile) f.length() else (f.listFiles()?.sumOf { sizeOf(it) } ?: 0L)
    private fun wipe(f: java.io.File?) { f?.listFiles()?.forEach { if (it.isDirectory) { wipe(it); it.delete() } else it.delete() } }

    /** Does the cleaning; safe to call from any thread except for the in-memory picture caches (main thread). */
    fun run(c: Context): Result {
        val am = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        fun avail(): Long = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.availMem
        val before = avail()
        val cache = sizeOf(c.cacheDir) + sizeOf(c.externalCacheDir) + sizeOf(c.codeCacheDir)
        try { wipe(c.cacheDir); wipe(c.externalCacheDir); wipe(c.codeCacheDir) } catch (_: Exception) {}
        var n = 0
        try {
            val warm = Warm.keep(c)
            for (ai in c.packageManager.getInstalledApplications(0)) {
                if (ai.packageName in warm) continue   // stays ready, opens fast
                if (ai.packageName == c.packageName || ai.flags and ApplicationInfo.FLAG_SYSTEM != 0 || ai.flags and ApplicationInfo.FLAG_PERSISTENT != 0) continue
                am.killBackgroundProcesses(ai.packageName); n++
            }
        } catch (_: Exception) {}
        Runtime.getRuntime().gc()
        try { Thread.sleep(800) } catch (_: Exception) {}
        p(c).edit().putLong("last", System.currentTimeMillis()).apply()
        return Result(((avail() - before) / 1_048_576L).coerceAtLeast(0), n, cache / 1_048_576L)
    }
}

/** Clears the cache of every app on the TV, the way a person would: app info → «مسح ذاكرة التخزين المؤقت» → OK.
 *  Android lets only the system clear other apps' caches directly, so this goes through the TV's own settings
 *  with the accessibility service RAJA OS already uses for the Home button. */
object CacheSweep {
    @Volatile var running = false
    private val clearWords = listOf("cache", "المؤقت", "المؤقّت", "المؤقته", "المؤقتة")
    private val okWords = setOf("ok", "حسنًا", "حسنا", "موافق", "تأكيد", "clear", "محو", "مسح", "نعم", "yes")

    fun ready(c: Context) = LiteService.isEnabled(c) && LiteService.instance != null

    /** Apps a person uses (with a TV or phone launcher entry) plus everything they installed. */
    fun targets(c: Context): List<String> {
        val pm = c.packageManager
        val set = LinkedHashSet<String>()
        for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER))
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(cat), 0).forEach { set.add(it.activityInfo.packageName) }
        pm.getInstalledApplications(0).filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }.forEach { set.add(it.packageName) }
        set.remove(c.packageName)
        set.removeAll { it.contains("settings") || it == "com.google.android.tvlauncher" || it == "com.google.android.apps.tv.launcherx" }
        return set.toList()
    }

    private fun free(): Long = try { android.os.StatFs(android.os.Environment.getDataDirectory().path).availableBytes } catch (_: Exception) { 0L }

    private fun walk(n: android.view.accessibility.AccessibilityNodeInfo?, out: MutableList<android.view.accessibility.AccessibilityNodeInfo>) {
        if (n == null) return
        out.add(n)
        for (i in 0 until n.childCount) walk(n.getChild(i), out)
    }
    private fun label(n: android.view.accessibility.AccessibilityNodeInfo) = ((n.text ?: n.contentDescription)?.toString() ?: "").trim()
    private fun press(n: android.view.accessibility.AccessibilityNodeInfo): Boolean {
        var x: android.view.accessibility.AccessibilityNodeInfo? = n
        while (x != null && !x.isClickable) x = x.parent
        return (x ?: n).performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
    }
    private fun find(svc: LiteService, ms: Long, test: (String) -> Boolean): android.view.accessibility.AccessibilityNodeInfo? {
        val end = SystemClock.elapsedRealtime() + ms
        while (SystemClock.elapsedRealtime() < end) {
            val all = ArrayList<android.view.accessibility.AccessibilityNodeInfo>()
            try { walk(svc.rootInActiveWindow, all) } catch (_: Exception) {}
            all.firstOrNull { val t = label(it); t.isNotEmpty() && test(t) }?.let { return it }
            Thread.sleep(250)
        }
        return null
    }

    class Result(val apps: Int, val freedMb: Long)

    /** Runs on a background thread; ends back on the home screen. */
    fun run(c: Context): Result? {
        val svc = LiteService.instance ?: return null
        if (running || Stopper.running) return null
        running = true
        var done = 0
        val before = free()
        try {
            val warm = Warm.keep(c)
            for (pkg in targets(c).filter { it !in warm }) {
                try {
                    c.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$pkg"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
                } catch (_: Exception) { continue }
                val btn = find(svc, 3500) { t -> val l = t.lowercase(); clearWords.any { l.contains(it) } && !l.contains("data") && !l.contains("البيانات") } ?: continue
                if (!btn.isEnabled) continue
                if (!press(btn)) continue
                // a confirmation screen or dialog follows on most TVs
                find(svc, 2000) { t -> t.lowercase() in okWords }?.let { press(it) }
                done++
                android.util.Log.i("RajaClean", "cache cleared: $pkg")
                Thread.sleep(500)
            }
        } finally {
            running = false
            try { c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)) } catch (_: Exception) {}
        }
        android.util.Log.i("RajaClean", "sweep done: $done apps")
        return Result(done, ((free() - before) / 1_048_576L).coerceAtLeast(0))
    }
}

class CleanReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == Intent.ACTION_MY_PACKAGE_REPLACED) { Cleaner.schedule(c); return }
        val done = goAsync()
        Thread {
            try {
                // only while nobody is watching (home screen, remote untouched 5 min): stop the apps, then clear caches
                if (CacheSweep.ready(c) && MainActivity.homeIdle(5)) {
                    Cleaner.deep(c.applicationContext)
                    CacheSweep.run(c.applicationContext)
                }
            } finally { done.finish() }
        }.start()
    }
}
