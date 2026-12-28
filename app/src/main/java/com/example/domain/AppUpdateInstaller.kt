package com.example.domain

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

data class DownloadProgress(
    val downloadedBytes: Long,
    val totalBytes: Long
) {
    val percent: Int
        get() = if (totalBytes > 0L) {
            ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
        } else {
            -1
        }
}

sealed interface ApkDownloadResult {
    data class Success(val apkFile: File) : ApkDownloadResult
    data class Error(val message: String) : ApkDownloadResult
}

object AppUpdateInstaller {
    private const val UPDATES_DIR_NAME = "updates"
    private const val APK_FILE_NAME = "Kopnus-Credit-Assistant.apk"
    private const val TEMP_FILE_NAME = "Kopnus-Credit-Assistant.apk.part"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 6
    private const val MAX_APK_BYTES = 180L * 1024L * 1024L

    fun updatesDir(context: Context): File = File(context.cacheDir, UPDATES_DIR_NAME)

    fun apkFile(context: Context): File = File(updatesDir(context), APK_FILE_NAME)

    private fun resolveSafeFile(dir: File, fileName: String): File {
        val dirCanonical = dir.canonicalPath + File.separator
        val target = File(dir, fileName)
        if (!target.canonicalPath.startsWith(dirCanonical)) {
            throw SecurityException("Lokasi file tidak valid.")
        }
        return target
    }

    /**
     * Deletes any downloaded or partial APK files from the private updates cache directory.
     */
    fun cleanupUpdateApks(context: Context) {
        try {
            val dir = updatesDir(context)
            if (!dir.exists()) return
            dir.listFiles()?.forEach { child ->
                if (child.isFile) {
                    child.delete()
                }
            }
            if (dir.listFiles().isNullOrEmpty()) {
                dir.delete()
            }
        } catch (_: Exception) {
            // Best-effort cleanup; never crash app startup or broadcast receiver
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri()
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        expectedSha256: String = "",
        expectedSizeBytes: Long = 0L,
        expectedSigningSha256: String = "",
        onProgress: (DownloadProgress) -> Unit
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        if (!AppUpdateChecker.isAllowedHttpsUrl(downloadUrl)) {
            return@withContext ApkDownloadResult.Error("Alamat unduhan tidak valid.")
        }

        val dir = updatesDir(context)
        if (!dir.exists() && !dir.mkdirs()) {
            return@withContext ApkDownloadResult.Error("Gagal menyiapkan ruang penyimpanan sementara.")
        }

        cleanupUpdateApks(context)
        if (!dir.exists()) dir.mkdirs()

        val tempFile = resolveSafeFile(dir, TEMP_FILE_NAME)
        val finalFile = resolveSafeFile(dir, APK_FILE_NAME)

        try {
            var currentUrl = downloadUrl
            var redirects = 0
            var downloaded = false

            while (redirects <= MAX_REDIRECTS && !downloaded) {
                if (!AppUpdateChecker.isAllowedHttpsUrl(currentUrl)) {
                    throw SecurityException("Alamat pengalihan tidak diizinkan.")
                }

                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    useCaches = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                    setRequestProperty("Accept-Encoding", "identity")
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "KopnusCreditAssistant-Updater")
                }

                try {
                    val code = conn.responseCode
                    if (code in 300..399) {
                        val location = conn.getHeaderField("Location")?.trim().orEmpty()
                        if (location.isEmpty()) throw IllegalStateException("Redirect kosong.")
                        currentUrl = URI(currentUrl).resolve(location).toString()
                        redirects++
                        continue
                    }
                    if (code != HttpURLConnection.HTTP_OK) {
                        return@withContext ApkDownloadResult.Error(
                            if (code == 404) {
                                "File APK tidak ditemukan di rilis terbaru (HTTP 404)."
                            } else {
                                "Gagal mengunduh APK (HTTP $code)."
                            }
                        )
                    }

                    val contentLength = conn.contentLengthLong
                    if (contentLength > MAX_APK_BYTES) {
                        throw IllegalStateException("Ukuran APK melebihi batas aman.")
                    }

                    var totalRead = 0L
                    var lastEmitMs = 0L
                    conn.inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                totalRead += read
                                if (totalRead > MAX_APK_BYTES) {
                                    throw IllegalStateException("Ukuran APK melebihi batas aman.")
                                }
                                output.write(buffer, 0, read)
                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs >= 100L) {
                                    lastEmitMs = now
                                    onProgress(DownloadProgress(totalRead, contentLength))
                                }
                            }
                            output.flush()
                        }
                    }
                    onProgress(DownloadProgress(totalRead, if (contentLength > 0L) contentLength else totalRead))
                    downloaded = true
                } finally {
                    conn.disconnect()
                }
            }

            if (!downloaded || !isValidApkHeader(tempFile)) {
                tempFile.delete()
                return@withContext ApkDownloadResult.Error("File pembaruan tidak lengkap atau rusak.")
            }

            if (expectedSizeBytes > 0L && tempFile.length() != expectedSizeBytes) {
                tempFile.delete()
                return@withContext ApkDownloadResult.Error("Ukuran file APK tidak sesuai. Silakan unduh ulang.")
            }

            val cleanExpectedHash = expectedSha256.trim().uppercase()
            val fileSha256Verified = if (cleanExpectedHash.length == 64) {
                if (!verifyFileSha256(tempFile, cleanExpectedHash)) {
                    tempFile.delete()
                    return@withContext ApkDownloadResult.Error("Pemeriksaan keutuhan APK gagal. Silakan unduh ulang.")
                }
                true
            } else {
                false
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            val authCheck = AppIntegrityGuard.verifyUpdateApkAuthenticity(
                context = context,
                apkFile = finalFile,
                expectedManifestSigningSha256 = expectedSigningSha256,
                fileSha256Verified = fileSha256Verified
            )
            if (authCheck.isFailure) {
                finalFile.delete()
                return@withContext ApkDownloadResult.Error(
                    authCheck.exceptionOrNull()?.message ?: "Verifikasi tanda tangan APK gagal."
                )
            }

            ApkDownloadResult.Success(finalFile)
        } catch (ce: CancellationException) {
            tempFile.delete()
            throw ce
        } catch (_: Exception) {
            tempFile.delete()
            ApkDownloadResult.Error("Gagal mengunduh pembaruan. Silakan coba lagi.")
        }
    }

    private fun verifyFileSha256(file: File, expectedUpperHex: String): Boolean {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                }
            }
            val actualHex = digest.digest().joinToString("") { "%02X".format(it) }
            actualHex == expectedUpperHex
        } catch (_: Exception) {
            false
        }
    }

    private fun isValidApkHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return try {
            file.inputStream().use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() && // P
                    header[1] == 0x4B.toByte() && // K
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun launchInstaller(context: Context, apkFile: File): Result<Unit> {
        return try {
            val safeFile = resolveSafeFile(updatesDir(context), apkFile.name)
            if (!safeFile.exists()) {
                return Result.failure(IllegalStateException("File APK tidak ditemukan."))
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                safeFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Tidak dapat membuka pemasang APK di perangkat ini."))
        }
    }
}
