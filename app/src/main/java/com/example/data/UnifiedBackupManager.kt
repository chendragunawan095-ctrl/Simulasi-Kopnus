package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.domain.SavedSimulation
import com.example.form.data.LoanRepository as FormLoanRepository
import com.example.form.data.PrinterCalibrationStore
import com.example.form.model.LoanApplicationDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

enum class BackupFileType {
    FULL,
    SIMULATIONS,
    APPLICATIONS,
    LAYOUT,
    UNKNOWN
}

object UnifiedBackupManager {
    const val FULL_BACKUP_FORMAT_ID = "kopnus_full_backup"
    const val FULL_BACKUP_VERSION = 1
    private const val MAX_BACKUP_BYTES = 25 * 1024 * 1024

    fun detectFormat(rawJson: String): BackupFileType = try {
        val root = JSONObject(rawJson.trim())
        val format = root.optString("format", "")
        when {
            format == FULL_BACKUP_FORMAT_ID || (root.has("simulations") && root.has("applications")) -> BackupFileType.FULL
            format == LoanRepository.SIMS_BACKUP_FORMAT_ID || root.has("simulations") -> BackupFileType.SIMULATIONS
            format == FormLoanRepository.APPS_BACKUP_FORMAT_ID ||
                root.has("applications") ||
                root.has("application") ||
                root.has("payload") -> BackupFileType.APPLICATIONS
            format == PrinterCalibrationStore.BACKUP_FORMAT_ID -> BackupFileType.LAYOUT
            else -> BackupFileType.UNKNOWN
        }
    } catch (_: Exception) {
        BackupFileType.UNKNOWN
    }

    fun buildCombinedBackupJson(
        simRepo: LoanRepository,
        simulations: List<SavedSimulation>,
        applications: List<LoanApplicationDoc>
    ): String {
        val root = JSONObject()
        root.put("format", FULL_BACKUP_FORMAT_ID)
        root.put("version", FULL_BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("simulationCount", simulations.size)
        root.put("applicationCount", applications.size)
        root.put("simulations", simRepo.exportSimulationsJsonArray(simulations))

        val appsArr = JSONArray()
        applications.forEach { doc ->
            val obj = JSONObject().apply {
                put("id", doc.id)
                put("customerName", doc.customerName)
                put("nik", doc.nik)
                put("nopen", doc.nopen)
                put("mitraBayar", doc.mitraBayar)
                put("jenisPinjaman", doc.jenisPinjaman)
                put("plafon", doc.plafon)
                put("status", doc.status)
                put("createdAtMillis", doc.createdAtMillis)
                put("updatedAtMillis", doc.updatedAtMillis)
                put("selectedForms", JSONArray(doc.selectedForms.distinct()))
                put("payload", JSONObject().apply {
                    doc.payload.forEach { (k, v) -> if (k.isNotBlank()) put(k, v) }
                })
            }
            appsArr.put(obj)
        }
        root.put("applications", appsArr)
        return root.toString(2)
    }

    suspend fun writeJsonToUri(context: Context, uri: Uri, json: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val out = context.applicationContext.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Tidak dapat menulis ke lokasi file yang dipilih.")
                out.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                    stream.flush()
                }
            }
        }

    suspend fun readJsonFromUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.applicationContext.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Tidak dapat membuka file yang dipilih.")
                input.use { stream ->
                    val buffer = ByteArray(16384)
                    val out = ByteArrayOutputStream()
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        if (out.size() + read > MAX_BACKUP_BYTES) {
                            throw IllegalArgumentException("Ukuran file terlalu besar (maksimal 25 MB).")
                        }
                        out.write(buffer, 0, read)
                    }
                    out.toString(Charsets.UTF_8.name())
                }
            }
        }

    fun shareBackupJson(context: Context, json: String, fileName: String) {
        try {
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .let { if (it.endsWith(".json", ignoreCase = true)) it else "$it.json" }
            val dir = File(context.cacheDir, "backups").apply { mkdirs() }
            val file = File(dir, safeName)
            file.writeText(json, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, safeName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan Cadangan Data"))
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Gagal membagikan file cadangan.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
