package com.raja.lite

import android.content.Context
import android.content.Intent

/**
 * Apps that stay ready ("warm"): cleaning and stopping never touch them, so they open in about a second instead of
 * starting from nothing. Either the apps the user picks (any number), or only the last app they opened.
 */
object Warm {
    private val defaults = listOf("com.google.android.youtube.tv", "com.google.android.youtube", "com.netflix.ninja",
        "com.netflix.mediaclient", "net.mbc.shahidTV", "net.mbc.shahid", "com.raja.tv")
    private fun p(c: Context) = c.getSharedPreferences("warm", Context.MODE_PRIVATE)

    /** 0 = the apps I pick, 1 = only the last app I opened. */
    fun mode(c: Context) = p(c).getInt("mode", 0)
    fun setMode(c: Context, m: Int) = p(c).edit().putInt("mode", m).apply()
    fun list(c: Context): Set<String> = p(c).getString("list", null)?.split(',')?.filter { it.isNotEmpty() }?.toSet()
        ?: defaults.filter { installed(c, it) }.toSet()
    fun setList(c: Context, s: Set<String>) = p(c).edit().putString("list", s.joinToString(",")).apply()
    fun toggle(c: Context, pkg: String): Boolean {
        val s = list(c).toMutableSet(); val on = if (s.remove(pkg)) false else { s.add(pkg); true }
        setList(c, s); return on
    }
    fun last(c: Context): String? = p(c).getString("last", null)
    fun setLast(c: Context, pkg: String) = p(c).edit().putString("last", pkg).apply()

    /** What cleaning and stopping must leave alone right now. */
    fun keep(c: Context): Set<String> = if (mode(c) == 1) setOfNotNull(last(c)) else list(c)

    private fun installed(c: Context, pkg: String) = try { c.packageManager.getApplicationInfo(pkg, 0); true } catch (_: Exception) { false }

    /** The apps a person opens (TV and phone launchers), A–Z: package and name. */
    fun apps(c: Context): List<Pair<String, String>> {
        val pm = c.packageManager; val seen = HashSet<String>(); val out = ArrayList<Pair<String, String>>()
        for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER))
            for (ri in pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                val pkg = ri.activityInfo.packageName
                if (pkg == c.packageName || !seen.add(pkg)) continue
                out.add(pkg to ri.loadLabel(pm).toString())
            }
        return out.sortedBy { it.second }
    }
}
