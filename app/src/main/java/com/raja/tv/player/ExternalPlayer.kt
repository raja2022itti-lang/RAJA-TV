package com.raja.tv.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.raja.tv.data.Repo
import com.raja.tv.ui.S

/**
 * Playing in another app (RAJA Player, VLC, MX Player…), when chosen in the settings. The link goes to that
 * app as a normal "view this video" request; RAJA Player is used at once when it is installed, otherwise the
 * viewer picks one. RAJA TV's own channels (the schedule and the new titles) and downloaded files stay here.
 */
object ExternalPlayer {
    /** The link and title to give another app, or null when this one plays here. */
    fun linkOf(play: Play): Pair<String, String>? = when (play) {
        is LivePlay -> play.channels.getOrNull(play.index)?.takeIf { !it.url.startsWith("raja:") }?.let { it.url to it.name }
        is VodPlay -> play.items.getOrNull(play.index)?.takeIf { it.url.startsWith("http") }?.let { it.url to it.title }
    }

    /** True when another app took it. */
    fun open(context: Context, url: String, title: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(url), "video/*")
            putExtra("title", title)
            putExtra(Intent.EXTRA_TITLE, title)
            // MX Player and others: the same User-Agent the app plays with.
            putExtra("headers", arrayOf("User-Agent", Repo.USER_AGENT))
        }
        val apps = runCatching { context.packageManager.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
            .filter { it.activityInfo.packageName != context.packageName }
        if (apps.isEmpty()) {
            Toast.makeText(context, S.NoExternalPlayer.t, Toast.LENGTH_LONG).show()
            return false
        }
        val raja = apps.firstOrNull { it.loadLabel(context.packageManager).toString().contains("RAJA Player", true) }
        return runCatching {
            if (raja != null) context.startActivity(intent.setClassName(raja.activityInfo.packageName, raja.activityInfo.name))
            else if (apps.size == 1) context.startActivity(intent.setClassName(apps[0].activityInfo.packageName, apps[0].activityInfo.name))
            else context.startActivity(Intent.createChooser(intent, S.PickPlayer.t))
            true
        }.getOrElse {
            Toast.makeText(context, S.NoExternalPlayer.t, Toast.LENGTH_LONG).show()
            false
        }
    }
}
