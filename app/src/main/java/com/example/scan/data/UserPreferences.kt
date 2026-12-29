package com.example.scan.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.scan.scanner.PaperSize
import com.example.scan.scanner.PdfQuality
import com.example.scan.scanner.ScanFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kopnusDataStore: DataStore<Preferences> by preferencesDataStore(name = "kopnus_scan_prefs")

data class ScannerSettings(
    val defaultFilter: ScanFilter = ScanFilter.AUTO,
    val defaultQuality: PdfQuality = PdfQuality.BALANCED,
    val defaultPaperSize: PaperSize = PaperSize.A4,
    val autoCaptureEnabled: Boolean = true,
    val autoSaveToDownloads: Boolean = true,
    val activeFolderName: String = "",
    val savedFolders: Set<String> = emptySet(),
    val adminWhatsApp: String = "",
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val DEFAULT_FILTER = stringPreferencesKey("default_filter")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val DEFAULT_PAPER = stringPreferencesKey("default_paper")
        val AUTO_CAPTURE = booleanPreferencesKey("auto_capture")
        val AUTO_SAVE_DOWNLOADS = booleanPreferencesKey("auto_save_downloads")
        val ACTIVE_FOLDER = stringPreferencesKey("active_folder")
        val SAVED_FOLDERS = stringPreferencesKey("saved_folders")
        val ADMIN_WHATSAPP = stringPreferencesKey("admin_whatsapp")
    }

    val settings: Flow<ScannerSettings> = context.kopnusDataStore.data.map { prefs ->
        val rawFolders = prefs[Keys.SAVED_FOLDERS].orEmpty()
        val folders = if (rawFolders.isBlank()) {
            emptySet()
        } else {
            rawFolders.split("||").filter { it.isNotBlank() }.toSet()
        }
        ScannerSettings(
            defaultFilter = ScanFilter.fromId(prefs[Keys.DEFAULT_FILTER] ?: ScanFilter.AUTO.id),
            defaultQuality = PdfQuality.fromId(prefs[Keys.DEFAULT_QUALITY] ?: PdfQuality.BALANCED.id),
            defaultPaperSize = PaperSize.fromId(prefs[Keys.DEFAULT_PAPER] ?: PaperSize.A4.id),
            autoCaptureEnabled = prefs[Keys.AUTO_CAPTURE] ?: true,
            autoSaveToDownloads = prefs[Keys.AUTO_SAVE_DOWNLOADS] ?: true,
            activeFolderName = prefs[Keys.ACTIVE_FOLDER].orEmpty(),
            savedFolders = folders,
            adminWhatsApp = prefs[Keys.ADMIN_WHATSAPP].orEmpty(),
        )
    }

    suspend fun setDefaultFilter(filter: ScanFilter) {
        context.kopnusDataStore.edit { it[Keys.DEFAULT_FILTER] = filter.id }
    }

    suspend fun setDefaultQuality(quality: PdfQuality) {
        context.kopnusDataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.id }
    }

    suspend fun setDefaultPaperSize(paperSize: PaperSize) {
        context.kopnusDataStore.edit { it[Keys.DEFAULT_PAPER] = paperSize.id }
    }

    suspend fun setAutoCapture(enabled: Boolean) {
        context.kopnusDataStore.edit { it[Keys.AUTO_CAPTURE] = enabled }
    }

    suspend fun setAutoSaveToDownloads(enabled: Boolean) {
        context.kopnusDataStore.edit { it[Keys.AUTO_SAVE_DOWNLOADS] = enabled }
    }

    suspend fun setAdminWhatsApp(rawNumber: String) {
        val cleaned = normalizeWhatsAppNumber(rawNumber)
        context.kopnusDataStore.edit { it[Keys.ADMIN_WHATSAPP] = cleaned }
    }

    suspend fun setActiveFolder(folderName: String) {
        val cleaned = folderName.trim()
        context.kopnusDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_FOLDER] = cleaned
            if (cleaned.isNotEmpty()) {
                val existing = prefs[Keys.SAVED_FOLDERS].orEmpty()
                    .split("||")
                    .filter { it.isNotBlank() }
                    .toMutableSet()
                existing.add(cleaned)
                prefs[Keys.SAVED_FOLDERS] = existing.joinToString("||")
            }
        }
    }

    companion object {
        /**
         * Normalizes Indonesian phone inputs such as "0812-3456-7890" or "+62 812 3456 7890"
         * into pure international digits "6281234567890" suitable for WhatsApp JID intents.
         */
        fun normalizeWhatsAppNumber(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            return when {
                digits.isEmpty() -> ""
                digits.startsWith("0") -> "62" + digits.drop(1)
                digits.startsWith("8") -> "62$digits"
                else -> digits
            }
        }
    }
}
