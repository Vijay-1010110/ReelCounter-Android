package com.reelcounter.app.platform.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.reelcounter.app.ReelCounterApplication
import com.reelcounter.app.widget.ReelCounterWidgetProvider

/**
 * Ensures notification channels and the home-screen widget reinitialize cleanly
 * after device reboots or APK updates without waiting for manual app launch.
 */
class BootAndUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val app = context.applicationContext as? ReelCounterApplication
            app?.container?.alertManager?.ensureChannels()
            ReelCounterWidgetProvider.requestUpdate(context)
        }
    }
}
