package com.raja.sadu

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast

/**
 * Downloads the newest RAJA OS Sadu and installs it over itself with Android's own installer session.
 * Besides updating, this lifts the "restricted setting" lock Android puts on apps installed from a downloaded
 * file (Downloader), which stops the Home-button service from being switched on.
 */
object SelfUpdate {
    private const val APK = "https://github.com/raja2022itti-lang/-Download/releases/download/raja-os-sadu/RAJA-OS-Sadu.apk"

    fun start(a: Activity) {
        if (Build.VERSION.SDK_INT >= 26 && !a.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(a, "فعّل «السماح من هذا المصدر» لـ RAJA OS السدو، ثم ارجع واضغط الزر مرة ثانية", Toast.LENGTH_LONG).show()
            try {
                a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.packageName)))
            } catch (e: Exception) {
                try { a.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) } catch (e2: Exception) {}
            }
            return
        }
        Toast.makeText(a, "جارٍ تحميل RAJA OS السدو…", Toast.LENGTH_LONG).show()
        val app = a.applicationContext
        io.execute {
            val bytes = httpGet(APK, 60000)
            if (bytes == null) {
                uiHandler.post { Toast.makeText(app, "تعذّر التحميل. تأكد من الإنترنت وجرب مرة ثانية", Toast.LENGTH_LONG).show() }
                return@execute
            }
            try {
                val pi = app.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                params.setAppPackageName(app.packageName)
                val id = pi.createSession(params)
                pi.openSession(id).use { s ->
                    s.openWrite("raja-os-sadu.apk", 0, bytes.size.toLong()).use { out ->
                        out.write(bytes)
                        s.fsync(out)
                    }
                    val flags = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    else PendingIntent.FLAG_UPDATE_CURRENT
                    val done = PendingIntent.getBroadcast(app, id, Intent(app, InstallReceiver::class.java), flags)
                    s.commit(done.intentSender)
                }
            } catch (e: Exception) {
                uiHandler.post { Toast.makeText(app, "تعذّر التثبيت: " + (e.message ?: ""), Toast.LENGTH_LONG).show() }
            }
        }
    }
}

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try { c.startActivity(confirm) } catch (e: Exception) {}
            }
            PackageInstaller.STATUS_SUCCESS -> {}
            else -> Toast.makeText(c, "تعذّر التثبيت: " + (i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: ""), Toast.LENGTH_LONG).show()
        }
    }
}
