package com.example.domain

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Automatically deletes the downloaded update APK immediately after the app update finishes installing.
 */
class UpdatePackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            AppUpdateInstaller.cleanupUpdateApks(context.applicationContext)
        }
    }
}
