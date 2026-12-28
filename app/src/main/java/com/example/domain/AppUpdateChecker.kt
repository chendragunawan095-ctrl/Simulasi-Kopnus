package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val notes: String = "",
    val changelog: List<String> = emptyList(),
    val apkSha256: String = "",
    val apkSizeBytes: Long = 0L,
    val signingSha256: String = ""
) {
    fun displayChangelog(): List<String> {
        if (changelog.isNotEmpty()) return changelog
        return notes
            .lineSequence()
            .map { it.trim().removePrefix("•").removePrefix("-").removePrefix("*").trim() }
            .filter { it.isNotBlank() }
            .toList()
    }
}

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersionName: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

private class HttpStatusException(val statusCode: Int, val url: String) :
    Exception("HTTP $statusCode")

object AppUpdateChecker {
    private const val REPO_OWNER = "chendragunawan095-ctrl"
    private const val REPO_NAME = "Simulasi-Kopnus"

    private const val VERSION_JSON_LATEST_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest/download/version.json"
    private const val VERSION_JSON_TAG_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/latest/version.json"
    private const val RELEASE_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val RELEASES_LATEST_PAGE_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val FALLBACK_APK_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest/download/Kopnus-Credit-Assistant.apk"

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val MAX_JSON_BYTES = 256 * 1024
    private const val MAX_REDIRECTS = 6

    private val EXACT_ALLOWED_HOSTS: Set<String> = setOf(
        "github.com",
        "api.github.com"
    )

    private val VERSION_FROM_TITLE_REGEX = Regex("""v?(\d+\.\d+\.(\d+))""")

    /**
     * Allows only HTTPS URLs (no embedded credentials, standard port 443) hosted on
     * official GitHub domains and GitHub's release CDN subdomains (*.githubusercontent.com).
     */
    fun isAllowedHttpsUrl(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            val portValid = uri.port == -1 || uri.port == 443
            val hostAllowed = EXACT_ALLOWED_HOSTS.contains(host) ||
                host == "githubusercontent.com" ||
                host.endsWith(".githubusercontent.com")
            scheme == "https" && uri.userInfo == null && portValid && hostAllowed
        } catch (_: Exception) {
            false
        }
    }

    suspend fun checkForUpdate(
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var lastError: Exception? = null

        // 1. Try direct version.json endpoints (latest redirect + explicit "latest" tag)
        for (url in listOf(VERSION_JSON_LATEST_URL, VERSION_JSON_TAG_URL)) {
            try {
                val body = fetchTrustedHttpsText(url)
                return@withContext parseVersionJson(body, currentVersionCode, currentVersionName)
            } catch (e: Exception) {
                lastError = e
                // If network itself is completely down, stop immediately instead of retrying
                if (e is UnknownHostException || e is ConnectException) break
            }
        }

        // 2. Fallback: GitHub Releases REST API (handles renamed/missing redirect aliases)
        if (lastError !is UnknownHostException && lastError !is ConnectException) {
            try {
                val apiBody = fetchTrustedHttpsText(RELEASE_API_URL, isGitHubApi = true)
                val apiResult = parseGitHubApiRelease(apiBody, currentVersionCode, currentVersionName)
                if (apiResult != null) return@withContext apiResult
            } catch (e: Exception) {
                lastError = e
            }
        }

        UpdateCheckResult.Error(formatFriendlyError(lastError))
    }

    private fun parseVersionJson(
        body: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult {
        val json = JSONObject(body)
        val latestCode = json.optInt("versionCode", 0)
        val latestName = json.optString("versionName", "").trim().ifBlank { "Terbaru" }
        val rawDownloadUrl = json.optString("downloadUrl", "").trim().ifBlank { FALLBACK_APK_URL }
        val notes = json.optString("notes", "").trim()
        val changelogArr = json.optJSONArray("changelog")
        val changelog = buildList {
            if (changelogArr != null) {
                for (i in 0 until changelogArr.length()) {
                    val item = changelogArr.optString(i, "").trim()
                    if (item.isNotBlank()) add(item)
                }
            }
            if (isEmpty() && notes.isNotBlank()) {
                notes.lineSequence()
                    .map { it.trim().removePrefix("•").removePrefix("-").removePrefix("*").trim() }
                    .filter { it.isNotBlank() }
                    .forEach(::add)
            }
        }
        val apkSha256 = json.optString("apkSha256", "").trim().uppercase()
        val apkSizeBytes = json.optLong("apkSizeBytes", 0L).coerceAtLeast(0L)
        val signingSha256 = json.optString("signingSha256", "").replace(":", "").trim().uppercase()

        if (latestCode <= 0 || !isAllowedHttpsUrl(rawDownloadUrl)) {
            return UpdateCheckResult.Error("Informasi pembaruan tidak valid.")
        }

        return if (latestCode > currentVersionCode) {
            UpdateCheckResult.UpdateAvailable(
                AppUpdateInfo(
                    versionCode = latestCode,
                    versionName = latestName,
                    downloadUrl = rawDownloadUrl,
                    notes = notes,
                    changelog = changelog,
                    apkSha256 = apkSha256,
                    apkSizeBytes = apkSizeBytes,
                    signingSha256 = signingSha256
                )
            )
        } else {
            UpdateCheckResult.UpToDate(currentVersionName)
        }
    }

    private fun parseGitHubApiRelease(
        apiBody: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult? {
        val release = JSONObject(apiBody)
        val assets = release.optJSONArray("assets") ?: return null

        var versionJsonUrl: String? = null
        var apkUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "").trim()
            val url = asset.optString("browser_download_url", "").trim()
            if (!isAllowedHttpsUrl(url)) continue
            if (name.equals("version.json", ignoreCase = true)) {
                versionJsonUrl = url
            } else if (name.endsWith(".apk", ignoreCase = true)) {
                apkUrl = url
            }
        }

        if (!versionJsonUrl.isNullOrBlank()) {
            val body = fetchTrustedHttpsText(versionJsonUrl)
            return parseVersionJson(body, currentVersionCode, currentVersionName)
        }

        if (!apkUrl.isNullOrBlank()) {
            val title = release.optString("name", "").trim()
            val match = VERSION_FROM_TITLE_REGEX.find(title) ?: return null
            val verName = match.groupValues[1]
            val runNum = match.groupValues[2].toIntOrNull() ?: return null
            val derivedCode = 100 + runNum
            return if (derivedCode > currentVersionCode) {
                val releaseBody = release.optString("body", "").trim()
                val parsedChangelog = releaseBody
                    .lineSequence()
                    .map { it.trim().removePrefix("•").removePrefix("-").removePrefix("*").trim() }
                    .filter { it.isNotBlank() && !it.startsWith("#") }
                    .toList()
                UpdateCheckResult.UpdateAvailable(
                    AppUpdateInfo(
                        versionCode = derivedCode,
                        versionName = verName,
                        downloadUrl = apkUrl,
                        notes = releaseBody,
                        changelog = parsedChangelog
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersionName)
            }
        }

        return null
    }

    private fun formatFriendlyError(error: Exception?): String {
        return when (error) {
            is HttpStatusException -> when (error.statusCode) {
                404 -> "Rilis belum ditemukan (HTTP 404). Pastikan repositori GitHub bersifat Public dan rilis terbaru sudah terbit."
                401, 403 -> "Akses ditolak atau dibatasi sementara (HTTP ${error.statusCode}). Pastikan repositori bersifat Public lalu coba lagi."
                429 -> "Terlalu banyak permintaan ke server (HTTP 429). Coba lagi beberapa menit lagi."
                in 500..599 -> "Server pembaruan sedang gangguan (HTTP ${error.statusCode}). Coba lagi nanti."
                else -> "Server mengembalikan kode HTTP ${error.statusCode}."
            }
            is UnknownHostException, is ConnectException ->
                "Tidak dapat terhubung ke server. Pastikan koneksi internet aktif."
            is SocketTimeoutException ->
                "Waktu pemeriksaan habis (timeout). Periksa kestabilan internet lalu coba lagi."
            is SSLException ->
                "Koneksi aman (SSL) gagal. Pastikan tanggal & waktu HP sesuai otomatis."
            is JSONException ->
                "Format file informasi pembaruan tidak valid."
            is SecurityException ->
                "Alamat pembaruan tidak dikenali atau diblokir."
            else ->
                "Gagal memeriksa pembaruan. Coba beberapa saat lagi."
        }
    }

    private fun fetchTrustedHttpsText(
        startUrl: String,
        isGitHubApi: Boolean = false
    ): String {
        var currentUrl = startUrl
        var redirects = 0

        while (redirects <= MAX_REDIRECTS) {
            if (!isAllowedHttpsUrl(currentUrl)) {
                throw SecurityException("Host tidak diizinkan.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                useCaches = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty(
                    "Accept",
                    if (isGitHubApi) "application/vnd.github+json" else "application/json, text/plain, */*"
                )
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "KopnusCreditAssistant-Updater")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    if (location.isEmpty()) throw IllegalStateException("Redirect tanpa lokasi.")
                    currentUrl = URI(currentUrl).resolve(location).toString()
                    redirects++
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    throw HttpStatusException(code, currentUrl)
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
