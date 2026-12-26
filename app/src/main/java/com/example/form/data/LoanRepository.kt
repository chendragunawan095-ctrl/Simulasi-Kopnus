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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LoanRepository(private val dao: LoanDao) {

    fun observeApplications(): Flow<List<LoanApplicationDoc>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    fun observeBranchDefaults(): Flow<BranchDefaults> =
        dao.observeBranchDefaults().map { entity -> entity?.toDomain() ?: BranchDefaults() }

    suspend fun saveApplication(
        existingId: String?,
        payload: Map<String, String>,
        selectedForms: List<String>,
        status: ApplicationStatus
    ): Result<String> = try {
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val existing = existingId?.takeIf { it.isNotBlank() }?.let { dao.getById(it) }
        val cleanPayload = payload.filter { (k, v) -> k.isNotBlank() && v.isNotBlank() }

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
                aoSignature = defaults.aoSignature,
                adminSignature = defaults.adminSignature,
                kacabSignature = defaults.kacabSignature,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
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
        payload = decodeMap(payloadJson),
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
        aoSignature = aoSignature,
        adminSignature = adminSignature,
        kacabSignature = kacabSignature,
        updatedAtMillis = updatedAtMillis
    )
}
