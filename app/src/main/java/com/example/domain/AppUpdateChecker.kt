package com.example.domain

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class RemoteAppVersion(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val notes: String
)

sealed interface AppUpdateCheckState {
    data object Idle : AppUpdateCheckState
    data object Checking : AppUpdateCheckState
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : AppUpdateCheckState
    data class UpdateAvailable(val remote: RemoteAppVersion) : AppUpdateCheckState
    data class Error(val message: String) : AppUpdateCheckState
}

object AppUpdateChecker {
    const val RELEASES_PAGE_URL =
        "https://github.com/chendragunawan095-ctrl/Simulasi-Kopnus/releases/latest"
    const val DIRECT_APK_URL =
        "https://github.com/chendragunawan095-ctrl/Simulasi-Kopnus/releases/latest/download/Kopnus-Credit-Assistant.apk"
    private const val VERSION_JSON_URL =
        "https://github.com/chendragunawan095-ctrl/Simulasi-Kopnus/releases/latest/download/version.json"

    fun currentVersionLabel(): String =
        "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"

    suspend fun checkForUpdate(): AppUpdateCheckState = withContext(Dispatchers.IO) {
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
            }

            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                return@withContext if (statusCode == 404) {
                    AppUpdateCheckState.Error(
                        "Info versi rilis terbaru belum tersedia. Buka halaman rilis GitHub untuk cek APK terbaru."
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

            val remote = RemoteAppVersion(
                versionCode = remoteCode,
                versionName = remoteName,
                downloadUrl = json.optString("downloadUrl", DIRECT_APK_URL)
                    .takeIf { it.startsWith("https://") } ?: DIRECT_APK_URL,
                releasePageUrl = json.optString("releasePageUrl", RELEASES_PAGE_URL)
                    .takeIf { it.startsWith("https://") } ?: RELEASES_PAGE_URL,
                notes = json.optString(
                    "notes",
                    "Update langsung menimpa versi lama tanpa menghapus aplikasi sehingga seluruh data tetap aman."
                )
            )

            if (remote.versionCode > BuildConfig.VERSION_CODE) {
                AppUpdateCheckState.UpdateAvailable(remote)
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

    fun openExternalUrl(context: Context, url: String) {
        val safeUrl = if (url.startsWith("https://")) url else RELEASES_PAGE_URL
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "Browser tidak ditemukan untuk membuka tautan pembaruan.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
