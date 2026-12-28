package com.example.domain

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class InstalledAppIdentity(
    val applicationId: String,
    val versionName: String,
    val versionCode: Int,
    val signingSha256: String
) {
    val signingSha256Short: String
        get() = if (signingSha256.length > 23) {
            "${signingSha256.take(11)}…${signingSha256.takeLast(11)}"
        } else {
            signingSha256
        }
}

data class RemoteAppVersion(
    val versionCode: Int,
    val versionName: String,
    val notes: String,
    val signingSha256: String = "",
    val downloadUrl: String = AppUpdateChecker.DEFAULT_APK_DOWNLOAD_URL,
    val releasePageUrl: String = AppUpdateChecker.DEFAULT_RELEASES_URL
)

sealed interface AppUpdateCheckState {
    data object Idle : AppUpdateCheckState
    data object Checking : AppUpdateCheckState
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : AppUpdateCheckState
    data class UpdateAvailable(val remote: RemoteAppVersion, val isSignatureMismatch: Boolean = false) : AppUpdateCheckState
    data class Error(val message: String) : AppUpdateCheckState
}

object AppUpdateChecker {
    const val ADMIN_WHATSAPP_NUMBER = "6285373185264"
    const val DEFAULT_RELEASES_URL =
        "https://github.com/chendragunawan095-ctrl/Simulasi-Kopnus/releases/latest"
    const val DEFAULT_APK_DOWNLOAD_URL =
        "https://github.com/chendragunawan095-ctrl/Simulasi-Kopnus/releases/latest/download/Kopnus-Credit-Assistant.apk"
    private const val VERSION_JSON_URL =
        "https://github.com/chendragunawan095-ctrl/Simulasi-Kopnus/releases/latest/download/version.json"
    private const val PREFS_NAME = "kopnus_update_prefs"
    private const val KEY_DISMISSED_VERSION = "dismissed_version_code"
    private const val KEY_LAST_CHECKED_AT = "last_checked_at"

    fun currentVersionLabel(): String =
        "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"

    fun getInstalledIdentity(context: Context): InstalledAppIdentity {
        val sha256 = readSigningCertSha256(context)
        return InstalledAppIdentity(
            applicationId = context.packageName,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            signingSha256 = sha256
        )
    }

    private fun readSigningCertSha256(context: Context): String {
        return try {
            val pm = context.packageManager
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val pkgInfo = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = pkgInfo.signingInfo
                if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners.firstOrNull()?.toByteArray()
                } else {
                    signingInfo?.signingCertificateHistory?.firstOrNull()?.toByteArray()
                }
            } else {
                @Suppress("DEPRECATION")
                val pkgInfo = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                @Suppress("DEPRECATION")
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) return "Tidak tersedia"
            val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
            digest.joinToString(":") { b -> "%02X".format(b) }
        } catch (_: Exception) {
            "Tidak tersedia"
        }
    }

    private fun normalizeFingerprint(raw: String): String =
        raw.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }

    fun isSigningKeyMismatch(localSha256: String, remoteSha256: String): Boolean {
        val normLocal = normalizeFingerprint(localSha256)
        val normRemote = normalizeFingerprint(remoteSha256)
        return normLocal.length == 64 && normRemote.length == 64 && normLocal != normRemote
    }

    suspend fun checkForUpdate(localSigningSha256: String = ""): AppUpdateCheckState =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$VERSION_JSON_URL?t=${System.currentTimeMillis()}")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "KopnusCreditAssistant/${BuildConfig.VERSION_NAME} (Android)")
                }

                val statusCode = connection.responseCode
                if (statusCode !in 200..299) {
                    return@withContext if (statusCode == 404) {
                        AppUpdateCheckState.Error(
                            "Info versi terbaru belum tersedia. Hubungi admin melalui WhatsApp untuk memastikan pembaruan."
                        )
                    } else {
                        AppUpdateCheckState.Error(
                            "Gagal memeriksa pembaruan (kode HTTP $statusCode). Coba lagi nanti."
                        )
                    }
                }

                val raw = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    val sb = StringBuilder()
                    val buf = CharArray(1024)
                    var total = 0
                    while (total < 16_384) {
                        val read = reader.read(buf)
                        if (read <= 0) break
                        sb.append(buf, 0, read)
                        total += read
                    }
                    sb.toString()
                }

                val json = JSONObject(raw.trim())
                val remoteCode = json.optInt("versionCode", 0)
                val remoteName = json.optString("versionName", "").trim()
                if (remoteCode <= 0 || remoteName.isEmpty()) {
                    return@withContext AppUpdateCheckState.Error(
                        "Format info versi pada server tidak valid."
                    )
                }

                val remoteSha = json.optString("signingSha256", "").trim()
                val rawDownloadUrl = json.optString("downloadUrl", "").trim()
                val rawReleasePageUrl = json.optString("releasePageUrl", "").trim()
                val safeDownloadUrl = if (rawDownloadUrl.startsWith("https://", ignoreCase = true)) {
                    rawDownloadUrl
                } else {
                    DEFAULT_APK_DOWNLOAD_URL
                }
                val safeReleasePageUrl = if (rawReleasePageUrl.startsWith("https://", ignoreCase = true)) {
                    rawReleasePageUrl
                } else {
                    DEFAULT_RELEASES_URL
                }
                val remote = RemoteAppVersion(
                    versionCode = remoteCode,
                    versionName = remoteName,
                    notes = json.optString(
                        "notes",
                        "Pembaruan tersedia di GitHub Releases. Unduh dan pasang langsung menimpa versi lama tanpa uninstall agar seluruh data tetap aman."
                    ),
                    signingSha256 = remoteSha,
                    downloadUrl = safeDownloadUrl,
                    releasePageUrl = safeReleasePageUrl
                )

                if (remote.versionCode > BuildConfig.VERSION_CODE) {
                    AppUpdateCheckState.UpdateAvailable(
                        remote = remote,
                        isSignatureMismatch = isSigningKeyMismatch(localSigningSha256, remote.signingSha256)
                    )
                } else {
                    AppUpdateCheckState.UpToDate(
                        currentVersionName = BuildConfig.VERSION_NAME,
                        currentVersionCode = BuildConfig.VERSION_CODE
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                AppUpdateCheckState.Error(
                    "Tidak dapat terhubung ke server pembaruan. Pastikan internet aktif lalu coba lagi."
                )
            } finally {
                connection?.disconnect()
            }
        }

    fun requestUpdateViaWhatsApp(
        context: Context,
        localIdentity: InstalledAppIdentity,
        remote: RemoteAppVersion,
        aoName: String
    ) {
        val message = buildString {
            appendLine("Halo Admin, saya ingin meminta file update terbaru aplikasi Kopnus Credit Assistant.")
            if (aoName.isNotBlank()) {
                appendLine("Nama AO: ${aoName.trim()}")
            }
            appendLine("Versi terpasang: v${localIdentity.versionName} (Build ${localIdentity.versionCode})")
            appendLine("Versi terbaru: v${remote.versionName} (Build ${remote.versionCode})")
            appendLine("ID Paket: ${localIdentity.applicationId}")
            append("Sidik Kunci: ${localIdentity.signingSha256Short}")
        }
        val uri = Uri.Builder()
            .scheme("https")
            .authority("wa.me")
            .appendPath(ADMIN_WHATSAPP_NUMBER)
            .appendQueryParameter("text", message)
            .build()
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "WhatsApp atau browser tidak ditemukan di perangkat ini.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun openUpdateDownload(context: Context, remote: RemoteAppVersion) {
        val targetUrl = when {
            remote.downloadUrl.startsWith("https://", ignoreCase = true) -> remote.downloadUrl
            remote.releasePageUrl.startsWith("https://", ignoreCase = true) -> remote.releasePageUrl
            else -> DEFAULT_RELEASES_URL
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "Browser tidak ditemukan untuk mengunduh pembaruan.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun getDismissedVersionCode(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_DISMISSED_VERSION, 0)

    fun dismissVersionCode(context: Context, versionCode: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_DISMISSED_VERSION, versionCode)
            .apply()
    }

    fun getLastCheckedAt(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_CHECKED_AT, 0L)

    fun markCheckedNow(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_CHECKED_AT, System.currentTimeMillis())
            .apply()
    }

    fun shouldShowAutoDialog(context: Context, remoteVersionCode: Int): Boolean =
        remoteVersionCode > BuildConfig.VERSION_CODE &&
            remoteVersionCode != getDismissedVersionCode(context)
}
