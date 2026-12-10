package com.raja.lite

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Handler
import android.os.Looper
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/** Home button back to RAJA OS Lite, and the hands that press «إيقاف إجباري» in the TV's own settings. */
class LiteService : AccessibilityService() {
    private var downAt = 0L

    override fun onServiceConnected() { instance = this; heavy(Stopper.running || CacheSweep.running) }

    /** The heavy window and view reading is on only while the stopping or cleaning hands are working. */
    fun heavy(on: Boolean) {
        Handler(Looper.getMainLooper()).post {
            try {
                val i = serviceInfo ?: return@post
                i.flags = AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS or
                    (if (on) AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS else 0)
                serviceInfo = i
            } catch (_: Exception) {}
        }
    }
    override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME || Stopper.running || CacheSweep.running) return false
        if (event.action == KeyEvent.ACTION_DOWN) { if (event.repeatCount == 0) downAt = event.eventTime; return true }
        if (event.action == KeyEvent.ACTION_UP) {
            val long = event.eventTime - downAt > 600
            val i = if (long) Intent(Settings.ACTION_SETTINGS) else Intent(this, MainActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            try { startActivity(i) } catch (_: Exception) {}
        }
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    companion object {
        @Volatile var instance: LiteService? = null
        fun isEnabled(c: Context): Boolean {
            val on = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            return on.split(':').any { it.startsWith(c.packageName + "/") }
        }
    }
}

/**
 * Stops the factory apps that run on their own and are of no use (TCL extras, ads, data collection, recommendations).
 * Android lets only the system stop other apps, so this does what a person would: app info → «إيقاف إجباري» → OK.
 * Never touched: the picture, sound, inputs (HDMI), remote, keyboard, network, Google Play, voice search, the system.
 */
object Stopper {
    @Volatile var running = false
        set(v) { field = v; LiteService.instance?.heavy(v || CacheSweep.running) }

    // never stop these, whatever their name says
    private val keep = listOf("input", "hdmi", "tvinput", "tv.settings", "settings", "systemui", "keyboard", "inputmethod", "ime",
        "bluetooth", "remote", "rcu", "audio", "sound", "picture", "display", "network", "wifi", "ethernet", "packageinstaller",
        "permissioncontroller", "provider", "gms", "gsf", "vending", "katniss", "assistant", "launcher", "setupwraith", "setupwizard",
        "tvsetup", "cast", "mediashell", "phonesky", "webview", "chrome", "youtube", "netflix", "update", "ota", "power", "time",
        "shell", "android.server", "frameworkpackagestubs", "com.raja")
    // useless or tracking by their name
    private val bad = listOf("ad", "ads", "advert", "adservice", "analytics", "analytic", "statistic", "statistics", "report", "reporter",
        "feedback", "bigdata", "datacollect", "collector", "tracker", "tracking", "logserver", "logcollect", "usercenter", "messagebox",
        "message", "notice", "weishi", "appmarket", "appstore", "store", "dashboard", "recommend", "recommendations", "tvrecommendations",
        "waterfall", "promo", "promotion", "advertise", "campaign", "survey", "usage", "diagnostic", "crashreport", "magicconnect",
        "screensaver", "dream", "dreamx", "gallery", "mediacenter", "ui_mediacenter", "tvweishi", "smartalexa", "clean", "tvmanager",
        "upgrade", "freeview", "channel", "tclchannel", "play.games", "playgames", "videos", "music", "movies", "books", "fitness")

    private fun words(pkg: String) = pkg.lowercase().split('.', '_', '-')
    private fun kept(pkg: String) = keep.any { k -> if (k.contains('.')) pkg.lowercase().contains(k) else k in words(pkg) || pkg.lowercase().contains(".$k") }

    class App(val pkg: String, val label: String, val suggested: Boolean)

    /** The factory (system) apps a person could stop, the suggested ones first. */
    fun candidates(c: Context): List<App> {
        val pm = c.packageManager
        val out = ArrayList<App>()
        for (ai in pm.getInstalledApplications(0)) {
            if (ai.flags and ApplicationInfo.FLAG_SYSTEM == 0 || ai.flags and ApplicationInfo.FLAG_PERSISTENT != 0) continue
            if (!ai.enabled || kept(ai.packageName) || ai.packageName in Warm.list(c)) continue
            val tcl = ai.packageName.startsWith("com.tcl.") || ai.packageName.startsWith("com.tcl")
            val sug = words(ai.packageName).any { it in bad } || tcl
            val launchable = pm.getLeanbackLaunchIntentForPackage(ai.packageName) != null || pm.getLaunchIntentForPackage(ai.packageName) != null
            if (!sug && !launchable && !tcl) continue
            out.add(App(ai.packageName, ai.loadLabel(pm).toString(), sug))
        }
        return out.sortedWith(compareByDescending<App> { it.suggested }.thenBy { it.label })
    }

    fun chosen(c: Context): Set<String> = Prefs.stopList(c) ?: candidates(c).filter { it.suggested }.map { it.pkg }.toSet().also { Prefs.setStopList(c, it) }

    fun ready(c: Context) = LiteService.isEnabled(c) && LiteService.instance != null

    private val forceWords = listOf("force stop", "إيقاف إجباري", "إيقاف اجباري", "فرض الإيقاف", "فرض الايقاف", "إيقاف قسري", "إيقاف بالقوة", "توقف إجباري", "فرض التوقف")
    private val okWords = setOf("ok", "حسنًا", "حسنا", "موافق", "تأكيد", "force stop", "إيقاف إجباري", "فرض الإيقاف", "نعم", "yes", "إيقاف")

    private fun walk(n: AccessibilityNodeInfo?, out: MutableList<AccessibilityNodeInfo>) {
        if (n == null) return
        out.add(n); for (i in 0 until n.childCount) walk(n.getChild(i), out)
    }
    private fun label(n: AccessibilityNodeInfo) = ((n.text ?: n.contentDescription)?.toString() ?: "").trim()

    /** Arabic written many ways (أ إ آ ا, ى ي, ة ه, marks): one plain form, lower case. */
    fun norm(t: String): String = t.lowercase().replace(Regex("[\u064B-\u0652\u0640]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه').replace(Regex("\\s+"), " ").trim()

    fun isForceStop(t: String): Boolean { val n = norm(t)
        return n.contains("force stop") || n.contains("force-stop") || (n.contains("ايقاف") || n.contains("توقف") || n.contains("ايقاف")) && (n.contains("اجباري") || n.contains("قسري") || n.contains("فرض") || n.contains("بالقوه")) }
    fun isOk(t: String): Boolean = norm(t) in setOf("ok", "حسنا", "موافق", "تاكيد", "نعم", "yes", "ايقاف", "force stop", "مسح", "محو", "clear", "delete", "حذف") || isForceStop(t)
    fun isDisable(t: String): Boolean = norm(t) in setOf("disable", "ايقاف", "تعطيل", "ايقاف التطبيق", "تعطيل التطبيق", "ايقاف التشغيل", "disable app")
    fun isEnable(t: String): Boolean = norm(t) in setOf("enable", "تفعيل", "تمكين", "تفعيل التطبيق", "تمكين التطبيق", "تشغيل")

    /** What was on the screen the last time a button wasn't found (shown to the user to fix the words). */
    @Volatile var lastSeen: String = ""

    internal fun clickable(n: AccessibilityNodeInfo): AccessibilityNodeInfo {
        var x: AccessibilityNodeInfo? = n
        while (x != null && !x.isClickable) x = x.parent
        return x ?: n
    }
    internal fun usable(n: AccessibilityNodeInfo) = n.isEnabled && clickable(n).isEnabled
    internal fun press(n: AccessibilityNodeInfo): Boolean = clickable(n).performAction(AccessibilityNodeInfo.ACTION_CLICK)

    /** Every window on screen (settings on Google TV opens as a side panel over another window). */
    internal fun nodes(svc: LiteService): List<AccessibilityNodeInfo> {
        val all = ArrayList<AccessibilityNodeInfo>()
        try { svc.windows?.forEach { w -> walk(w.root, all) } } catch (_: Exception) {}
        try { walk(svc.rootInActiveWindow, all) } catch (_: Exception) {}
        return all
    }
    internal fun find(svc: LiteService, ms: Long, test: (String) -> Boolean): AccessibilityNodeInfo? {
        val end = SystemClock.elapsedRealtime() + ms
        var seen: List<AccessibilityNodeInfo> = emptyList()
        while (SystemClock.elapsedRealtime() < end) {
            seen = nodes(svc)
            seen.firstOrNull { val t = label(it); t.isNotEmpty() && test(t) }?.let { return it }
            Thread.sleep(200)
        }
        lastSeen = seen.map { label(it) }.filter { it.isNotEmpty() && it.length < 40 }.distinct().take(14).joinToString(" · ")
        return null
    }

    /** Runs on a background thread and ends back home. Returns how many apps were stopped, or null if it can't run. */
    fun run(c: Context, list: Collection<String> = chosen(c)): Int? {
        val svc = LiteService.instance ?: return null
        if (running) return null
        running = true
        var n = 0
        try {
            val warm = Warm.keep(c)
            for (pkg in list.filter { it !in warm }) {
                try {
                    c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
                } catch (_: Exception) { continue }
                val btn = find(svc, 3000) { t -> isForceStop(t) } ?: continue
                if (!usable(btn)) continue          // already stopped
                if (!press(btn)) continue
                find(svc, 1800) { t -> isOk(t) }?.let { press(it) }
                n++
                android.util.Log.i("RajaLite", "stopped $pkg")
                Thread.sleep(300)
            }
        } finally {
            running = false
            Prefs.setLastStop(c, System.currentTimeMillis(), n)
            try { c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)) } catch (_: Exception) {}
        }
        android.util.Log.i("RajaLite", "stop done: $n")
        return n
    }

    // «Disable» (تعطيل) in app info: exact button names, never the force-stop one
    private val disableWords = setOf("disable", "إيقاف", "تعطيل", "إيقاف التطبيق", "تعطيل التطبيق", "ايقاف")
    private val enableWords = setOf("enable", "تفعيل", "تمكين", "تفعيل التطبيق", "تمكين التطبيق")
    private val confirmWords = okWords + setOf("disable app", "إيقاف التطبيق", "تعطيل التطبيق", "تعطيل")

    private fun isOn(c: Context, pkg: String) = try { c.packageManager.getApplicationInfo(pkg, 0).enabled } catch (_: Exception) { true }
    private fun openInfo(c: Context, pkg: String) = try {
        c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)); true
    } catch (_: Exception) { false }
    private fun home(c: Context) { try { c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)) } catch (_: Exception) {} }

    class Done(val disabled: Int, val stopped: Int)

    /** Turns the chosen factory apps off for good (until turned back on); where the TV offers no «disable», stops them. */
    fun disableAll(c: Context, list: Collection<String> = chosen(c)): Done? {
        val svc = LiteService.instance ?: return null
        if (running) return null
        running = true
        var off = 0; var stopped = 0
        val warm = Warm.keep(c)
        try {
            for (pkg in list.filter { it !in warm }) {
                if (!isOn(c, pkg) || !openInfo(c, pkg)) continue
                val btn = find(svc, 3000) { t -> isDisable(t) }
                if (btn != null && usable(btn) && press(btn)) {
                    find(svc, 2000) { t -> isOk(t) || isDisable(t) }?.let { press(it) }
                    Thread.sleep(900)
                    if (!isOn(c, pkg)) { off++; Prefs.addDisabled(c, pkg); android.util.Log.i("RajaLite", "disabled $pkg"); continue }
                }
                // no «disable» here: at least stop it now
                val fs = find(svc, 1500) { t -> isForceStop(t) }
                if (fs != null && usable(fs) && press(fs)) { find(svc, 1800) { t -> isOk(t) }?.let { press(it) }; stopped++ }
                Thread.sleep(300)
            }
        } finally { running = false; home(c) }
        return Done(off, stopped)
    }

    /** Turns back on every app RAJA OS Lite turned off. */
    fun restoreAll(c: Context): Int? {
        val svc = LiteService.instance ?: return null
        if (running) return null
        running = true
        var n = 0
        try {
            for (pkg in Prefs.disabled(c)) {
                if (isOn(c, pkg)) { Prefs.removeDisabled(c, pkg); continue }
                if (!openInfo(c, pkg)) continue
                val btn = find(svc, 3000) { t -> isEnable(t) } ?: continue
                if (press(btn)) { Thread.sleep(900); if (isOn(c, pkg)) { n++; Prefs.removeDisabled(c, pkg) } }
            }
        } finally { running = false; home(c) }
        return n
    }

    /** Every 30 minutes (and shortly after the TV starts), while nobody is using the TV. */
    fun schedule(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(c, 3, Intent(c, StopReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.cancel(pi)
        if (!Prefs.autoStop(c)) return
        am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 2 * 60_000L, 30 * 60_000L, pi)
    }
}

class StopReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == Intent.ACTION_MY_PACKAGE_REPLACED) { Stopper.schedule(c); AdBlockService.startIfOn(c); return }
        if (!Prefs.autoStop(c) || !Stopper.ready(c) || !MainActivity.homeIdle(3)) return
        val done = goAsync()
        Thread { try { Stopper.run(c.applicationContext) } finally { done.finish() } }.start()
    }
}
