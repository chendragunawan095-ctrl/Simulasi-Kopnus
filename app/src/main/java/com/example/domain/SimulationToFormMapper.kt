package com.example.domain

import com.example.form.model.FormKeys
import com.example.form.model.JenisPinjaman
import kotlin.math.roundToLong

object SimulationToFormMapper {

    fun toFormPayload(
        result: SimulationResult,
        aoProfile: AoProfile = AoProfile(),
        scannedNik: String? = null,
        scannedBirthPlace: String? = null
    ): Map<String, String> {
        val map = mutableMapOf<String, String>()

        if (result.customerName.isNotBlank()) {
            map[FormKeys.NAMA_LENGKAP] = result.customerName.trim()
            map[FormKeys.NAMA_PENERIMA] = result.customerName.trim()
        }

        val cleanNik = scannedNik?.filter { it.isDigit() }.orEmpty()
        if (cleanNik.length == 16) {
            map[FormKeys.NIK] = cleanNik
            val rawDay = cleanNik.substring(6, 8).toIntOrNull()
            if (rawDay != null) {
                map[FormKeys.JENIS_KELAMIN] = if (rawDay > 40) "P" else "L"
            }
        }

        val cleanBirthPlace = scannedBirthPlace?.trim().orEmpty().uppercase()
        if (cleanBirthPlace.isNotBlank()) {
            map[FormKeys.TEMPAT_LAHIR] = cleanBirthPlace
        }

        isoToDdMmYyyy(result.birthDateIso)?.let { map[FormKeys.TGL_LAHIR] = it }
        isoToDdMmYyyy(result.printDateIso)?.let { todayDdMmYyyy ->
            map[FormKeys.TGL_SURAT] = todayDdMmYyyy
            map[FormKeys.TGL_PEMBUKAAN] = todayDdMmYyyy
            map[FormKeys.TGL_MULAI] = todayDdMmYyyy
            if (result.tenorMonths > 0) {
                val maturity = com.example.form.util.IndoFormat.addMonthsDdMmYyyy(todayDdMmYyyy, result.tenorMonths)
                if (maturity.isNotBlank()) map[FormKeys.TGL_JATUH_TEMPO] = maturity
            }
        }

        if (result.nopen.isNotBlank()) map[FormKeys.NOPEN] = result.nopen.trim()
        if (result.phone.isNotBlank()) map[FormKeys.NO_HP] = result.phone.trim()

        if (result.office.isNotBlank()) {
            map[FormKeys.KANTOR_BAYAR_MANFAAT] = result.office.trim()
            map[FormKeys.GAJI_DI_KANTOR_POS] =
                if (result.office.contains("POS", ignoreCase = true)) "true" else "false"
        }

        map[FormKeys.JENIS_PENSIUN] = result.pensionType.shortLabel

        val salary = result.salary.roundToLong().coerceAtLeast(0L)
        if (salary > 0L) {
            map[FormKeys.GAJI_PENSIUN] = salary.toString()
            map[FormKeys.GAJI_BERSIH] = salary.toString()
            map[FormKeys.PENGHASILAN_BULAN] = salary.toString()
        }

        val plafond = result.plafond.roundToLong().coerceAtLeast(0L)
        if (plafond > 0L) map[FormKeys.PLAFON] = plafond.toString()

        if (result.tenorMonths > 0) map[FormKeys.JANGKA_WAKTU] = result.tenorMonths.toString()

        val installment = result.installment.roundToLong().coerceAtLeast(0L)
        if (installment > 0L) map[FormKeys.ANGSURAN] = installment.toString()

        val insurance = result.insuranceAmount.roundToLong().coerceAtLeast(0L)
        if (insurance > 0L) map[FormKeys.TTU_ASURANSI] = insurance.toString()

        val admin = result.adminAmount.roundToLong().coerceAtLeast(0L)
        if (admin > 0L) map[FormKeys.TTU_PROVISI] = admin.toString()

        val stamp = result.stampAmount.roundToLong().coerceAtLeast(0L)
        if (stamp > 0L) map[FormKeys.TTU_MATERAI] = stamp.toString()

        val block = (result.blockAmount ?: 0.0).roundToLong().coerceAtLeast(0L)
        map[FormKeys.TTU_BLOKIR_ANGSURAN] = block.toString()

        val takeover = result.takeover.roundToLong().coerceAtLeast(0L)
        if (takeover > 0L) {
            map[FormKeys.JENIS_PINJAMAN] = JenisPinjaman.TAKE_OVER.name
            map[FormKeys.TTU_PELUNASAN_BANK] = takeover.toString()
            map[FormKeys.DANTAL_NOMINAL] = takeover.toString()
        } else {
            map[FormKeys.JENIS_PINJAMAN] = JenisPinjaman.NEW.name
        }

        val officer = result.officerName.ifBlank { aoProfile.name }.trim()
        if (officer.isNotBlank()) map[FormKeys.PETUGAS_NAMA] = officer

        return map
    }

    /** Converts ISO yyyy-MM-dd to dd-MM-yyyy used by KopnusForm. */
    fun isoToDdMmYyyy(iso: String): String? {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0]
        val m = parts[1].padStart(2, '0')
        val d = parts[2].padStart(2, '0')
        if (y.length != 4 || y.toIntOrNull() == null || m.toIntOrNull() == null || d.toIntOrNull() == null) {
            return null
        }
        return "$d-$m-$y"
    }
}
