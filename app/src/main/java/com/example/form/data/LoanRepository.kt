package com.example.form.data

import com.example.form.data.local.BranchDefaultsEntity
import com.example.form.data.local.LoanApplicationEntity
import com.example.form.data.local.LoanDao
import com.example.form.model.ApplicationStatus
import com.example.form.model.BranchDefaults
import com.example.form.model.FormKeys
import com.example.form.model.JenisPinjaman
import com.example.form.model.LoanApplicationDoc
import com.example.form.util.IndoFormat
import com.example.form.util.SignatureFeaturePolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LoanRepository(private val dao: LoanDao) {

    fun observeApplications(): Flow<List<LoanApplicationDoc>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    fun observeBranchDefaults(): Flow<BranchDefaults> =
        dao.observeBranchDefaults().map { entity -> entity?.toDomain() ?: BranchDefaults() }

    suspend fun getBranchDefaultsOnce(): BranchDefaults =
        dao.getBranchDefaults()?.toDomain() ?: BranchDefaults()

    suspend fun saveApplication(
        existingId: String?,
        payload: Map<String, String>,
        selectedForms: List<String>,
        status: ApplicationStatus
    ): Result<String> = try {
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val existing = existingId?.takeIf { it.isNotBlank() }?.let { dao.getById(it) }
        val cleanPayload = SignatureFeaturePolicy.sanitizePayload(
            payload.filter { (k, v) -> k.isNotBlank() && v.isNotBlank() }
        )

        val customerName = cleanPayload[FormKeys.NAMA_LENGKAP].orEmpty().ifBlank { "Nasabah Baru" }.take(120)
        val nik = cleanPayload[FormKeys.NIK].orEmpty().take(32)
        val nopen = cleanPayload[FormKeys.NOPEN].orEmpty().take(60)
        val mitra = cleanPayload[FormKeys.MITRA_BAYAR].orEmpty().ifBlank { "TASPEN" }.take(60)
        val jenis = JenisPinjaman.safeParse(cleanPayload[FormKeys.JENIS_PINJAMAN]).name
        val plafon = IndoFormat.parseLongSafe(cleanPayload[FormKeys.PLAFON].orEmpty())
            .coerceIn(0L, 100_000_000_000L)

        val entity = LoanApplicationEntity(
            id = id,
            customerName = customerName,
            nik = nik,
            nopen = nopen,
            mitraBayar = mitra,
            jenisPinjaman = jenis,
            plafon = plafon,
            status = status.name,
            payloadJson = encodeMap(cleanPayload),
            selectedFormsJson = JSONArray(selectedForms.distinct()).toString(),
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
        dao.upsert(entity)
        Result.success(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun markPrinted(appId: String): Result<Unit> = try {
        dao.updateStatus(appId, ApplicationStatus.PRINTED.name, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun duplicateApplication(source: LoanApplicationDoc): Result<String> {
        val newPayload = source.payload.toMutableMap().apply {
            put(FormKeys.NAMA_LENGKAP, "${source.customerName} (Salinan)".take(120))
            put(FormKeys.TGL_SURAT, IndoFormat.todayFormatted())
        }
        return saveApplication(
            existingId = null,
            payload = newPayload,
            selectedForms = source.selectedForms,
            status = ApplicationStatus.DRAFT
        )
    }

    suspend fun deleteApplication(appId: String): Result<Unit> = try {
        dao.deleteById(appId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveBranchDefaults(defaults: BranchDefaults): Result<Unit> = try {
        dao.saveBranchDefaults(
            BranchDefaultsEntity(
                id = "branch",
                kotaCabang = defaults.kotaCabang.take(100),
                namaCabang = defaults.namaCabang.take(120),
                petugasNama = defaults.petugasNama.take(120),
                petugasNik = defaults.petugasNik.take(60),
                diperiksaOleh = defaults.diperiksaOleh.take(120),
                adminNik = defaults.adminNik.take(60),
                ccoNama = defaults.ccoNama.take(120),
                ccoNik = defaults.ccoNik.take(60),
                mengetahuiNama = defaults.mengetahuiNama.take(120),
                mengetahuiJabatan = defaults.mengetahuiJabatan.take(120),
                kacabNama = defaults.kacabNama.ifBlank { defaults.mengetahuiNama }.take(120),
                kacabNik = defaults.kacabNik.take(60),
                kacabNoRek = defaults.kacabNoRek.take(60),
                aoSignature = if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) "" else defaults.aoSignature,
                adminSignature = if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) "" else defaults.adminSignature,
                kacabSignature = if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) "" else defaults.kacabSignature,
                aoSigSize = com.example.form.util.SignatureSizeHelper.clamp(defaults.aoSigSize),
                adminSigSize = com.example.form.util.SignatureSizeHelper.clamp(defaults.adminSigSize),
                kacabSigSize = com.example.form.util.SignatureSizeHelper.clamp(defaults.kacabSigSize),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Erases all previously stored signature values across branch defaults and saved
     * application drafts without touching names, NIPs, branch info, or application data.
     */
    suspend fun clearAllSavedSignatures(): Result<Int> = try {
        var clearedCount = 0
        val currentDefaults = dao.getBranchDefaults()
        if (currentDefaults != null && (
                currentDefaults.aoSignature.isNotBlank() ||
                    currentDefaults.adminSignature.isNotBlank() ||
                    currentDefaults.kacabSignature.isNotBlank()
                )
        ) {
            dao.saveBranchDefaults(
                currentDefaults.copy(
                    aoSignature = "",
                    adminSignature = "",
                    kacabSignature = ""
                )
            )
            clearedCount++
        }
        val entities = dao.observeAll().first()
        for (entity in entities) {
            val map = decodeMap(entity.payloadJson)
            if (SignatureFeaturePolicy.ALL_SIGNATURE_KEYS.any { !map[it].isNullOrBlank() }) {
                val cleaned = map - SignatureFeaturePolicy.ALL_SIGNATURE_KEYS
                dao.upsert(entity.copy(payloadJson = encodeMap(cleaned)))
                clearedCount++
            }
        }
        Result.success(clearedCount)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun exportApplicationsToJson(docs: List<LoanApplicationDoc>): String {
        val root = JSONObject()
        root.put("format", APPS_BACKUP_FORMAT_ID)
        root.put("version", APPS_BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("count", docs.size)
        val arr = JSONArray()
        docs.forEach { doc ->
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
            arr.put(obj)
        }
        root.put("applications", arr)
        return root.toString(2)
    }

    suspend fun importApplicationsFromJson(rawJson: String): Result<List<LoanApplicationDoc>> = try {
        val root = JSONObject(rawJson)
        val format = root.optString("format", "")
        val objects: List<JSONObject> = when {
            root.has("applications") && (format.isBlank() || format == APPS_BACKUP_FORMAT_ID || format == com.example.data.UnifiedBackupManager.FULL_BACKUP_FORMAT_ID) -> {
                val arr = root.getJSONArray("applications")
                if (arr.length() > MAX_IMPORT_APPLICATIONS) {
                    throw IllegalArgumentException("Maksimal $MAX_IMPORT_APPLICATIONS berkas per file import.")
                }
                List(arr.length()) { idx -> arr.getJSONObject(idx) }
            }
            root.has("application") -> listOf(root.getJSONObject("application"))
            root.has("payload") -> listOf(root)
            format == com.example.data.LoanRepository.SIMS_BACKUP_FORMAT_ID -> {
                throw IllegalArgumentException("Ini file cadangan Simulasi. Silakan import lewat tab Riwayat atau Pengaturan.")
            }
            format == PrinterCalibrationStore.BACKUP_FORMAT_ID -> {
                throw IllegalArgumentException("Ini file cadangan posisi printer, bukan file laporan nasabah.")
            }
            else -> {
                throw IllegalArgumentException("Format file tidak dikenali. Pilih file .json hasil Export Laporan.")
            }
        }
        if (objects.isEmpty()) {
            throw IllegalArgumentException("File laporan kosong (tidak ada data nasabah).")
        }

        val now = System.currentTimeMillis()
        val imported = mutableListOf<LoanApplicationDoc>()
        for (obj in objects) {
            val payloadObj = obj.optJSONObject("payload")
                ?: throw IllegalArgumentException("Data payload nasabah tidak ditemukan di dalam file.")
            val payloadMap = mutableMapOf<String, String>()
            val pKeys = payloadObj.keys()
            while (pKeys.hasNext()) {
                val k = pKeys.next()
                val v = payloadObj.optString(k, "")
                if (k.isNotBlank() && v.isNotBlank()) {
                    payloadMap[k] = v
                }
            }
            val selectedArr = obj.optJSONArray("selectedForms")
            val selectedForms = if (selectedArr != null) {
                List(selectedArr.length()) { i -> selectedArr.optString(i, "") }
                    .filter { it.isNotBlank() }
                    .distinct()
            } else {
                emptyList()
            }.ifEmpty { FormKeys.defaultSelectedForms(payloadMap) }

            val id = obj.optString("id", "").trim().takeIf { it.isNotBlank() }?.take(100)
                ?: UUID.randomUUID().toString()
            val customerName = obj.optString("customerName", "")
                .ifBlank { payloadMap[FormKeys.NAMA_LENGKAP].orEmpty() }
                .ifBlank { "NASABAH BARU" }
                .take(120)
            val nik = obj.optString("nik", "")
                .ifBlank { payloadMap[FormKeys.NIK].orEmpty() }
                .take(32)
            val nopen = obj.optString("nopen", "")
                .ifBlank { payloadMap[FormKeys.NOPEN].orEmpty() }
                .take(60)
            val mitra = obj.optString("mitraBayar", "")
                .ifBlank { payloadMap[FormKeys.MITRA_BAYAR].orEmpty() }
                .ifBlank { "TASPEN" }
                .take(60)
            val jenis = JenisPinjaman.safeParse(
                obj.optString("jenisPinjaman", payloadMap[FormKeys.JENIS_PINJAMAN].orEmpty())
            ).name
            val rawPlafon = if (obj.has("plafon")) obj.optLong("plafon", 0L)
            else IndoFormat.parseLongSafe(payloadMap[FormKeys.PLAFON].orEmpty())
            val plafon = rawPlafon.coerceIn(0L, 100_000_000_000L)
            val statusStr = obj.optString("status", ApplicationStatus.READY.name)
            val safeStatus = ApplicationStatus.entries.firstOrNull { it.name == statusStr }?.name
                ?: ApplicationStatus.READY.name
            val createdAt = obj.optLong("createdAtMillis", now).takeIf { it > 0L } ?: now
            val updatedAt = obj.optLong("updatedAtMillis", now).takeIf { it > 0L } ?: now

            val entity = LoanApplicationEntity(
                id = id,
                customerName = customerName,
                nik = nik,
                nopen = nopen,
                mitraBayar = mitra,
                jenisPinjaman = jenis,
                plafon = plafon,
                status = safeStatus,
                payloadJson = encodeMap(SignatureFeaturePolicy.sanitizePayload(payloadMap)),
                selectedFormsJson = JSONArray(selectedForms).toString(),
                createdAtMillis = createdAt,
                updatedAtMillis = updatedAt
            )
            dao.upsert(entity)
            imported.add(entity.toDomain())
        }
        Result.success(imported.sortedByDescending { it.updatedAtMillis })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        const val APPS_BACKUP_FORMAT_ID = "kopnus_applications_backup"
        const val APPS_BACKUP_VERSION = 1
        private const val MAX_IMPORT_APPLICATIONS = 500
    }

    private fun encodeMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeMap(json: String): Map<String, String> = try {
        val obj = JSONObject(json)
        val out = mutableMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = obj.optString(k, "")
        }
        out
    } catch (_: Exception) {
        emptyMap()
    }

    private fun decodeList(json: String): List<String> = try {
        val arr = JSONArray(json)
        List(arr.length()) { idx -> arr.optString(idx, "") }.filter { it.isNotBlank() }
    } catch (_: Exception) {
        emptyList()
    }

    private fun LoanApplicationEntity.toDomain() = LoanApplicationDoc(
        id = id,
        customerName = customerName,
        nik = nik,
        nopen = nopen,
        mitraBayar = mitraBayar,
        jenisPinjaman = jenisPinjaman,
        plafon = plafon,
        status = status,
        payload = SignatureFeaturePolicy.sanitizePayload(decodeMap(payloadJson)),
        selectedForms = decodeList(selectedFormsJson),
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    private fun BranchDefaultsEntity.toDomain() = BranchDefaults(
        id = id,
        kotaCabang = kotaCabang,
        namaCabang = namaCabang,
        petugasNama = petugasNama,
        petugasNik = petugasNik,
        diperiksaOleh = diperiksaOleh,
        adminNik = adminNik,
        ccoNama = ccoNama,
        ccoNik = ccoNik,
        mengetahuiNama = mengetahuiNama,
        mengetahuiJabatan = mengetahuiJabatan,
        kacabNama = kacabNama,
        kacabNik = kacabNik,
        kacabNoRek = kacabNoRek,
        aoSignature = if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) "" else aoSignature,
        adminSignature = if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) "" else adminSignature,
        kacabSignature = if (SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) "" else kacabSignature,
        aoSigSize = com.example.form.util.SignatureSizeHelper.clamp(aoSigSize),
        adminSigSize = com.example.form.util.SignatureSizeHelper.clamp(adminSigSize),
        kacabSigSize = com.example.form.util.SignatureSizeHelper.clamp(kacabSigSize),
        updatedAtMillis = updatedAtMillis
    )
}
