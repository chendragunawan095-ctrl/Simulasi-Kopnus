package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

object LoanCalculator {

    private val idLocale = Locale("id", "ID")
    private val rupiahFormat: NumberFormat
        get() = NumberFormat.getNumberInstance(idLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }

    private val rateFormat: DecimalFormat
        get() = DecimalFormat("0.000", DecimalFormatSymbols(idLocale))

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        return formatDateIso(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatDateIso(year: Int, month1Based: Int, day: Int): String =
        "%04d-%02d-%02d".format(Locale.US, year, month1Based, day)

    fun parseIsoDate(iso: String): Triple<Int, Int, Int>? {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y < 1900 || m !in 1..12 || d !in 1..31) return null
        val check = Calendar.getInstance().apply {
            isLenient = false
            clear()
            set(y, m - 1, d)
        }
        return try {
            check.time
            Triple(y, m, d)
        } catch (_: Exception) {
            null
        }
    }

    fun formatDateDisplay(iso: String): String {
        val (y, m, d) = parseIsoDate(iso) ?: return iso
        val months = listOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
        return "$d ${months[m - 1]} $y"
    }

    fun formatRupiah(amount: Double?): String =
        if (amount == null || !amount.isFinite()) "—"
        else rupiahFormat.format(amount.roundToLong())

    fun formatRupiahWithPrefix(amount: Double?): String =
        if (amount == null || !amount.isFinite()) "—"
        else "Rp ${formatRupiah(amount)}"

    fun formatInputMoney(digitsOnly: String): String {
        val clean = digitsOnly.filter { it.isDigit() }
        if (clean.isEmpty()) return ""
        val value = clean.toLongOrNull() ?: return clean
        return "Rp. ${rupiahFormat.format(value)}"
    }

    fun extractDigits(raw: String): String = raw.filter { it.isDigit() }

    /**
     * Maps a count of digits before the cursor back to its exact character index
     * inside a formatted Rupiah string such as "Rp. 1.250.000".
     */
    fun computeMoneyCursorOffset(formatted: String, digitsBeforeCursor: Int): Int {
        if (formatted.isEmpty() || digitsBeforeCursor <= 0) return if (formatted.isEmpty()) 0 else {
            // Even when digitsBeforeCursor == 0 on a non-empty money field, place cursor right after "Rp. "
            formatted.indexOfFirst { it.isDigit() }.takeIf { it >= 0 } ?: 0
        }
        var seen = 0
        for (i in formatted.indices) {
            if (formatted[i].isDigit()) {
                seen++
                if (seen == digitsBeforeCursor) {
                    return i + 1
                }
            }
        }
        return formatted.length
    }

    fun parseMoney(digitsOrFormatted: String): Double? {
        val clean = extractDigits(digitsOrFormatted)
        if (clean.isEmpty()) return null
        return clean.toDoubleOrNull()
    }

    /**
     * Parses percentage inputs safely so values like "0.750", "0,75", or "12.620"
     * are ALWAYS interpreted as decimals (never mistakenly treated as thousands).
     */
    fun parsePercent(raw: String): Double? {
        var s = raw.trim()
            .replace(" ", "")
            .replace("%", "")
            .replace("Rp", "", ignoreCase = true)
        if (s.isEmpty()) return null
        val hasDot = s.contains('.')
        val hasComma = s.contains(',')
        s = when {
            hasDot && hasComma -> {
                val dec = if (s.lastIndexOf('.') > s.lastIndexOf(',')) '.' else ','
                val thou = if (dec == '.') ',' else '.'
                val noThou = s.replace(thou.toString(), "")
                if (dec == ',') noThou.replace(',', '.') else noThou
            }
            hasComma -> {
                if (s.count { it == ',' } > 1) return null
                s.replace(',', '.')
            }
            hasDot -> {
                if (s.count { it == '.' } > 1) return null
                s
            }
            else -> s
        }
        val n = s.toDoubleOrNull() ?: return null
        return if (n.isFinite()) n else null
    }

    fun formatRate(rate: Double): String = rateFormat.format(rate)

    fun formatAdminRate(rate: Double): String {
        val rounded = kotlin.math.round(rate * 100.0) / 100.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            DecimalFormat("0.##", DecimalFormatSymbols(idLocale)).format(rounded)
        }
    }

    /**
     * Solves for the maximum allowable plafond whose flat monthly installment stays
     * within 95% of net salary, rounded DOWN to nearest Rp 100.000 (or Rp 1.000 if smaller).
     */
    fun calculateMaxPlafond(
        salary: Double,
        tenorMonths: Int,
        interestRatePercent: Double,
        maxDsrRatio: Double = MAX_DSR_RATIO,
    ): Long? {
        if (salary <= 0.0 || tenorMonths <= 0 || interestRatePercent < 0.0) return null
        val maxInstallment = salary * maxDsrRatio
        val divisor = 1.0 + (interestRatePercent / 100.0) * tenorMonths.toDouble()
        if (divisor <= 0.0) return null
        val rawMax = (maxInstallment * tenorMonths.toDouble()) / divisor
        if (!rawMax.isFinite() || rawMax < 1000.0) return null
        val step = if (rawMax >= 100_000.0) 100_000.0 else 1_000.0
        return (kotlin.math.floor(rawMax / step) * step).toLong()
    }

    /**
     * Builds up to 4 side-by-side tenor comparison scenarios descending from the applicant's
     * max allowable tenor, using exact insurance table rates for each tenor.
     */
    fun generateTenorScenarios(
        form: LoanFormState,
        tables: InsuranceTableMap,
        adminRatePercent: Double = DEFAULT_ADMIN_RATE_PERCENT,
        config: LoanFormulaConfig = LoanFormulaConfig.DEFAULT,
    ): List<TenorScenario> {
        val refDate = form.printDateIso.ifBlank { todayIso() }
        if (form.birthDateIso.isBlank()) return emptyList()
        val rule = getInsuranceRule(
            type = form.pensionType,
            birthIso = form.birthDateIso,
            referenceIso = refDate,
            tables = tables,
            config = config,
            preferredTier = form.selectedTier,
            institution = form.pensionInstitution,
        ) ?: return emptyList()

        val salary = parseMoney(form.salaryDigits) ?: return emptyList()
        val plafond = parseMoney(form.plafondDigits) ?: return emptyList()
        val interestRate = parsePercent(form.ratePercentText) ?: return emptyList()
        if (salary <= 0.0 || plafond <= 0.0 || interestRate < 0.0) return emptyList()

        val maxTenor = rule.transactionMaxTenor
        val candidateTenors = buildList {
            add(maxTenor)
            val milestones = listOf(180, 144, 120, 96, 84, 72, 60, 48, 36, 24, 12)
            for (m in milestones) {
                if (m < maxTenor && maxTenor - m >= 9) {
                    if (size == 1 || (last() - m) >= 12) {
                        add(m)
                    }
                }
                if (size >= 4) break
            }
        }

        val groupRates = tables[form.pensionType]?.get(rule.group.index).orEmpty()
        val takeover = if (form.takeoverDigits.isBlank()) 0.0 else (parseMoney(form.takeoverDigits) ?: 0.0)
        val stamp = if (form.stampDigits.isBlank()) 0.0 else (parseMoney(form.stampDigits) ?: 0.0)
        val maxInstallment = salary * config.maxDsrRatio
        val blockMode = form.blockMode ?: BlockMode.AUTO
        val manualBlock = parseMoney(form.manualBlockDigits) ?: 0.0

        return candidateTenors.map { tenor ->
            val insRate = if (tenor == maxTenor) {
                rule.ratePercent
            } else {
                val sortedKeys = groupRates.keys.sorted()
                val matchKey = sortedKeys.firstOrNull { it >= tenor } ?: sortedKeys.lastOrNull() ?: rule.referenceTenor
                groupRates[matchKey] ?: rule.ratePercent
            }
            val installment = ((plafond * (interestRate / 100.0) * tenor) + plafond) / tenor
            val blockAmt: Double? = when (blockMode) {
                BlockMode.AUTO -> installment * config.defaultBlockMonths.toDouble()
                BlockMode.EMPTY -> null
                BlockMode.MANUAL -> manualBlock
            }
            val insAmt = plafond * (insRate / 100.0)
            val admAmt = plafond * (adminRatePercent / 100.0)
            val totalDed = takeover + (blockAmt ?: 0.0) + insAmt + admAmt + stamp
            val net = plafond - totalDed
            val remaining = salary - installment

            TenorScenario(
                tenorMonths = tenor,
                isMaxTenor = tenor == maxTenor,
                insuranceRatePercent = insRate,
                installment = installment,
                insuranceAmount = insAmt,
                adminRatePercent = adminRatePercent,
                adminAmount = admAmt,
                blockAmount = blockAmt,
                totalDeductions = totalDed,
                netDisbursement = net,
                remainingSalary = remaining,
                dsrPercent = (installment / salary) * 100.0,
                isOverLimit = installment > maxInstallment,
                isNegativeNet = net < 0.0
            )
        }
    }

    fun calculateAge(birthIso: String, referenceIso: String = todayIso()): AgeBreakdown? {
        val (by, bm, bd) = parseIsoDate(birthIso) ?: return null
        val (ry, rm, rd) = parseIsoDate(referenceIso) ?: parseIsoDate(todayIso()) ?: return null

        val bornCal = Calendar.getInstance().apply {
            clear()
            set(by, bm - 1, bd)
        }
        val refCal = Calendar.getInstance().apply {
            clear()
            set(ry, rm - 1, rd)
        }
        if (bornCal.after(refCal)) return null

        var years = ry - by
        var months = rm - bm
        var days = rd - bd
        if (days < 0) {
            months -= 1
            val prevMonthCal = Calendar.getInstance().apply {
                clear()
                set(ry, rm - 1, 1)
                add(Calendar.MONTH, -1)
            }
            days += prevMonthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        if (months < 0) {
            years -= 1
            months += 12
        }
        return AgeBreakdown(years = years, months = months, days = days)
    }

    /**
     * Exact Kopnuspos rule (driven by configurable [config]):
     * - Classifies Regular / Platinum / Platinum Plus by entry age (7.1–7.3).
     *   Overlap ages (77–78) allow choosing either Platinum or Platinum Plus.
     * - Insurance age rounds up 1 year when extra months >= config.ageRoundingMonths (default 5).
     * - Reference tenor = (targetAge - roundedAge) * 12, capped at tier max tenor.
     * - Transaction max tenor = min(referenceTenor, tierMaxTenor) - bufferMonths.
     */
    fun getInsuranceRule(
        type: PensionType,
        birthIso: String,
        referenceIso: String = todayIso(),
        tables: InsuranceTableMap = DefaultInsuranceTables.DEFAULT_TABLES,
        config: LoanFormulaConfig = LoanFormulaConfig.DEFAULT,
        preferredTier: ProductTier? = null,
        institution: PensionInstitution = PensionInstitution.ASABRI,
    ): InsuranceRule? {
        val age = calculateAge(birthIso, referenceIso) ?: return null
        val eligible = config.eligibleTiers(type, age.years, age.months, institution)
        if (eligible.isEmpty()) return null

        val tier = config.resolveTier(type, age.years, preferredTier, age.months, institution)
        val tierRule = config.rulesFor(type).ruleFor(tier)
        val isPlatinumPlus = tier == ProductTier.PLATINUM_PLUS
        val targetAge = tierRule.targetAgeYears

        val roundedAge = age.roundedAgeFor(config.ageRoundingMonths)
        val group = DefaultInsuranceTables.AGE_GROUPS.firstOrNull {
            roundedAge in it.minAge..it.maxAge
        } ?: return null

        val remaining = (targetAge - roundedAge) * 12
        val minNeeded = tierRule.bufferMonths + 1
        if (remaining < minNeeded) return null

        val maxReferenceTenor = min(remaining, tierRule.maxTenorMonths)
        val rows = tables[type]?.get(group.index).orEmpty()
        val eligibleTenors = rows.keys.filter { it <= maxReferenceTenor }.sortedDescending()
        val referenceTenor = eligibleTenors.firstOrNull() ?: return null
        val ratePercent = rows[referenceTenor] ?: return null

        val baseMax = min(referenceTenor, tierRule.maxTenorMonths)
        if (baseMax < minNeeded) return null
        val transactionMax = max(0, baseMax - tierRule.bufferMonths)

        return InsuranceRule(
            group = group,
            targetAge = targetAge,
            insuranceReferenceAge = targetAge,
            roundedAge = roundedAge,
            isPlatinumPlus = isPlatinumPlus,
            remainingMonths = remaining,
            referenceTenor = referenceTenor,
            baseMaxTenor = baseMax,
            transactionMaxTenor = transactionMax,
            ratePercent = ratePercent,
            productTier = tier,
            eligibleTiers = eligible,
            bufferMonths = tierRule.bufferMonths,
        )
    }

    fun computeLivePreview(
        form: LoanFormState,
        tables: InsuranceTableMap,
        config: LoanFormulaConfig = LoanFormulaConfig.DEFAULT,
    ): LivePreview {
        val salary = parseMoney(form.salaryDigits)
        val plafond = parseMoney(form.plafondDigits)
        val rate = parsePercent(form.ratePercentText)
        val refDate = form.printDateIso.ifBlank { todayIso() }
        val rule = if (form.birthDateIso.isNotBlank()) {
            getInsuranceRule(
                type = form.pensionType,
                birthIso = form.birthDateIso,
                referenceIso = refDate,
                tables = tables,
                config = config,
                preferredTier = form.selectedTier,
                institution = form.pensionInstitution,
            )
        } else null

        val tenor = if (form.inputMode == InputMode.AUTO) {
            rule?.transactionMaxTenor
        } else {
            form.manualTenorText.trim().toIntOrNull()
        }

        if (salary == null || salary <= 0 || plafond == null || plafond <= 0 ||
            rate == null || rate < 0 || tenor == null || tenor <= 0
        ) {
            return LivePreview(null, salary?.times(config.maxDsrRatio), null, null, false)
        }

        val maxInstallment = salary * config.maxDsrRatio
        val installment = ((plafond * (rate / 100.0) * tenor) + plafond) / tenor
        val remaining = salary - installment
        val dsr = (installment / salary).toFloat()
        return LivePreview(
            installment = installment,
            maxInstallment = maxInstallment,
            remainingSalary = remaining,
            dsrRatio = dsr,
            isOverLimit = installment > maxInstallment
        )
    }

    fun calculate(
        form: LoanFormState,
        tables: InsuranceTableMap,
        adminRatePercent: Double = DEFAULT_ADMIN_RATE_PERCENT,
        config: LoanFormulaConfig = LoanFormulaConfig.DEFAULT,
    ): CalculationOutcome {
        val blockMode = form.blockMode
            ?: return CalculationOutcome.ValidationError("Pilih mode blokir angsuran terlebih dahulu.")

        val refDate = form.printDateIso.ifBlank { todayIso() }
        if (form.birthDateIso.isBlank()) {
            return CalculationOutcome.ValidationError("Masukkan tanggal lahir pensiunan terlebih dahulu.")
        }
        val age = calculateAge(form.birthDateIso, refDate)
            ?: return CalculationOutcome.ValidationError("Tanggal lahir tidak valid atau melebihi tanggal cetak.")

        val rule = getInsuranceRule(
            type = form.pensionType,
            birthIso = form.birthDateIso,
            referenceIso = refDate,
            tables = tables,
            config = config,
            preferredTier = form.selectedTier,
            institution = form.pensionInstitution,
        ) ?: return CalculationOutcome.ValidationError(
            config.entryAgeValidationMessage(form.pensionType, age, form.pensionInstitution)
        )

        if (!config.isProgramAvailable(form.loanProgram, rule.productTier)) {
            return CalculationOutcome.ValidationError(
                "Program ${form.loanProgram.label} tidak tersedia untuk tier ${rule.productTier.label}."
            )
        }

        val salary = parseMoney(form.salaryDigits)
        val plafond = parseMoney(form.plafondDigits)
        val ratePercent = parsePercent(form.ratePercentText)
        val tenor = if (form.inputMode == InputMode.AUTO) {
            rule.transactionMaxTenor
        } else {
            form.manualTenorText.trim().toIntOrNull()
        }
        val insRatePercent = if (form.inputMode == InputMode.AUTO) {
            rule.ratePercent
        } else {
            parsePercent(form.manualInsuranceRateText)
        }

        if (salary == null || salary <= 0.0) {
            return CalculationOutcome.ValidationError("Gaji bersih harus diisi dan lebih dari Rp 0.")
        }
        if (plafond == null || plafond <= 0.0) {
            return CalculationOutcome.ValidationError("Plafond pinjaman harus diisi dan lebih dari Rp 0.")
        }
        if (tenor == null || tenor <= 0) {
            return CalculationOutcome.ValidationError("Jangka waktu (tenor) harus berupa bilangan bulat lebih dari 0.")
        }
        if (ratePercent == null || ratePercent < 0.0) {
            return CalculationOutcome.ValidationError("Bunga per bulan (%) tidak valid dan tidak boleh negatif.")
        }
        if (insRatePercent == null || insRatePercent < 0.0) {
            return CalculationOutcome.ValidationError("Rate asuransi (%) tidak valid dan tidak boleh negatif.")
        }

        if (tenor > rule.transactionMaxTenor) {
            return CalculationOutcome.TenorExceeded(
                requestedTenor = tenor,
                maxTenor = rule.transactionMaxTenor,
                targetAge = rule.targetAge,
                isPlatinumPlus = rule.isPlatinumPlus
            )
        }

        val maxInstallment = salary * config.maxDsrRatio
        val installment = ((plafond * (ratePercent / 100.0) * tenor) + plafond) / tenor
        if (installment > maxInstallment) {
            return CalculationOutcome.PlafondExceeded(installment = installment, maxInstallment = maxInstallment)
        }

        val blockAmount: Double? = when (blockMode) {
            BlockMode.AUTO -> installment * config.defaultBlockMonths.toDouble()
            BlockMode.EMPTY -> null
            BlockMode.MANUAL -> {
                val parsed = parseMoney(form.manualBlockDigits)
                    ?: return CalculationOutcome.ValidationError("Isi nominal blokir manual dengan angka 0 atau lebih.")
                if (parsed < 0.0) {
                    return CalculationOutcome.ValidationError("Nominal blokir manual tidak boleh negatif.")
                }
                parsed
            }
        }

        val takeover = if (form.takeoverDigits.isBlank()) 0.0 else (parseMoney(form.takeoverDigits) ?: -1.0)
        val stamp = if (form.stampDigits.isBlank()) 0.0 else (parseMoney(form.stampDigits) ?: -1.0)
        if (takeover < 0.0 || stamp < 0.0) {
            return CalculationOutcome.ValidationError("Nilai Take Over dan Materai tidak boleh negatif.")
        }

        val insuranceAmount = plafond * (insRatePercent / 100.0)
        val adminAmount = plafond * (adminRatePercent / 100.0)
        val totalDeductions = takeover + (blockAmount ?: 0.0) + insuranceAmount + adminAmount + stamp
        val netDisbursement = plafond - totalDeductions

        if (netDisbursement < 0.0) {
            return CalculationOutcome.ValidationError(
                "Total potongan (Rp ${formatRupiah(totalDeductions)}) melebihi plafond sehingga terima bersih negatif. Periksa Take Over, blokir, asuransi, administrasi, dan materai."
            )
        }

        val remainingSalary = salary - installment

        return CalculationOutcome.Success(
            SimulationResult(
                officerName = form.officerName.trim(),
                printDateIso = refDate,
                pensionType = form.pensionType,
                inputMode = form.inputMode,
                blockMode = blockMode,
                customerName = form.customerName.trim(),
                nopen = form.nopen.trim(),
                office = form.office.trim(),
                phone = form.phone.trim(),
                birthDateIso = form.birthDateIso,
                ageText = age.displayText,
                ageYears = age.years,
                isPlatinumPlus = rule.isPlatinumPlus,
                targetAge = rule.targetAge,
                insuranceAgeGroup = rule.group.label,
                insuranceReferenceTenor = rule.referenceTenor,
                maxTenorAllowed = rule.transactionMaxTenor,
                salary = salary,
                plafond = plafond,
                tenorMonths = tenor,
                interestRatePercent = ratePercent,
                insuranceRatePercent = insRatePercent,
                takeover = takeover,
                blockAmount = blockAmount,
                insuranceAmount = insuranceAmount,
                adminRatePercent = adminRatePercent,
                adminAmount = adminAmount,
                stampAmount = stamp,
                totalDeductions = totalDeductions,
                netDisbursement = netDisbursement,
                installment = installment,
                remainingSalary = remainingSalary,
                maxInstallment = maxInstallment,
                loanProgramLabel = form.loanProgram.label,
                productTierLabel = rule.productTier.label,
                isPromoRate = form.rateMode == RateMode.PROMO,
                pensionInstitutionLabel = if (form.pensionType == PensionType.SENDIRI) form.pensionInstitution.label else "",
            )
        )
    }

    fun buildQrPayload(result: SimulationResult): String = buildString {
        appendLine("KOPNUSPOS SIMULASI")
        appendLine("Nama: ${result.customerName}")
        if (result.nopen.isNotBlank()) appendLine("Nopen: ${result.nopen}")
        appendLine("Tanggal: ${result.printDateIso}")
        appendLine("Jenis: ${result.pensionType.label}${if (result.isPlatinumPlus) " (Platinum Plus)" else ""}")
        appendLine("Plafon: ${result.plafond.roundToLong()}")
        appendLine("Tenor: ${result.tenorMonths} bulan")
        appendLine("Angsuran: ${result.installment.roundToLong()}")
        appendLine("Asuransi: ${result.insuranceAmount.roundToLong()}")
        appendLine("Potongan: ${result.totalDeductions.roundToLong()}")
        appendLine("Terima bersih: ${result.netDisbursement.roundToLong()}")
        appendLine("Sisa gaji: ${result.remainingSalary.roundToLong()}")
        append("AO: ${result.officerName}")
    }

    fun buildWhatsAppMessage(result: SimulationResult): String = buildString {
        appendLine("*SIMULASI PINJAMAN PENSIUNAN*")
        appendLine("*KOPNUSPOS*")
        appendLine("Jenis: ${result.pensionType.label}${if (result.isPlatinumPlus) " (Platinum Plus)" else ""}")
        appendLine("Nama: ${result.customerName.ifBlank { "-" }}")
        appendLine("Nopen: ${result.nopen.ifBlank { "-" }}")
        appendLine("Usia: ${result.ageText}")
        appendLine("Gaji Bersih: Rp ${formatRupiah(result.salary)}")
        appendLine("Plafond: Rp ${formatRupiah(result.plafond)}")
        appendLine("Tenor: ${result.tenorMonths} bulan")
        appendLine("Angsuran: Rp ${formatRupiah(result.installment)}")
        appendLine("Asuransi (${formatRate(result.insuranceRatePercent)}%): Rp ${formatRupiah(result.insuranceAmount)}")
        appendLine("Administrasi (${formatAdminRate(result.adminRatePercent)}%): Rp ${formatRupiah(result.adminAmount)}")
        appendLine("Total Potongan: Rp ${formatRupiah(result.totalDeductions)}")
        appendLine("*Terima Bersih: Rp ${formatRupiah(result.netDisbursement)}*")
        appendLine("Sisa Gaji: Rp ${formatRupiah(result.remainingSalary)}")
        appendLine("AO: ${result.officerName.ifBlank { "-" }}")
        append("Mengikuti ketentuan resmi KOPNUSPOS.")
    }.uppercase(Locale.forLanguageTag("id-ID"))

    val REPORT_NOTES: List<String> = listOf(
        "1. Untuk pelunasan lepas di kemudian hari dapat mengikuti ketentuan yang berlaku (mendaftar pelunasan lepas dahulu di kantor Koperasi Nusantara Pos Cab Muara Bungo dan mengikuti ketentuan pinalty sesuai dengan ketentuan yang berlaku saat itu).",
        "2. Perhitungan menggunakan sistem bunga flat.",
        "3. Perincian pinjaman ini dibuat 2 rangkap asli yang bunyinya sama, satu untuk arsip kreditur dan satunya untuk arsip debitur.",
        "4. Pinjaman ini bisa direhap/TopUp sewaktu-waktu tanpa harus menunggu pinjaman lamanya lunas.",
        "5. Gaji dimohon tetap diambil tiap bulannya, untuk menghindari tunggakan angsuran.",
        "6. Jika debitur/nasabah tidak panjang umur, dimohon untuk secepatnya melapor ke kantor KopNusPos/Kantor Pos terdekat."
    )
}
