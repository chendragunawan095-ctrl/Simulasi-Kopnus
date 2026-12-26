package com.example

import com.example.domain.AoProfile
import com.example.domain.BlockMode
import com.example.domain.InputMode
import com.example.domain.PensionType
import com.example.domain.SimulationResult
import com.example.domain.SimulationToFormMapper
import com.example.form.model.FormKeys
import com.example.form.model.JenisPinjaman
import org.junit.Assert.assertEquals
import org.junit.Test

class SimulationToFormMapperTest {

    private fun sampleResult(takeover: Double = 0.0, office: String = "KANTOR POS MUARA BUNGO") =
        SimulationResult(
            officerName = "Budi AO",
            printDateIso = "2026-12-26",
            pensionType = PensionType.JANDA,
            inputMode = InputMode.AUTO,
            blockMode = BlockMode.AUTO,
            customerName = "SITI AMINAH",
            nopen = "1234567890",
            office = office,
            phone = "08123456789",
            birthDateIso = "1960-05-14",
            ageText = "66 tahun 7 bulan 12 hari",
            ageYears = 66,
            isPlatinumPlus = false,
            targetAge = 80,
            insuranceAgeGroup = "66-70",
            insuranceReferenceTenor = 160,
            maxTenorAllowed = 157,
            salary = 3_500_000.0,
            plafond = 100_000_000.0,
            tenorMonths = 120,
            interestRatePercent = 0.75,
            insuranceRatePercent = 12.5,
            takeover = takeover,
            blockAmount = 4_750_000.0,
            insuranceAmount = 12_500_000.0,
            adminRatePercent = 4.0,
            adminAmount = 4_000_000.0,
            stampAmount = 50_000.0,
            totalDeductions = 21_300_000.0,
            netDisbursement = 78_700_000.0,
            installment = 1_583_333.0,
            remainingSalary = 1_916_667.0,
            maxInstallment = 3_325_000.0
        )

    @Test
    fun mapsStandardLoanFieldsAndFemaleNikCorrectly() {
        val payload = SimulationToFormMapper.toFormPayload(
            result = sampleResult(takeover = 0.0),
            aoProfile = AoProfile(name = "Fallback AO"),
            scannedNik = "1508015405600001" // day=54 (>40) => female "P"
        )
        assertEquals("SITI AMINAH", payload[FormKeys.NAMA_LENGKAP])
        assertEquals("1508015405600001", payload[FormKeys.NIK])
        assertEquals("P", payload[FormKeys.JENIS_KELAMIN])
        assertEquals("14-05-1960", payload[FormKeys.TGL_LAHIR])
        assertEquals("26-12-2026", payload[FormKeys.TGL_SURAT])
        assertEquals("Janda", payload[FormKeys.JENIS_PENSIUN])
        assertEquals("true", payload[FormKeys.GAJI_DI_KANTOR_POS])
        assertEquals(JenisPinjaman.NEW.name, payload[FormKeys.JENIS_PINJAMAN])
        assertEquals("100000000", payload[FormKeys.PLAFON])
        assertEquals("120", payload[FormKeys.JANGKA_WAKTU])
        assertEquals("12500000", payload[FormKeys.TTU_ASURANSI])
        assertEquals("4000000", payload[FormKeys.TTU_PROVISI])
        assertEquals("Budi AO", payload[FormKeys.PETUGAS_NAMA])
    }

    @Test
    fun mapsTakeOverAndNonPosOfficeCorrectly() {
        val payload = SimulationToFormMapper.toFormPayload(
            result = sampleResult(takeover = 25_000_000.0, office = "BANK BRI UNIT")
        )
        assertEquals(JenisPinjaman.TAKE_OVER.name, payload[FormKeys.JENIS_PINJAMAN])
        assertEquals("25000000", payload[FormKeys.TTU_PELUNASAN_BANK])
        assertEquals("25000000", payload[FormKeys.DANTAL_NOMINAL])
        assertEquals("false", payload[FormKeys.GAJI_DI_KANTOR_POS])
    }
}
