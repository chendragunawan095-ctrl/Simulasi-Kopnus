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
        assertEquals(0.85, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.REGULAR)!!, 0.0001)
        assertEquals(1.00, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.TAKE_OVER, com.example.domain.ProductTier.PLATINUM)!!, 0.0001)
        assertEquals(1.75, config.resolveRatePercent(PensionType.SENDIRI, com.example.domain.LoanProgram.TOP_UP, com.example.domain.ProductTier.PLATINUM_PLUS)!!, 0.0001)
        assertEquals(0.99, config.resolveRatePercent(PensionType.JANDA, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.REGULAR)!!, 0.0001)
        assertEquals(1.10, config.resolveRatePercent(PensionType.DUDA, com.example.domain.LoanProgram.TAKE_OVER, com.example.domain.ProductTier.PLATINUM)!!, 0.0001)
        assertEquals(1.80, config.resolveRatePercent(PensionType.DUDA, com.example.domain.LoanProgram.NEW, com.example.domain.ProductTier.PLATINUM_PLUS)!!, 0.0001)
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

        // 7.2 Janda: 39y 8m rejected, 39y 9m allowed
        assertEquals(
            null,
            LoanCalculator.getInsuranceRule(
                type = PensionType.JANDA,
                birthIso = "1987-04-30",
                referenceIso = "2026-12-30",
                config = config
            )
        )
        val janda39y8mCalc = LoanCalculator.calculate(
            form = LoanFormState(
                printDateIso = "2026-12-30",
                pensionType = PensionType.JANDA,
                birthDateIso = "1987-04-30",
                salaryDigits = "5000000",
                plafondDigits = "50000000",
                blockMode = BlockMode.EMPTY
            ),
            tables = tables,
            config = config
        )
        assertTrue(janda39y8mCalc is CalculationOutcome.ValidationError)
        assertTrue((janda39y8mCalc as CalculationOutcome.ValidationError).message.contains("39 tahun 9 bulan"))

        assertNotNull(
            LoanCalculator.getInsuranceRule(
                type = PensionType.JANDA,
                birthIso = "1987-03-30",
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
    fun welcomeVoice_extractsCleanFirstNameFromUsername() {
        assertEquals("Cendra", com.example.ui.WelcomeVoiceSpeaker.extractSpokenName("cendra070"))
        assertEquals("Siti", com.example.ui.WelcomeVoiceSpeaker.extractSpokenName("siti.rahma99"))
        assertEquals("Andi", com.example.ui.WelcomeVoiceSpeaker.extractSpokenName("ANDI_12"))
        assertEquals("Budi", com.example.ui.WelcomeVoiceSpeaker.extractSpokenName("  budi santoso  "))
        assertEquals("rekan", com.example.ui.WelcomeVoiceSpeaker.extractSpokenName("12345"))
    }
}

