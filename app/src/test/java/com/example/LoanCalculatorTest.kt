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
    fun duda_alwaysCappedAtAge75AndMax10Years() {
        val rule70 = LoanCalculator.getInsuranceRule(
            type = PensionType.DUDA,
            birthIso = "1956-01-01",
            referenceIso = "2026-12-25"
        )
        assertNotNull(rule70)
        assertFalse(rule70!!.isPlatinumPlus)
        assertEquals(75, rule70.targetAge)
        assertEquals(75, rule70.insuranceReferenceAge)
        assertEquals(71, rule70.roundedAge)
        assertEquals(48, rule70.referenceTenor)
        assertEquals(48, rule70.baseMaxTenor)
        assertEquals(45, rule70.transactionMaxTenor)

        val rule60 = LoanCalculator.getInsuranceRule(
            type = PensionType.DUDA,
            birthIso = "1966-12-01",
            referenceIso = "2026-12-25"
        )
        assertNotNull(rule60)
        assertEquals(75, rule60!!.targetAge)
        assertEquals(120, rule60.referenceTenor)
        assertEquals(120, rule60.baseMaxTenor)
        assertEquals(117, rule60.transactionMaxTenor)
    }

    @Test
    fun sendiri_usesRoundedAgeDifferenceForMaxTenorAndInsuranceRate() {
        // Born 11 Sep 1959 on 30 Dec 2026 -> 67y 3m 19d -> rounded 67 -> (80-67)*12=156 -> max 153
        val ruleUnder5m = LoanCalculator.getInsuranceRule(
            type = PensionType.SENDIRI,
            birthIso = "1959-09-11",
            referenceIso = "2026-12-30"
        )
        assertNotNull(ruleUnder5m)
        assertEquals(67, ruleUnder5m!!.roundedAge)
        assertEquals(80, ruleUnder5m.targetAge)
        assertEquals("2", ruleUnder5m.group.index)
        assertEquals(156, ruleUnder5m.referenceTenor)
        assertEquals(156, ruleUnder5m.baseMaxTenor)
        assertEquals(153, ruleUnder5m.transactionMaxTenor)
        assertEquals(14.356, ruleUnder5m.ratePercent, 0.0001)

        // Born 11 Jul 1959 on 30 Dec 2026 -> 67y 5m 19d -> rounded 68 -> (80-68)*12=144 -> max 141
        val ruleOver5m = LoanCalculator.getInsuranceRule(
            type = PensionType.SENDIRI,
            birthIso = "1959-07-11",
            referenceIso = "2026-12-30"
        )
        assertNotNull(ruleOver5m)
        assertEquals(68, ruleOver5m!!.roundedAge)
        assertEquals(144, ruleOver5m.referenceTenor)
        assertEquals(144, ruleOver5m.baseMaxTenor)
        assertEquals(141, ruleOver5m.transactionMaxTenor)
        assertEquals(13.944, ruleOver5m.ratePercent, 0.0001)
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
        assertTrue(LoanCalculator.buildWhatsAppMessage(resHigh).contains("ADMINISTRASI (5,5%)"))

        val outcomeLow = LoanCalculator.calculate(
            form = form,
            tables = com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES,
            adminRatePercent = 3.0
        )
        assertTrue(outcomeLow is CalculationOutcome.Success)
        val resLow = (outcomeLow as CalculationOutcome.Success).result
        assertEquals(3.0, resLow.adminRatePercent, 0.0001)
        assertEquals(3_000_000.0, resLow.adminAmount, 0.01)
        assertTrue(LoanCalculator.buildWhatsAppMessage(resLow).contains("ADMINISTRASI (3%)"))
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

    @Test
    fun classification71To73_matchesOfficialAgeTiersAndOverlap() {
        val config = com.example.domain.LoanFormulaConfig.DEFAULT

        // 7.1 Sendiri
        val sendiri73 = LoanCalculator.getInsuranceRule(
            type = PensionType.SENDIRI,
            birthIso = "1953-12-30",
            referenceIso = "2026-12-30",
            config = config
        )
        assertEquals(com.example.domain.ProductTier.REGULAR, sendiri73?.productTier)
        assertEquals(80, sendiri73?.targetAge)
        assertEquals(3, sendiri73?.bufferMonths)

        val sendiri75 = LoanCalculator.getInsuranceRule(
            type = PensionType.SENDIRI,
            birthIso = "1951-12-30",
            referenceIso = "2026-12-30",
            config = config
        )
        assertEquals(com.example.domain.ProductTier.PLATINUM, sendiri75?.productTier)
        assertEquals(80, sendiri75?.targetAge)
        assertEquals(3, sendiri75?.bufferMonths)

        // Overlap age 77: eligible for both Platinum (79y 9m) and Platinum Plus (83y exact)
        val sendiri77Default = LoanCalculator.getInsuranceRule(
            type = PensionType.SENDIRI,
            birthIso = "1949-12-30",
            referenceIso = "2026-12-30",
            config = config
        )
        assertEquals(
            listOf(com.example.domain.ProductTier.PLATINUM, com.example.domain.ProductTier.PLATINUM_PLUS),
            sendiri77Default?.eligibleTiers
        )
        assertEquals(com.example.domain.ProductTier.PLATINUM_PLUS, sendiri77Default?.productTier)
        assertEquals(83, sendiri77Default?.targetAge)
        assertEquals(0, sendiri77Default?.bufferMonths)
        assertEquals(sendiri77Default?.baseMaxTenor, sendiri77Default?.transactionMaxTenor)

        val sendiri77Platinum = LoanCalculator.getInsuranceRule(
            type = PensionType.SENDIRI,
            birthIso = "1949-12-30",
            referenceIso = "2026-12-30",
            config = config,
            preferredTier = com.example.domain.ProductTier.PLATINUM
        )
        assertEquals(com.example.domain.ProductTier.PLATINUM, sendiri77Platinum?.productTier)
        assertEquals(80, sendiri77Platinum?.targetAge)
        assertEquals(3, sendiri77Platinum?.bufferMonths)

        // 7.2 Janda
        val janda79 = LoanCalculator.getInsuranceRule(
            type = PensionType.JANDA,
            birthIso = "1947-12-30",
            referenceIso = "2026-12-30",
            config = config
        )
        assertEquals(com.example.domain.ProductTier.PLATINUM_PLUS, janda79?.productTier)
        assertEquals(83, janda79?.targetAge)
        assertEquals(0, janda79?.bufferMonths)

        // 7.3 Duda: Regular -> 74y 9m (75-3), Platinum -> 79y 9m (80-3), Platinum Plus -> 83y exact
        val duda73 = LoanCalculator.getInsuranceRule(
            type = PensionType.DUDA,
            birthIso = "1953-12-30",
            referenceIso = "2026-12-30",
            config = config
        )
        assertEquals(com.example.domain.ProductTier.REGULAR, duda73?.productTier)
        assertEquals(75, duda73?.targetAge)
        assertEquals(3, duda73?.bufferMonths)

        val duda75 = LoanCalculator.getInsuranceRule(
            type = PensionType.DUDA,
            birthIso = "1951-12-30",
            referenceIso = "2026-12-30",
            config = config
        )
        assertEquals(com.example.domain.ProductTier.PLATINUM, duda75?.productTier)
        assertEquals(80, duda75?.targetAge)
        assertEquals(3, duda75?.bufferMonths)

        val duda79 = LoanCalculator.getInsuranceRule(
            type = PensionType.DUDA,
            birthIso = "1947-12-30",
            referenceIso = "2026-12-30",
            config = config
        )
        assertEquals(com.example.domain.ProductTier.PLATINUM_PLUS, duda79?.productTier)
        assertEquals(83, duda79?.targetAge)
        assertEquals(0, duda79?.bufferMonths)
    }

    @Test
    fun rateMatrix_matchesOfficialTableAndBlocksMikroOnPlatinumPlus() {
        val config = com.example.domain.LoanFormulaConfig.DEFAULT
        // Pensiun Sendiri
        assertEquals(0.85, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.REGULAR)!!, 0.0001)
        assertEquals(1.15, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.PLATINUM)!!, 0.0001)
        assertEquals(1.75, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.PLATINUM_PLUS)!!, 0.0001)
        assertEquals(0.80, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.TAKE_OVER, com.example.domain.ProductTier.REGULAR)!!, 0.0001)
        assertEquals(1.05, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.TAKE_OVER, com.example.domain.ProductTier.PLATINUM)!!, 0.0001)
        assertEquals(1.10, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.TOP_UP, com.example.domain.ProductTier.REGULAR)!!, 0.0001)
        assertEquals(1.40, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.TOP_UP, com.example.domain.ProductTier.PLATINUM)!!, 0.0001)
        assertEquals(1.75, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.TOP_UP, com.example.domain.ProductTier.PLATINUM_PLUS)!!, 0.0001)
        assertEquals(1.45, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.MIKRO, com.example.domain.ProductTier.REGULAR)!!, 0.0001)
        assertEquals(1.55, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.MIKRO, com.example.domain.ProductTier.PLATINUM)!!, 0.0001)

        // Pensiun Janda / Duda
        assertEquals(1.00, config.resolveRatePercent(PensionType.JANDA, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.REGULAR)!!, 0.0001)
        assertEquals(1.25, config.resolveRatePercent(PensionType.JANDA, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.PLATINUM)!!, 0.0001)
        assertEquals(0.90, config.resolveRatePercent(PensionType.DUDA, com.example.domain.LoanProgram.TAKE_OVER, com.example.domain.ProductTier.REGULAR)!!, 0.0001)
        assertEquals(1.15, config.resolveRatePercent(PensionType.DUDA, com.example.domain.LoanProgram.TAKE_OVER, com.example.domain.ProductTier.PLATINUM)!!, 0.0001)
        assertEquals(1.20, config.resolveRatePercent(PensionType.JANDA, com.example.domain.LoanProgram.TOP_UP, com.example.domain.ProductTier.REGULAR)!!, 0.0001)
        assertEquals(1.40, config.resolveRatePercent(PensionType.DUDA, com.example.domain.LoanProgram.TOP_UP, com.example.domain.ProductTier.PLATINUM)!!, 0.0001)
        assertEquals(1.80, config.resolveRatePercent(PensionType.DUDA, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.PLATINUM_PLUS)!!, 0.0001)
        assertEquals(1.45, config.resolveRatePercent(PensionType.JANDA, com.example.domain.LoanProgram.MIKRO, com.example.domain.ProductTier.REGULAR)!!, 0.0001)
        assertEquals(1.55, config.resolveRatePercent(PensionType.DUDA, com.example.domain.LoanProgram.MIKRO, com.example.domain.ProductTier.PLATINUM)!!, 0.0001)

        assertFalse(config.isProgramAvailable(com.example.domain.LoanProgram.MIKRO, com.example.domain.ProductTier.PLATINUM_PLUS))
        assertTrue(config.isProgramAvailable(com.example.domain.LoanProgram.MIKRO, com.example.domain.ProductTier.PLATINUM))

        val blockedForm = LoanFormState(
            printDateIso = "2026-12-30",
            pensionType = PensionType.SENDIRI,
            birthDateIso = "1947-12-30",
            salaryDigits = "5000000",
            plafondDigits = "50000000",
            ratePercentText = "1.55",
            loanProgram = com.example.domain.LoanProgram.MIKRO,
            selectedTier = com.example.domain.ProductTier.PLATINUM_PLUS,
            blockMode = BlockMode.EMPTY,
            stampDigits = "50000"
        )
        val outcome = LoanCalculator.calculate(blockedForm, com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES, config = config)
        assertTrue(outcome is CalculationOutcome.ValidationError)
    }

    @Test
    fun customFormulaConfig_overridesBufferTargetAndDsr() {
        val customConfig = com.example.domain.LoanFormulaConfig.DEFAULT.copy(
            maxDsrPercent = 80.0,
            sendiriRules = com.example.domain.LoanFormulaConfig.DEFAULT_SENDIRI_RULES.copy(
                platinumPlus = com.example.domain.TierAgeRule(
                    minEntryAgeYears = 77,
                    maxEntryAgeYears = 82,
                    targetAgeYears = 83,
                    bufferMonths = 0,
                    maxTenorMonths = 240
                )
            )
        )
        val rule79 = LoanCalculator.getInsuranceRule(
            type = PensionType.SENDIRI,
            birthIso = "1947-12-30",
            referenceIso = "2026-12-30",
            config = customConfig
        )
        assertNotNull(rule79)
        assertEquals(0, rule79!!.bufferMonths)
        assertEquals(rule79.baseMaxTenor, rule79.transactionMaxTenor)

        val dsrExceededForm = LoanFormState(
            printDateIso = "2026-12-30",
            pensionType = PensionType.SENDIRI,
            birthDateIso = "1966-01-01",
            salaryDigits = "5000000",
            inputMode = InputMode.MANUAL,
            manualTenorText = "120",
            plafondDigits = "250000000",
            ratePercentText = "0.85",
            manualInsuranceRateText = "6.569",
            blockMode = BlockMode.EMPTY,
            stampDigits = "50000"
        )
        // Installment = (250M*0.0085*120 + 250M)/120 = 4,208,333 (84.2% of 5M > 80% custom DSR)
        val outcome = LoanCalculator.calculate(
            form = dsrExceededForm,
            tables = com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES,
            config = customConfig
        )
        assertTrue(outcome is CalculationOutcome.PlafondExceeded)
    }

    @Test
    fun strictEntryAge_enforcesAsabriTaspenJandaMonthsAndMax82() {
        val config = com.example.domain.LoanFormulaConfig.DEFAULT
        val tables = com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES

        // 7.1 Sendiri Asabri: 52 rejected, 53 allowed
        assertEquals(
            null,
            LoanCalculator.getInsuranceRule(
                type = PensionType.SENDIRI,
                birthIso = "1974-12-30",
                referenceIso = "2026-12-30",
                config = config,
                institution = com.example.domain.PensionInstitution.ASABRI
            )
        )
        assertNotNull(
            LoanCalculator.getInsuranceRule(
                type = PensionType.SENDIRI,
                birthIso = "1973-12-30",
                referenceIso = "2026-12-30",
                config = config,
                institution = com.example.domain.PensionInstitution.ASABRI
            )
        )

        // 7.1 Sendiri Taspen: 54 rejected, 55 allowed
        assertEquals(
            null,
            LoanCalculator.getInsuranceRule(
                type = PensionType.SENDIRI,
                birthIso = "1972-12-30",
                referenceIso = "2026-12-30",
                config = config,
                institution = com.example.domain.PensionInstitution.TASPEN
            )
        )
        val taspen54Calc = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = "2026-12-30",
                pensionType = PensionType.SENDIRI,
                pensionInstitution = com.example.domain.PensionInstitution.TASPEN,
                birthDateIso = "1972-12-30",
                salaryDigits = "5000000",
                plafondDigits = "50000000",
                blockMode = BlockMode.EMPTY
            ),
            tables = tables,
            config = config
        )
        assertTrue(taspen54Calc is CalculationOutcome.ValidationError)
        assertTrue((taspen54Calc as CalculationOutcome.ValidationError).message.contains("55 tahun"))

        assertNotNull(
            LoanCalculator.getInsuranceRule(
                type = PensionType.SENDIRI,
                birthIso = "1971-12-30",
                referenceIso = "2026-12-30",
                config = config,
                institution = com.example.domain.PensionInstitution.TASPEN
            )
        )

        // 7.2.1 Janda: 44y 11m rejected, 45y 0m allowed
        assertEquals(
            null,
            LoanCalculator.getInsuranceRule(
                type = PensionType.JANDA,
                birthIso = "1982-01-30",
                referenceIso = "2026-12-30",
                config = config
            )
        )
        val janda44Calc = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = "2026-12-30",
                pensionType = PensionType.JANDA,
                birthDateIso = "1982-01-30",
                salaryDigits = "5000000",
                plafondDigits = "50000000",
                blockMode = BlockMode.EMPTY
            ),
            tables = tables,
            config = config
        )
        assertTrue(janda44Calc is CalculationOutcome.ValidationError)
        assertTrue((janda44Calc as CalculationOutcome.ValidationError).message.contains("45 tahun"))

        assertNotNull(
            LoanCalculator.getInsuranceRule(
                type = PensionType.JANDA,
                birthIso = "1981-12-30",
                referenceIso = "2026-12-30",
                config = config
            )
        )

        // 7.3 Duda: 49 rejected, 50 allowed, 83 rejected
        assertEquals(
            null,
            LoanCalculator.getInsuranceRule(
                type = PensionType.DUDA,
                birthIso = "1977-12-30",
                referenceIso = "2026-12-30",
                config = config
            )
        )
        assertNotNull(
            LoanCalculator.getInsuranceRule(
                type = PensionType.DUDA,
                birthIso = "1976-12-30",
                referenceIso = "2026-12-30",
                config = config
            )
        )
        assertEquals(
            null,
            LoanCalculator.getInsuranceRule(
                type = PensionType.DUDA,
                birthIso = "1943-12-30",
                referenceIso = "2026-12-30",
                config = config
            )
        )
    }

    @Test
    fun latestPolicy_enforcesPlafondCapsTenorLimitsDsr90MikroH1AndMigration() {
        val config = com.example.domain.LoanFormulaConfig.DEFAULT
        val tables = com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES

        // Tiering Plafon Caps (Tables 10.1 & 10.2)
        assertEquals(500_000_000L, config.maxPlafondCapFor(PensionType.SENDIRI, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.REGULAR, 60))
        assertEquals(350_000_000L, config.maxPlafondCapFor(PensionType.SENDIRI, com.example.domain.LoanProgram.TAKE_OVER, com.example.domain.ProductTier.REGULAR, 65))
        assertEquals(300_000_000L, config.maxPlafondCapFor(PensionType.SENDIRI, com.example.domain.LoanProgram.TOP_UP, com.example.domain.ProductTier.REGULAR, 58))
        assertEquals(200_000_000L, config.maxPlafondCapFor(PensionType.SENDIRI, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.REGULAR, 72))
        assertEquals(200_000_000L, config.maxPlafondCapFor(PensionType.SENDIRI, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.PLATINUM, 75))
        assertEquals(75_000_000L, config.maxPlafondCapFor(PensionType.SENDIRI, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.PLATINUM_PLUS, 79))
        assertEquals(300_000_000L, config.maxPlafondCapFor(PensionType.JANDA, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.REGULAR, 68))
        assertEquals(200_000_000L, config.maxPlafondCapFor(PensionType.DUDA, com.example.domain.LoanProgram.TOP_UP, com.example.domain.ProductTier.REGULAR, 71))
        assertEquals(null, config.maxPlafondCapFor(PensionType.SENDIRI, com.example.domain.LoanProgram.MIKRO, com.example.domain.ProductTier.REGULAR, 60))

        // Platinum Plus plafond > 75jt rejected even if salary is huge
        val overCap = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = "2026-12-30",
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1947-12-30",
                salaryDigits = "20000000",
                plafondDigits = "80000000",
                ratePercentText = "1.75",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        )
        assertTrue(overCap is CalculationOutcome.ValidationError)

        // Platinum Plus DSR 90%: salary 5jt -> max installment 4.5jt
        // 75jt, 36 bln, 1.75% -> (75M*0.0175*36 + 75M)/36 = 3,395,833 (ok)
        // salary 3.6jt -> max 90% = 3.24jt -> PlafondExceeded with maxDsrPercent = 90.0!
        val overDsr90 = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = "2026-12-30",
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1947-12-30",
                salaryDigits = "3600000",
                inputMode = InputMode.MANUAL,
                manualTenorText = "36",
                plafondDigits = "75000000",
                ratePercentText = "1.75",
                manualInsuranceRateText = "28.25",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        )
        assertTrue(overDsr90 is CalculationOutcome.PlafondExceeded)
        assertEquals(90.0, (overDsr90 as CalculationOutcome.PlafondExceeded).maxDsrPercent, 0.001)

        // Tenor limits: Platinum 69, Platinum Plus 60, Duda Regular 180
        assertEquals(69, config.sendiriRules.platinum.maxTenorMonths)
        assertEquals(60, config.sendiriRules.platinumPlus.maxTenorMonths)
        assertEquals(180, config.dudaRules.regular.maxTenorMonths)

        // Mikro H-1 rule: remaining macro tenor 25 -> tenor 25 exceeds max 24
        val mikroOver = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = "2026-12-30",
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1966-01-01",
                salaryDigits = "5000000",
                loanProgram = com.example.domain.LoanProgram.MIKRO,
                remainingMacroTenorText = "25",
                inputMode = InputMode.MANUAL,
                manualTenorText = "25",
                plafondDigits = "20000000",
                ratePercentText = "1.45",
                manualInsuranceRateText = "1.357",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        )
        assertTrue(mikroOver is CalculationOutcome.TenorExceeded)
        assertEquals(24, (mikroOver as CalculationOutcome.TenorExceeded).maxTenor)
    }

    @Test
    fun policyRejections_stateExactReasonsForEveryViolationType() {
        val tables = com.example.domain.DefaultInsuranceTables.DEFAULT_TABLES
        val config = com.example.domain.LoanFormulaConfig.DEFAULT
        val ref = "2026-12-30"

        // 1. Janda age 44 -> rejected specifically for minimum 45 tahun (Regular)
        val janda44 = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.JANDA,
                birthDateIso = "1982-12-30", // exact 44 thn
                salaryDigits = "5000000",
                plafondDigits = "50000000",
                ratePercentText = "1.00",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Usia Belum Memenuhi Syarat", janda44.title)
        assertTrue(janda44.message.contains("45 tahun"))
        assertTrue(janda44.message.contains("Pensiun Janda"))

        // 2. Sendiri Asabri age 52 -> minimal 53 tahun
        val asabri52 = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                pensionInstitution = com.example.domain.PensionInstitution.ASABRI,
                birthDateIso = "1974-12-30", // exact 52 thn
                salaryDigits = "5000000",
                plafondDigits = "50000000",
                ratePercentText = "0.85",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Usia Belum Memenuhi Syarat", asabri52.title)
        assertTrue(asabri52.message.contains("Asabri"))
        assertTrue(asabri52.message.contains("53 tahun"))

        // 3. Sendiri Taspen age 54 -> minimal 55 tahun
        val taspen54 = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                pensionInstitution = com.example.domain.PensionInstitution.TASPEN,
                birthDateIso = "1972-12-30", // exact 54 thn
                salaryDigits = "5000000",
                plafondDigits = "50000000",
                ratePercentText = "0.85",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Usia Belum Memenuhi Syarat", taspen54.title)
        assertTrue(taspen54.message.contains("Taspen"))
        assertTrue(taspen54.message.contains("55 tahun"))

        // 4. Duda age 49 -> minimal 50 tahun
        val duda49 = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.DUDA,
                birthDateIso = "1977-12-30", // exact 49 thn
                salaryDigits = "5000000",
                plafondDigits = "50000000",
                ratePercentText = "1.00",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Usia Belum Memenuhi Syarat", duda49.title)
        assertTrue(duda49.message.contains("50 tahun"))

        // 5. Age 83 -> exceeds max entry age 82 tahun (Platinum Plus)
        val age83 = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1943-12-30", // exact 83 thn
                salaryDigits = "5000000",
                plafondDigits = "50000000",
                ratePercentText = "1.75",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Usia Melebihi Batas Maksimal", age83.title)
        assertTrue(age83.message.contains("82 tahun"))
        assertTrue(age83.message.contains("Platinum Plus"))

        // 6. Age 82 thn 6 bln -> rounded age hits 83 (maturity), exact message!
        val age82m6 = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1944-06-30", // 82 thn 6 bln -> rounded 83
                salaryDigits = "5000000",
                plafondDigits = "50000000",
                ratePercentText = "1.75",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Sisa Tenor / Asuransi Tidak Cukup", age82m6.title)
        assertTrue(age82m6.message.contains("83 tahun"))
        assertTrue(age82m6.message.contains("pembulatan"))

        // 7. Mikro on Platinum Plus -> rejected with explicit Platinum Plus unavailability reason
        val mikroPlatPlus = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1947-12-30", // 79 thn -> Platinum Plus
                loanProgram = com.example.domain.LoanProgram.MIKRO,
                salaryDigits = "5000000",
                plafondDigits = "30000000",
                ratePercentText = "1.55",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Program Tidak Tersedia", mikroPlatPlus.title)
        assertTrue(mikroPlatPlus.message.contains("Mikro"))
        assertTrue(mikroPlatPlus.message.contains("Platinum Plus"))

        // 8. Platinum age 74 tenor 65 -> binding source is INSURANCE_TABLE (row 60 - buffer 3 = 57)
        val plat74Over = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1952-12-30", // 74 thn -> Platinum, group 3 (rows 60, 72)
                salaryDigits = "10000000",
                inputMode = InputMode.MANUAL,
                manualTenorText = "65",
                plafondDigits = "50000000",
                ratePercentText = "1.15",
                manualInsuranceRateText = "29.677",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.TenorExceeded
        assertEquals(com.example.domain.TenorLimitSource.INSURANCE_TABLE, plat74Over.limitSource)
        assertEquals("Tenor Melebihi Tabel Asuransi", plat74Over.title)
        assertEquals(57, plat74Over.maxTenor)
        assertTrue(plat74Over.reason.contains("tabel asuransi"))
        assertTrue(plat74Over.reason.contains("60 bulan"))

        // 9. Platinum Plus age 77 tenor 61 -> binding source is PRODUCT_TIER_CAP (60 months)
        val platPlus77Over = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1949-12-30", // 77 thn -> Platinum Plus (default overlap)
                selectedTier = com.example.domain.ProductTier.PLATINUM_PLUS,
                salaryDigits = "10000000",
                inputMode = InputMode.MANUAL,
                manualTenorText = "61",
                plafondDigits = "50000000",
                ratePercentText = "1.75",
                manualInsuranceRateText = "30.175",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.TenorExceeded
        assertEquals(com.example.domain.TenorLimitSource.PRODUCT_TIER_CAP, platPlus77Over.limitSource)
        assertEquals("Tenor Melebihi Batas Produk", platPlus77Over.title)
        assertEquals(60, platPlus77Over.maxTenor)
        assertTrue(platPlus77Over.reason.contains("Platinum Plus"))
        assertTrue(platPlus77Over.reason.contains("60 bulan"))

        // 10. Mikro H-1 with remainingMacro = 20 and requested tenor 20 -> MIKRO_H_MINUS_1 (max 19)
        val mikroH1 = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1966-01-01", // 60 thn
                loanProgram = com.example.domain.LoanProgram.MIKRO,
                remainingMacroTenorText = "20",
                inputMode = InputMode.MANUAL,
                manualTenorText = "20",
                salaryDigits = "5000000",
                plafondDigits = "20000000",
                ratePercentText = "1.45",
                manualInsuranceRateText = "1.357",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.TenorExceeded
        assertEquals(com.example.domain.TenorLimitSource.MIKRO_H_MINUS_1, mikroH1.limitSource)
        assertEquals("Tenor Mikro Melebihi H-1", mikroH1.title)
        assertEquals(19, mikroH1.maxTenor)
        assertTrue(mikroH1.reason.contains("H-1"))

        // 11. Mikro with remainingMacro = 1 -> rejected because minimum is 2 months
        val mikroTooShort = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1966-01-01",
                loanProgram = com.example.domain.LoanProgram.MIKRO,
                remainingMacroTenorText = "1",
                inputMode = InputMode.MANUAL,
                manualTenorText = "1",
                salaryDigits = "5000000",
                plafondDigits = "10000000",
                ratePercentText = "1.45",
                manualInsuranceRateText = "0.703",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Tenor Mikro Tidak Memenuhi", mikroTooShort.title)
        assertTrue(mikroTooShort.message.contains("2 bulan"))

        // 12. Tiering Plafon Cap: Sendiri Regular age 65 Take Over 400jt -> max 350.000.000
        val capTakeOver = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                loanProgram = com.example.domain.LoanProgram.TAKE_OVER,
                birthDateIso = "1961-12-30", // 65 thn
                salaryDigits = "20000000",
                plafondDigits = "400000000",
                ratePercentText = "0.80",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Plafond Melebihi Tiering Usia", capTakeOver.title)
        assertTrue(capTakeOver.message.contains("61–70 thn"))
        assertTrue(capTakeOver.message.contains("Take Over"))
        assertTrue(capTakeOver.message.contains("350.000.000"))

        // 13. Tiering Plafon Cap: Sendiri Regular age 58 Top Up 350jt -> max 300.000.000
        val capTopUp = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                loanProgram = com.example.domain.LoanProgram.TOP_UP,
                birthDateIso = "1968-12-30", // 58 thn
                salaryDigits = "20000000",
                plafondDigits = "350000000",
                ratePercentText = "1.10",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Plafond Melebihi Tiering Usia", capTopUp.title)
        assertTrue(capTopUp.message.contains("s/d 60 thn"))
        assertTrue(capTopUp.message.contains("Top Up"))
        assertTrue(capTopUp.message.contains("300.000.000"))

        // 14. DSR Platinum Plus 90% returns tierLabel, actualDsrPercent, and suggestedMaxPlafond
        val dsrPlatPlus = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1947-12-30", // 79 thn -> Platinum Plus
                salaryDigits = "3600000",
                inputMode = InputMode.MANUAL,
                manualTenorText = "36",
                plafondDigits = "75000000",
                ratePercentText = "1.75",
                manualInsuranceRateText = "28.25",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.PlafondExceeded
        assertEquals(90.0, dsrPlatPlus.maxDsrPercent, 0.001)
        assertEquals("Platinum Plus", dsrPlatPlus.tierLabel)
        assertTrue(dsrPlatPlus.actualDsrPercent > 90.0)
        assertTrue((dsrPlatPlus.suggestedMaxPlafond ?: 0L) in 1_000_000L..75_000_000L)

        // 15. Negative net disbursement returns clear title and breakdown
        val negNet = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = ref,
                pensionType = PensionType.SENDIRI,
                birthDateIso = "1966-01-01",
                salaryDigits = "5000000",
                inputMode = InputMode.MANUAL,
                manualTenorText = "24",
                plafondDigits = "20000000",
                takeoverDigits = "19500000",
                ratePercentText = "0.85",
                manualInsuranceRateText = "2.54",
                blockMode = BlockMode.EMPTY,
            ),
            tables = tables,
            config = config,
        ) as CalculationOutcome.ValidationError
        assertEquals("Terima Bersih Negatif", negNet.title)
        assertTrue(negNet.message.contains("Take Over"))
        assertTrue(negNet.message.contains("Asuransi"))
    }

    @Test
    fun welcomeVoice_extractsCleanFirstNameFromUsername() {
        assertEquals("Cendra", com.example.ui.WelcomeVoiceSpeaker.extractSpokenName("cendra070"))
        assertEquals("Siti", com.example.ui.WelcomeVoiceSpeaker.extractSpokenName("siti.rahma99"))
        assertEquals("Andi", com.example.ui.WelcomeVoiceSpeaker.extractSpokenName("ANDI_12"))
        assertEquals("Budi", com.example.ui.WelcomeVoiceSpeaker.extractSpokenName("  budi santoso  "))
        assertEquals("rekan", com.example.ui.WelcomeVoiceSpeaker.extractSpokenName("12345"))
    }
}


