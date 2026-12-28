package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val notes: String = ""
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersionName: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateChecker {
    private const val REPO_OWNER = "chendragunawan095-ctrl"
    private const val REPO_NAME = "Simulasikopnus"
    private const val VERSION_JSON_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest/download/version.json"
    private const val FALLBACK_APK_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest/download/Kopnus-Credit-Assistant.apk"

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val MAX_JSON_BYTES = 64 * 1024
    private const val MAX_REDIRECTS = 5

    val ALLOWED_HOSTS: Set<String> = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "raw.githubusercontent.com"
    )

    fun isAllowedHttpsUrl(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            val portValid = uri.port == -1 || uri.port == 443
            scheme == "https" && uri.userInfo == null && portValid && ALLOWED_HOSTS.contains(host)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun checkForUpdate(
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val body = fetchTrustedHttpsText(VERSION_JSON_URL)
            val json = JSONObject(body)
            val latestCode = json.optInt("versionCode", 0)
            val latestName = json.optString("versionName", "").trim().ifBlank { "Terbaru" }
            val rawDownloadUrl = json.optString("downloadUrl", "").trim().ifBlank { FALLBACK_APK_URL }
            val notes = json.optString("notes", "").trim()

            if (latestCode <= 0 || !isAllowedHttpsUrl(rawDownloadUrl)) {
                return@withContext UpdateCheckResult.Error("Informasi pembaruan tidak valid.")
            }

            if (latestCode > currentVersionCode) {
                UpdateCheckResult.UpdateAvailable(
                    AppUpdateInfo(
                        versionCode = latestCode,
                        versionName = latestName,
                        downloadUrl = rawDownloadUrl,
                        notes = notes
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersionName)
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Gagal memeriksa pembaruan. Pastikan koneksi internet aktif.")
        }
    }

    private fun fetchTrustedHttpsText(startUrl: String): String {
        var currentUrl = startUrl
        var redirects = 0

        while (redirects <= MAX_REDIRECTS) {
            if (!isAllowedHttpsUrl(currentUrl)) {
                throw SecurityException("Alamat pembaruan tidak diizinkan.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                useCaches = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "KopnusCreditAssistant-Updater")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    if (location.isEmpty()) throw IllegalStateException("Redirect tanpa lokasi.")
                    val resolved = URI(currentUrl).resolve(location).toString()
                    currentUrl = resolved
                    redirects++
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    throw IllegalStateException("HTTP $code")
                }
                conn.inputStream.use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(4096)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > MAX_JSON_BYTES) {
                            throw IllegalStateException("Ukuran data pembaruan terlalu besar.")
                        }
                        out.write(buffer, 0, read)
                    }
                    return out.toString(Charsets.UTF_8.name())
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Terlalu banyak pengalihan alamat.")
    }
}
