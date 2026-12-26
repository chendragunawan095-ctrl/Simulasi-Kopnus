package com.example

import com.example.domain.BlockMode
import com.example.domain.CalculationOutcome
import com.example.domain.InputMode
import com.example.domain.LoanCalculator
import com.example.domain.LoanFormState
import com.example.domain.PensionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoanCalculatorTest {

    @Test
    fun parsePercent_handlesThreeDecimalDigitsAsDecimal() {
        assertEquals(0.75, LoanCalculator.parsePercent("0.750")!!, 0.0001)
        assertEquals(12.62, LoanCalculator.parsePercent("12.620")!!, 0.0001)
        assertEquals(6.569, LoanCalculator.parsePercent("6,569")!!, 0.0001)
    }

    @Test
    fun platinumPlus_startsAtEntryAge77WithMax83() {
        val rule76 = LoanCalculator.getInsuranceRule(
            type = PensionType.SENDIRI,
            birthIso = "1950-06-01",
            referenceIso = "2026-12-25"
        )
        assertNotNull(rule76)
        assertFalse(rule76!!.isPlatinumPlus)
        assertEquals(80, rule76.targetAge)

        val rule77 = LoanCalculator.getInsuranceRule(
            type = PensionType.SENDIRI,
            birthIso = "1949-06-01",
            referenceIso = "2026-12-25"
        )
        assertNotNull(rule77)
        assertTrue(rule77!!.isPlatinumPlus)
        assertEquals(83, rule77.targetAge)

        val rule80 = LoanCalculator.getInsuranceRule(
            type = PensionType.SENDIRI,
            birthIso = "1946-06-01",
            referenceIso = "2026-12-25"
        )
        assertNotNull(rule80)
        assertTrue(rule80!!.isPlatinumPlus)
        assertEquals(83, rule80.targetAge)
        assertTrue(rule80.referenceTenor >= 24)
    }

    @Test
    fun duda_alwaysCappedAtAge75() {
        val rule = LoanCalculator.getInsuranceRule(
            type = PensionType.DUDA,
            birthIso = "1956-01-01",
            referenceIso = "2026-12-25"
        )
        assertNotNull(rule)
        assertFalse(rule!!.isPlatinumPlus)
        assertEquals(75, rule.targetAge)
    }

    @Test
    fun calculate_computesExactKopnusposFormula() {
        val form = LoanFormState(
            officerName = "CENDRA GUNAWAN",
            printDateIso = "2026-12-25",
            pensionType = PensionType.SENDIRI,
            customerName = "BUDI SANTOSO",
            nopen = "12345678",
            office = "KANTOR POS MUARA BUNGO",
            birthDateIso = "1966-01-01",
            salaryDigits = "4362700",
            inputMode = InputMode.MANUAL,
            manualTenorText = "120",
            plafondDigits = "237000000",
            ratePercentText = "0.750",
            manualInsuranceRateText = "6,569",
            takeoverDigits = "178521644",
            blockMode = BlockMode.AUTO,
            stampDigits = "50000"
        )

        val outcome = LoanCalculator.calculate(form, com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES)
        assertTrue(outcome is CalculationOutcome.Success)
        val res = (outcome as CalculationOutcome.Success).result
        val expectedInstallment = ((237_000_000.0 * 0.0075 * 120.0) + 237_000_000.0) / 120.0
        assertEquals(expectedInstallment, res.installment, 0.01)
        assertEquals(237_000_000.0 * 0.04, res.adminAmount, 0.01)
        assertEquals(237_000_000.0 * 0.06569, res.insuranceAmount, 0.01)
        assertEquals(expectedInstallment * 3.0, res.blockAmount!!, 0.01)
        assertEquals(4_362_700.0 - expectedInstallment, res.remainingSalary, 0.01)
    }

    @Test
    fun calculate_rejectsPlafondExceeding95PercentSalary() {
        val form = LoanFormState(
            printDateIso = "2026-12-25",
            pensionType = PensionType.SENDIRI,
            birthDateIso = "1966-01-01",
            salaryDigits = "2000000",
            inputMode = InputMode.MANUAL,
            manualTenorText = "60",
            plafondDigits = "150000000",
            ratePercentText = "0.75",
            manualInsuranceRateText = "5.0",
            blockMode = BlockMode.EMPTY,
            stampDigits = "50000"
        )
        val outcome = LoanCalculator.calculate(form, com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES)
        assertTrue(outcome is CalculationOutcome.PlafondExceeded)
    }

    @Test
    fun calculateMaxPlafond_floorsResultAndStaysWithinDsrLimit() {
        val salary = 4_362_700.0
        val tenor = 120
        val rate = 0.75
        val maxPlafond = LoanCalculator.calculateMaxPlafond(salary, tenor, rate)
        assertNotNull(maxPlafond)
        assertEquals(0L, maxPlafond!! % 100_000L)

        val installment = ((maxPlafond * (rate / 100.0) * tenor) + maxPlafond) / tenor
        assertTrue(installment <= salary * com.example.domain.MAX_DSR_RATIO)

        val nextStepPlafond = maxPlafond + 100_000L
        val nextInstallment = ((nextStepPlafond * (rate / 100.0) * tenor) + nextStepPlafond) / tenor
        assertTrue(nextInstallment > salary * com.example.domain.MAX_DSR_RATIO)
    }

    @Test
    fun generateTenorScenarios_returnsMaxFirstDescendingWithDynamicAdminFee() {
        val form = LoanFormState(
            printDateIso = "2026-12-25",
            pensionType = PensionType.SENDIRI,
            birthDateIso = "1966-01-01",
            salaryDigits = "4362700",
            plafondDigits = "150000000",
            ratePercentText = "0.75",
            blockMode = BlockMode.AUTO,
            stampDigits = "50000"
        )
        val scenarios = LoanCalculator.generateTenorScenarios(
            form = form,
            tables = com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES,
            adminRatePercent = 5.5
        )
        assertTrue(scenarios.isNotEmpty())
        assertTrue(scenarios.first().isMaxTenor)
        assertEquals(5.5, scenarios.first().adminRatePercent, 0.0001)
        assertEquals(150_000_000.0 * 0.055, scenarios.first().adminAmount, 0.01)

        // Verify strictly descending tenor order
        for (i in 0 until scenarios.size - 1) {
            assertTrue(scenarios[i].tenorMonths > scenarios[i + 1].tenorMonths)
            assertFalse(scenarios[i + 1].isMaxTenor)
        }
    }

    @Test
    fun calculate_appliesCustomAdminRatePercentAndFormatsMessage() {
        val form = LoanFormState(
            officerName = "CENDRA GUNAWAN",
            printDateIso = "2026-12-25",
            pensionType = PensionType.SENDIRI,
            customerName = "BUDI SANTOSO",
            birthDateIso = "1966-01-01",
            salaryDigits = "5000000",
            inputMode = InputMode.MANUAL,
            manualTenorText = "60",
            plafondDigits = "100000000",
            ratePercentText = "0.75",
            manualInsuranceRateText = "5.0",
            blockMode = BlockMode.EMPTY,
            stampDigits = "50000"
        )
        val outcomeHigh = LoanCalculator.calculate(
            form = form,
            tables = com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES,
            adminRatePercent = 5.5
        )
        assertTrue(outcomeHigh is CalculationOutcome.Success)
        val resHigh = (outcomeHigh as CalculationOutcome.Success).result
        assertEquals(5.5, resHigh.adminRatePercent, 0.0001)
        assertEquals(5_500_000.0, resHigh.adminAmount, 0.01)
        assertTrue(LoanCalculator.buildWhatsAppMessage(resHigh).contains("Administrasi (5,5%)"))

        val outcomeLow = LoanCalculator.calculate(
            form = form,
            tables = com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES,
            adminRatePercent = 3.0
        )
        assertTrue(outcomeLow is CalculationOutcome.Success)
        val resLow = (outcomeLow as CalculationOutcome.Success).result
        assertEquals(3.0, resLow.adminRatePercent, 0.0001)
        assertEquals(3_000_000.0, resLow.adminAmount, 0.01)
        assertTrue(LoanCalculator.buildWhatsAppMessage(resLow).contains("Administrasi (3%)"))
    }

    @Test
    fun computeMoneyCursorOffset_keepsCursorAfterTypedDigits() {
        // Empty input
        assertEquals(0, LoanCalculator.computeMoneyCursorOffset("", 0))
        assertEquals(0, LoanCalculator.computeMoneyCursorOffset("", 1))
        // First digit typed: "Rp. 1" -> cursor right after '1' (index 5)
        assertEquals(5, LoanCalculator.computeMoneyCursorOffset("Rp. 1", 1))
        // Second digit typed: "Rp. 15" -> cursor right after '5' (index 6)
        assertEquals(6, LoanCalculator.computeMoneyCursorOffset("Rp. 15", 2))
        // Typing 4th digit adds dot separator: "Rp. 1.500" -> cursor at end (index 9)
        assertEquals(9, LoanCalculator.computeMoneyCursorOffset("Rp. 1.500", 4))
        // Inserting digit in the middle: "Rp. 12.500" with 2 digits before cursor -> index 6 (right after '2')
        assertEquals(6, LoanCalculator.computeMoneyCursorOffset("Rp. 12.500", 2))
        // Deleting all digits before cursor on non-empty string places cursor right after "Rp. " (index 4)
        assertEquals(4, LoanCalculator.computeMoneyCursorOffset("Rp. 500", 0))
    }
}


