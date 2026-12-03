package com.raja.sadu

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/** Sends the remote's Home button to RAJA OS. A long press opens the TV's settings. */
class HomeKeyService : AccessibilityService() {

    private var downAt = 0L

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME) return false
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.repeatCount == 0) downAt = event.eventTime
            return true
        }
        if (event.action == KeyEvent.ACTION_UP) {
            val long = event.eventTime - downAt > 600
            val i = if (long) Intent(Settings.ACTION_SETTINGS) else Intent(this, MainActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            try { startActivity(i) } catch (e: Exception) {}
        }
        return true
    }

    override fun onServiceConnected() { instance = this }
    override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    companion object {
        @Volatile var instance: HomeKeyService? = null
        fun isEnabled(c: Context): Boolean {
            val on = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            return on.split(':').any { it.startsWith(c.packageName + "/") }
        }
    }
}
