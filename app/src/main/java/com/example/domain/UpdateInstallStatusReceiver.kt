package com.example.domain

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build

/**
 * Receives real-time status callbacks from Android's PackageInstaller session API
 * so the UI can animate preparation, user confirmation, cancellation, and errors cleanly.
 */
class UpdateInstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != AppUpdateInstaller.ACTION_INSTALL_STATUS) return

        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    AppUpdateInstaller.onInstallAwaitingUserAction()
                    runCatching { context.startActivity(confirmIntent) }
                        .onFailure {
                            AppUpdateInstaller.onInstallFailed("Tidak dapat membuka layar konfirmasi pembaruan.")
                        }
                } else {
                    AppUpdateInstaller.onInstallFailed("Konfirmasi pembaruan tidak tersedia di perangkat ini.")
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                AppUpdateInstaller.cleanupDownloadedApks(context, markAsUpdated = true)
                AppUpdateInstaller.onInstallSuccess()
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                AppUpdateInstaller.onInstallCancelled()
            }
            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                AppUpdateInstaller.onInstallFailed(
                    "Tanda tangan pembaruan berbeda dengan aplikasi terpasang. Cadangkan data terlebih dahulu."
                )
            }
            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                AppUpdateInstaller.onInstallFailed("Ruang penyimpanan HP tidak cukup untuk memasang pembaruan.")
            }
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                AppUpdateInstaller.onInstallFailed("Paket pembaruan tidak kompatibel dengan perangkat ini.")
            }
            else -> {
                val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)?.takeIf { it.isNotBlank() }
                AppUpdateInstaller.onInstallFailed(
                    detail ?: "Pemasangan pembaruan gagal. Coba ulangi beberapa saat lagi."
                )
            }
        }
    }
}
