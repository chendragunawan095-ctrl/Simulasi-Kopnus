package com.example.domain

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Fires immediately after Android replaces this app with a newer APK version.
 * Removes the temporary APK stored in private cache so it cannot linger or be shared.
 */
class UpdatePackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            AppUpdateInstaller.cleanupDownloadedApks(context, markAsUpdated = true)
        }
    }
}
