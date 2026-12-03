package com.raja.sadu

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.SystemClock

/** Frees memory and temporary files: RAJA OS's own cache and pictures, and the apps resting in the background
 *  (only apps the user installed; system services and the app on screen are left alone). It can run by itself
 *  every 10 minutes up to every 24 hours. */
object Cleaner {
    /** Choices for running by itself, in minutes; 0 = off. */
    val every = intArrayOf(0, 10, 30, 60, 180, 360, 720, 1440)
    val names = arrayOf("إيقاف", "كل ١٠ دقائق", "كل ٣٠ دقيقة", "كل ساعة", "كل ٣ ساعات", "كل ٦ ساعات", "كل ١٢ ساعة", "كل ٢٤ ساعة")

    class Result(val freedMb: Long, val apps: Int, val cacheMb: Long)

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
            for (ai in c.packageManager.getInstalledApplications(0)) {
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

class CleanReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == Intent.ACTION_MY_PACKAGE_REPLACED) { Cleaner.schedule(c); return }
        val done = goAsync()
        Thread { try { Cleaner.run(c.applicationContext) } finally { done.finish() } }.start()
    }
}
