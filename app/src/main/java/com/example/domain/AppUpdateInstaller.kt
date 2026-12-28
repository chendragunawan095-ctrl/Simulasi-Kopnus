package com.example.domain

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.coroutineContext

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val progress: Float?,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkDownloadState
    data class ReadyToInstall(
        val remote: RemoteAppVersion,
        val apkFile: File,
        val sizeBytes: Long
    ) : ApkDownloadState
    data class Failed(val message: String) : ApkDownloadState
}

sealed interface InstallProgressEvent {
    data object Idle : InstallProgressEvent
    data object PreparingSession : InstallProgressEvent
    data object AwaitingConfirmation : InstallProgressEvent
    data object Success : InstallProgressEvent
    data object Cancelled : InstallProgressEvent
    data class Failed(val message: String) : InstallProgressEvent
}

object AppUpdateInstaller {
    const val ACTION_INSTALL_STATUS = "com.example.action.UPDATE_INSTALL_STATUS"
    private const val UPDATES_DIR = "updates"
    private const val PREFS_NAME = "kopnus_update_prefs"
    private const val KEY_PENDING_VERSION_CODE = "pending_apk_version_code"
    private const val KEY_SHOW_CLEANED_NOTICE = "show_apk_cleaned_notice"
    private const val MIN_VALID_APK_BYTES = 100_000L
    private const val MAX_REDIRECTS = 5
    private const val STALE_APK_AGE_MS = 30 * 60 * 1000L
    private const val STATUS_PENDING_INTENT_REQUEST_CODE = 9401

    private val _installEvents = MutableStateFlow<InstallProgressEvent>(InstallProgressEvent.Idle)
    val installEvents: StateFlow<InstallProgressEvent> = _installEvents.asStateFlow()

    fun onInstallAwaitingUserAction() {
        _installEvents.value = InstallProgressEvent.AwaitingConfirmation
    }

    fun onInstallSuccess() {
        _installEvents.value = InstallProgressEvent.Success
    }

    fun onInstallCancelled() {
        _installEvents.value = InstallProgressEvent.Cancelled
    }

    fun onInstallFailed(message: String) {
        _installEvents.value = InstallProgressEvent.Failed(message)
    }

    fun resetInstallEvent() {
        _installEvents.value = InstallProgressEvent.Idle
    }

    private fun getUpdatesDir(context: Context): File =
        File(context.cacheDir, UPDATES_DIR).apply { if (!exists()) mkdirs() }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun formatMegabytes(bytes: Long): String {
        val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb).replace('.', ',')
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    /**
     * Downloads the APK strictly into the app's private internal cache folder
     * so it is invisible to File Manager and other apps, then marks it for
     * automatic deletion as soon as the update finishes.
     */
    suspend fun downloadApkInApp(
        context: Context,
        remote: RemoteAppVersion,
        onProgress: (ApkDownloadState.Downloading) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val dir = getUpdatesDir(context)
        dir.listFiles()?.forEach { file -> runCatching { file.delete() } }

        val targetUrlStr = remote.downloadUrl.takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: return@withContext Result.failure(
                IllegalArgumentException("Tautan unduhan pembaruan tidak valid.")
            )

        val partFile = File(dir, "kopnus_update_${remote.versionCode}.part")
        val finalFile = File(dir, "kopnus_update_${remote.versionCode}.apk")
        var connection: HttpURLConnection? = null

        try {
            var currentUrl = targetUrlStr
            var redirects = 0
            while (true) {
                coroutineContext.ensureActive()
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "KopnusCreditAssistant/${BuildConfig.VERSION_NAME} (Android)")
                }
                connection = conn
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    conn.disconnect()
                    connection = null
                    if (redirects >= MAX_REDIRECTS || location.isEmpty()) {
                        return@withContext Result.failure(
                            IllegalStateException("Terlalu banyak pengalihan saat mengunduh pembaruan.")
                        )
                    }
                    val nextUrl = URL(URL(currentUrl), location).toString()
                    if (!nextUrl.startsWith("https://", ignoreCase = true)) {
                        return@withContext Result.failure(
                            SecurityException("Pengalihan unduhan bukan HTTPS ditolak demi keamanan.")
                        )
                    }
                    currentUrl = nextUrl
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (code == 404) {
                                "File pembaruan belum tersedia saat ini. Coba lagi nanti atau hubungi admin."
                            } else {
                                "Gagal mengunduh pembaruan (kode HTTP $code)."
                            }
                        )
                    )
                }
                break
            }

            val conn = connection
                ?: return@withContext Result.failure(IllegalStateException("Koneksi unduhan terputus."))
            val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                conn.contentLengthLong.coerceAtLeast(-1L)
            } else {
                conn.contentLength.toLong().coerceAtLeast(-1L)
            }

            var downloaded = 0L
            var lastEmitMs = 0L
            val initialProgress = if (totalBytes > 0L) 0f else null
            withContext(Dispatchers.Main) {
                onProgress(ApkDownloadState.Downloading(initialProgress, 0L, totalBytes))
            }

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= 100L) {
                            lastEmitMs = now
                            val pct = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                null
                            }
                            withContext(Dispatchers.Main) {
                                onProgress(ApkDownloadState.Downloading(pct, downloaded, totalBytes))
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded < MIN_VALID_APK_BYTES || !isValidZipHeader(partFile)) {
                partFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("File yang diunduh bukan paket aplikasi yang valid.")
                )
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            prefs(context).edit()
                .putInt(KEY_PENDING_VERSION_CODE, remote.versionCode)
                .apply()

            withContext(Dispatchers.Main) {
                onProgress(ApkDownloadState.Downloading(1f, downloaded, downloaded))
            }
            Result.success(finalFile)
        } catch (e: CancellationException) {
            runCatching { partFile.delete() }
            runCatching { finalFile.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            runCatching { finalFile.delete() }
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Gagal mengunduh pembaruan. Pastikan koneksi internet stabil."
            Result.failure(IllegalStateException(msg))
        } finally {
            connection?.disconnect()
        }
    }

    private fun isValidZipHeader(file: File): Boolean {
        return try {
            FileInputStream(file).use { fis ->
                val b0 = fis.read()
                val b1 = fis.read()
                b0 == 0x50 && b1 == 0x4B // 'P', 'K'
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Installs using Android's modern PackageInstaller Session API so the confirmation sheet
     * looks cleaner (no raw .apk filename) and status callbacks drive our animated update UI.
     * Falls back automatically to legacy FileProvider viewer if session creation fails on an OEM ROM.
     */
    suspend fun launchSessionInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) {
            _installEvents.value = InstallProgressEvent.Failed("File pembaruan sementara tidak ditemukan. Silakan unduh ulang.")
            return false
        }
        _installEvents.value = InstallProgressEvent.PreparingSession
        return withContext(Dispatchers.IO) {
            var session: PackageInstaller.Session? = null
            var sessionId = -1
            try {
                val appContext = context.applicationContext
                val packageInstaller = appContext.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(appContext.packageName)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                    }
                    setSize(apkFile.length())
                }

                sessionId = packageInstaller.createSession(params)
                session = packageInstaller.openSession(sessionId)

                FileInputStream(apkFile).use { input ->
                    session.openWrite("kopnus_update", 0, apkFile.length()).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                        }
                        session.fsync(output)
                    }
                }

                val callbackIntent = Intent(appContext, UpdateInstallStatusReceiver::class.java).apply {
                    action = ACTION_INSTALL_STATUS
                }
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    STATUS_PENDING_INTENT_REQUEST_CODE,
                    callbackIntent,
                    flags
                )
                session.commit(pendingIntent.intentSender)
                session.close()
                session = null
                true
            } catch (e: CancellationException) {
                if (sessionId >= 0) {
                    runCatching { context.applicationContext.packageManager.packageInstaller.abandonSession(sessionId) }
                }
                _installEvents.value = InstallProgressEvent.Idle
                throw e
            } catch (_: Exception) {
                runCatching { session?.close() }
                if (sessionId >= 0) {
                    runCatching { context.applicationContext.packageManager.packageInstaller.abandonSession(sessionId) }
                }
                // Seamless fallback to FileProvider APK viewer on restrictive ROMs
                withContext(Dispatchers.Main) {
                    val ok = launchApkInstaller(context, apkFile)
                    if (!ok) {
                        _installEvents.value = InstallProgressEvent.Failed("Gagal membuka pemasang pembaruan.")
                    } else {
                        _installEvents.value = InstallProgressEvent.AwaitingConfirmation
                    }
                    ok
                }
            }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) {
            Toast.makeText(context, "File pembaruan sementara tidak ditemukan. Silakan unduh ulang.", Toast.LENGTH_SHORT).show()
            return false
        }
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Pemasang paket Android tidak ditemukan di perangkat ini.", Toast.LENGTH_SHORT).show()
            false
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal membuka pemasang. Coba izinkan sumber tidak dikenal.", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun cleanupDownloadedApks(context: Context, markAsUpdated: Boolean = false): Int {
        val dir = File(context.cacheDir, UPDATES_DIR)
        var deleted = 0
        if (dir.exists()) {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && runCatching { file.delete() }.getOrDefault(false)) {
                    deleted++
                }
            }
        }
        val editor = prefs(context).edit().remove(KEY_PENDING_VERSION_CODE)
        if (markAsUpdated && deleted > 0) {
            editor.putBoolean(KEY_SHOW_CLEANED_NOTICE, true)
        } else if (markAsUpdated) {
            // Even if directory was already empty (e.g. second cleanup call), keep flag if previously marked
            // only when pendingCode matched. Don't overwrite existing true value.
        }
        editor.apply()
        return deleted
    }

    /**
     * Belt-and-suspenders cleanup executed on app launch in case a vendor ROM
     * delayed or skipped MY_PACKAGE_REPLACED, or if the user abandoned an update.
     */
    fun cleanupCompletedOrStaleApks(context: Context): Int {
        val dir = File(context.cacheDir, UPDATES_DIR)
        val pendingCode = prefs(context).getInt(KEY_PENDING_VERSION_CODE, 0)
        if (pendingCode in 1..BuildConfig.VERSION_CODE) {
            val count = cleanupDownloadedApks(context, markAsUpdated = true)
            prefs(context).edit().putBoolean(KEY_SHOW_CLEANED_NOTICE, true).apply()
            return count
        }
        if (!dir.exists()) return 0

        val now = System.currentTimeMillis()
        var deleted = 0
        dir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            val isPart = file.name.endsWith(".part", ignoreCase = true)
            val isStale = now - file.lastModified() > STALE_APK_AGE_MS
            if (isPart || isStale) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    deleted++
                }
            }
        }
        val hasAnyApk = dir.listFiles()?.any { it.isFile && it.name.endsWith(".apk", ignoreCase = true) } == true
        if (!hasAnyApk && pendingCode > 0) {
            prefs(context).edit().remove(KEY_PENDING_VERSION_CODE).apply()
        }
        return deleted
    }

    fun consumeCleanedNotice(context: Context): Boolean {
        val p = prefs(context)
        val shouldShow = p.getBoolean(KEY_SHOW_CLEANED_NOTICE, false)
        if (shouldShow) {
            p.edit().putBoolean(KEY_SHOW_CLEANED_NOTICE, false).apply()
        }
        return shouldShow
    }
}
