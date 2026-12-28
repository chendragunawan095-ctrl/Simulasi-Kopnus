package com.example.domain

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Fires immediately after Android replaces this app with a newer APK version.
 * Removes the temporary APK stored in private cache, flags the completion animation,
 * and attempts to reopen the updated app seamlessly.
 */
class UpdatePackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            AppUpdateInstaller.cleanupDownloadedApks(context, markAsUpdated = true)
            // Attempt automatic relaunch so the user lands directly on the "Pembaruan Selesai!" animation.
            // On Android 10+ ROMs that block background launches, the flag still shows it on next manual open.
            runCatching {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    )
                    context.startActivity(launchIntent)
                }
            }
        }
    }
}
