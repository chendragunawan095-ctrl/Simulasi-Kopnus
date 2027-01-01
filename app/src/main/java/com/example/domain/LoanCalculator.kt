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
     * within the active tier DSR ratio (95% Regular/Platinum, 90% Platinum Plus),
     * capped by [tierPlafondCap] from Tables 10.1 & 10.2, rounded DOWN to nearest Rp 100.000.
     */
    fun calculateMaxPlafond(
        salary: Double,
        tenorMonths: Int,
        interestRatePercent: Double,
        maxDsrRatio: Double = MAX_DSR_RATIO,
        tierPlafondCap: Long? = null,
    ): Long? {
        if (salary <= 0.0 || tenorMonths <= 0 || interestRatePercent < 0.0) return null
        val maxInstallment = salary * maxDsrRatio
        val divisor = 1.0 + (interestRatePercent / 100.0) * tenorMonths.toDouble()
        if (divisor <= 0.0) return null
        val rawMax = (maxInstallment * tenorMonths.toDouble()) / divisor
        if (!rawMax.isFinite() || rawMax < 1000.0) return null
        val step = if (rawMax >= 100_000.0) 100_000.0 else 1_000.0
        val dsrMax = (kotlin.math.floor(rawMax / step) * step).toLong()
        return if (tierPlafondCap != null && tierPlafondCap > 0L) min(dsrMax, tierPlafondCap) else dsrMax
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
        val activeDsrPercent = config.maxDsrPercentFor(rule.productTier)
        val maxInstallment = salary * config.maxDsrRatioFor(rule.productTier)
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
                isNegativeNet = net < 0.0,
                maxDsrPercent = activeDsrPercent,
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
        val tenorLimitSource = when {
            tierRule.maxTenorMonths <= remaining && tierRule.maxTenorMonths <= referenceTenor ->
                TenorLimitSource.PRODUCT_TIER_CAP
            referenceTenor < maxReferenceTenor ->
                TenorLimitSource.INSURANCE_TABLE
            else ->
                TenorLimitSource.AGE_MATURITY
        }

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
            tierMaxTenorCap = tierRule.maxTenorMonths,
            tenorLimitSource = tenorLimitSource,
        )
    }

    /**
     * Builds an exact, AO-friendly Indonesian explanation for why a requested tenor was rejected.
     */
    fun describeTenorLimitReason(
        pensionType: PensionType,
        rule: InsuranceRule,
        effectiveMaxTenor: Int,
        requestedTenor: Int,
        source: TenorLimitSource,
        remainingMacroMonths: Int? = null,
        isAutoMode: Boolean = false,
    ): String {
        val maturityText = if (rule.bufferMonths > 0) {
            val totalM = rule.targetAge * 12 - rule.bufferMonths
            "${totalM / 12} tahun ${totalM % 12} bulan"
        } else {
            "${rule.targetAge} tahun"
        }
        val baseReason = when (source) {
            TenorLimitSource.MIKRO_H_MINUS_1 -> {
                val rem = remainingMacroMonths ?: (effectiveMaxTenor + 1)
                "Tenor $requestedTenor bulan melebihi ketentuan produk Mikro: maksimal H-1 bulan dari sisa jangka waktu Makro ($rem − 1 = $effectiveMaxTenor bulan)."
            }
            TenorLimitSource.PRODUCT_TIER_CAP -> {
                val bufferNote = if (rule.bufferMonths > 0) {
                    " (plafon tenor ${rule.tierMaxTenorCap} bln − buffer ${rule.bufferMonths} bln = $effectiveMaxTenor bln)"
                } else {
                    ""
                }
                "Tenor $requestedTenor bulan melebihi batas maksimal tenor produk ${rule.productTier.label} (${pensionType.label}) yaitu $effectiveMaxTenor bulan$bufferNote."
            }
            TenorLimitSource.INSURANCE_TABLE -> {
                val limitContext = if (rule.tierMaxTenorCap < rule.remainingMonths) {
                    "batas tenor produk ${rule.productTier.label} ${rule.tierMaxTenorCap} bulan"
                } else {
                    "sisa usia hingga ${rule.targetAge} tahun (${rule.remainingMonths} bulan)"
                }
                val bufferNote = if (rule.bufferMonths > 0) {
                    ", dikurangi buffer ${rule.bufferMonths} bulan → maks. $effectiveMaxTenor bulan"
                } else {
                    " → maks. $effectiveMaxTenor bulan"
                }
                "Tenor $requestedTenor bulan melebihi tenor acuan tertinggi yang tersedia pada tabel asuransi ${pensionType.label} kelompok usia ${rule.group.label} di bawah $limitContext (${rule.referenceTenor} bulan$bufferNote)."
            }
            TenorLimitSource.AGE_MATURITY -> {
                val bufferNote = if (rule.bufferMonths > 0) {
                    "sisa bruto ${rule.remainingMonths} bln − buffer ${rule.bufferMonths} bln = $effectiveMaxTenor bln"
                } else {
                    "sisa ${rule.remainingMonths} bln = $effectiveMaxTenor bln"
                }
                "Tenor $requestedTenor bulan melebihi batas usia jatuh tempo ${rule.productTier.label} ($maturityText). Dari usia pembulatan ${rule.roundedAge} tahun: $bufferNote."
            }
        }
        return if (source == TenorLimitSource.MIKRO_H_MINUS_1 && isAutoMode) {
            "$baseReason Ubah ke mode Input Manual lalu isi tenor maksimal $effectiveMaxTenor bulan."
        } else {
            "$baseReason Harap kurangi tenor maksimal $effectiveMaxTenor bulan."
        }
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

        val age = if (form.birthDateIso.isNotBlank()) calculateAge(form.birthDateIso, refDate) else null
        val activeTier = rule?.productTier ?: form.selectedTier ?: ProductTier.REGULAR
        val activeDsrPercent = config.maxDsrPercentFor(activeTier)
        val activeDsrRatio = config.maxDsrRatioFor(activeTier)
        val maxPlafondCap = if (age != null) {
            config.maxPlafondCapFor(form.pensionType, form.loanProgram, activeTier, age.years)
        } else null
        val plafondCapLabel = if (age != null) {
            config.plafondCapDescription(form.pensionType, form.loanProgram, activeTier, age.years)
        } else ""
        val isOverCap = maxPlafondCap != null && plafond != null && plafond > maxPlafondCap.toDouble()

        val tenor = if (form.inputMode == InputMode.AUTO) {
            rule?.transactionMaxTenor
        } else {
            form.manualTenorText.trim().toIntOrNull()
        }

        if (salary == null || salary <= 0 || plafond == null || plafond <= 0 ||
            rate == null || rate < 0 || tenor == null || tenor <= 0
        ) {
            return LivePreview(
                installment = null,
                maxInstallment = salary?.times(activeDsrRatio),
                remainingSalary = null,
                dsrRatio = null,
                isOverLimit = false,
                maxDsrPercent = activeDsrPercent,
                maxPlafondCap = maxPlafondCap,
                isOverPlafondCap = isOverCap,
                plafondCapLabel = plafondCapLabel,
                tierLabel = activeTier.label,
            )
        }

        val maxInstallment = salary * activeDsrRatio
        val installment = ((plafond * (rate / 100.0) * tenor) + plafond) / tenor
        val remaining = salary - installment
        val dsr = (installment / salary).toFloat()
        return LivePreview(
            installment = installment,
            maxInstallment = maxInstallment,
            remainingSalary = remaining,
            dsrRatio = dsr,
            isOverLimit = installment > maxInstallment,
            maxDsrPercent = activeDsrPercent,
            maxPlafondCap = maxPlafondCap,
            isOverPlafondCap = isOverCap,
            plafondCapLabel = plafondCapLabel,
            tierLabel = activeTier.label,
        )
    }

    fun calculate(
        form: LoanFormState,
        tables: InsuranceTableMap,
        adminRatePercent: Double = DEFAULT_ADMIN_RATE_PERCENT,
        config: LoanFormulaConfig = LoanFormulaConfig.DEFAULT,
    ): CalculationOutcome {
        val blockMode = form.blockMode
            ?: return CalculationOutcome.ValidationError(
                message = "Pilih mode blokir angsuran terlebih dahulu (Otomatis, Kosongkan, atau Manual).",
                title = "Mode Blokir Belum Dipilih",
            )

        val refDate = form.printDateIso.ifBlank { todayIso() }
        if (form.birthDateIso.isBlank()) {
            return CalculationOutcome.ValidationError(
                message = "Masukkan tanggal lahir pensiunan terlebih dahulu agar usia, produk, dan tenor maksimal dapat divalidasi.",
                title = "Tanggal Lahir Kosong",
            )
        }
        val age = calculateAge(form.birthDateIso, refDate)
            ?: return CalculationOutcome.ValidationError(
                message = "Tanggal lahir tidak valid atau melebihi tanggal cetak simulasi.",
                title = "Tanggal Lahir Tidak Valid",
            )

        val rule = getInsuranceRule(
            type = form.pensionType,
            birthIso = form.birthDateIso,
            referenceIso = refDate,
            tables = tables,
            config = config,
            preferredTier = form.selectedTier,
            institution = form.pensionInstitution,
        ) ?: return CalculationOutcome.ValidationError(
            message = config.entryAgeValidationMessage(
                type = form.pensionType,
                age = age,
                institution = form.pensionInstitution,
                preferredTier = form.selectedTier,
                tables = tables,
            ),
            title = config.entryAgeValidationTitle(form.pensionType, age, form.pensionInstitution),
        )

        if (!config.isProgramAvailable(form.loanProgram, rule.productTier)) {
            return CalculationOutcome.ValidationError(
                message = if (form.loanProgram == LoanProgram.MIKRO && rule.productTier == ProductTier.PLATINUM_PLUS) {
                    "Program Mikro hanya tersedia untuk produk Regular dan Platinum (tidak tersedia pada Platinum Plus). Silakan pilih program New, Take Over, atau Top Up."
                } else {
                    "Program ${form.loanProgram.label} tidak tersedia untuk produk ${rule.productTier.label}."
                },
                title = "Program Tidak Tersedia",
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
            return CalculationOutcome.ValidationError(
                message = "Gaji bersih pensiunan harus diisi dan lebih dari Rp 0 untuk menghitung batas DSR.",
                title = "Gaji Bersih Belum Valid",
            )
        }
        if (plafond == null || plafond <= 0.0) {
            return CalculationOutcome.ValidationError(
                message = "Plafond pinjaman harus diisi dan lebih dari Rp 0.",
                title = "Plafond Belum Valid",
            )
        }
        if (tenor == null || tenor <= 0) {
            return CalculationOutcome.ValidationError(
                message = "Jangka waktu (tenor) harus berupa bilangan bulat lebih dari 0 bulan.",
                title = "Tenor Belum Valid",
            )
        }
        if (ratePercent == null || ratePercent < 0.0) {
            return CalculationOutcome.ValidationError(
                message = "Suku bunga per bulan (%) tidak valid dan tidak boleh negatif.",
                title = "Suku Bunga Tidak Valid",
            )
        }
        if (insRatePercent == null || insRatePercent < 0.0) {
            return CalculationOutcome.ValidationError(
                message = "Rate asuransi (%) tidak valid dan tidak boleh negatif.",
                title = "Rate Asuransi Tidak Valid",
            )
        }

        // Validate Mikro H-1 rule together with product/age/table tenor limits so the tightest real reason is reported
        val remainingMacro: Int? = if (form.loanProgram == LoanProgram.MIKRO && form.remainingMacroTenorText.isNotBlank()) {
            val parsed = form.remainingMacroTenorText.trim().toIntOrNull()
                ?: return CalculationOutcome.ValidationError(
                    message = "Sisa jangka waktu Makro harus berupa angka bulat bulan yang valid.",
                    title = "Sisa Tenor Makro Tidak Valid",
                )
            if (parsed <= 1) {
                return CalculationOutcome.ValidationError(
                    message = "Sisa jangka waktu Makro ($parsed bulan) tidak mencukupi. Minimal sisa tenor Makro adalah 2 bulan agar produk Mikro dapat diambil (ketentuan maksimal H-1 bulan).",
                    title = "Tenor Mikro Tidak Memenuhi",
                )
            }
            parsed
        } else null

        val mikroMaxCap = remainingMacro?.minus(1)
        val isMikroBinding = mikroMaxCap != null && mikroMaxCap < rule.transactionMaxTenor
        val effectiveMaxTenor = if (mikroMaxCap != null) min(rule.transactionMaxTenor, mikroMaxCap) else rule.transactionMaxTenor
        if (tenor > effectiveMaxTenor) {
            val source = if (isMikroBinding) TenorLimitSource.MIKRO_H_MINUS_1 else rule.tenorLimitSource
            val title = when (source) {
                TenorLimitSource.MIKRO_H_MINUS_1 -> "Tenor Mikro Melebihi H-1"
                TenorLimitSource.PRODUCT_TIER_CAP -> "Tenor Melebihi Batas Produk"
                TenorLimitSource.INSURANCE_TABLE -> "Tenor Melebihi Tabel Asuransi"
                TenorLimitSource.AGE_MATURITY -> "Tenor Melebihi Batas Usia"
            }
            val reason = describeTenorLimitReason(
                pensionType = form.pensionType,
                rule = rule,
                effectiveMaxTenor = effectiveMaxTenor,
                requestedTenor = tenor,
                source = source,
                remainingMacroMonths = remainingMacro,
                isAutoMode = form.inputMode == InputMode.AUTO,
            )
            return CalculationOutcome.TenorExceeded(
                requestedTenor = tenor,
                maxTenor = effectiveMaxTenor,
                targetAge = rule.targetAge,
                isPlatinumPlus = rule.isPlatinumPlus,
                title = title,
                reason = reason,
                limitSource = source,
            )
        }

        val activeDsrPercent = config.maxDsrPercentFor(rule.productTier)
        val activeDsrRatio = config.maxDsrRatioFor(rule.productTier)
        val maxInstallment = salary * activeDsrRatio
        val installment = ((plafond * (ratePercent / 100.0) * tenor) + plafond) / tenor
        val actualDsrPercent = (installment / salary) * 100.0

        // Enforce official Tiering Plafon Maksimal (Tables 10.1 & 10.2) before DSR
        val tierCap = config.maxPlafondCapFor(form.pensionType, form.loanProgram, rule.productTier, age.years)
        if (tierCap != null && plafond > tierCap.toDouble()) {
            val bracket = config.plafondCapDescription(form.pensionType, form.loanProgram, rule.productTier, age.years)
            val dsrNote = if (installment > maxInstallment) {
                " Selain itu, angsuran saat ini (${"%.1f".format(Locale("id", "ID"), actualDsrPercent)}% gaji) juga melebihi batas DSR ${LoanCalculator.formatAdminRate(activeDsrPercent)}% produk ${rule.productTier.label}."
            } else ""
            return CalculationOutcome.ValidationError(
                message = "Plafond Rp ${formatRupiah(plafond)} melebihi ketentuan batas maksimal $bracket, yaitu maksimal Rp ${formatRupiah(tierCap.toDouble())}.$dsrNote",
                title = "Plafond Melebihi Tiering Usia",
            )
        }

        if (installment > maxInstallment) {
            val suggestedMax = calculateMaxPlafond(salary, tenor, ratePercent, activeDsrRatio, tierCap)
            return CalculationOutcome.PlafondExceeded(
                installment = installment,
                maxInstallment = maxInstallment,
                maxDsrPercent = activeDsrPercent,
                tierLabel = rule.productTier.label,
                actualDsrPercent = actualDsrPercent,
                suggestedMaxPlafond = suggestedMax,
                isMikro = form.loanProgram == LoanProgram.MIKRO,
            )
        }

        val blockAmount: Double? = when (blockMode) {
            BlockMode.AUTO -> installment * config.defaultBlockMonths.toDouble()
            BlockMode.EMPTY -> null
            BlockMode.MANUAL -> {
                val parsed = parseMoney(form.manualBlockDigits)
                    ?: return CalculationOutcome.ValidationError(
                        message = "Isi nominal blokir manual dengan angka Rp 0 atau lebih.",
                        title = "Blokir Manual Belum Valid",
                    )
                if (parsed < 0.0) {
                    return CalculationOutcome.ValidationError(
                        message = "Nominal blokir manual tidak boleh negatif.",
                        title = "Blokir Manual Tidak Valid",
                    )
                }
                parsed
            }
        }

        val takeover = if (form.takeoverDigits.isBlank()) 0.0 else (parseMoney(form.takeoverDigits) ?: -1.0)
        val stamp = if (form.stampDigits.isBlank()) 0.0 else (parseMoney(form.stampDigits) ?: -1.0)
        if (takeover < 0.0 || stamp < 0.0) {
            return CalculationOutcome.ValidationError(
                message = "Nilai Take Over dan Materai tidak boleh negatif.",
                title = "Potongan Tidak Valid",
            )
        }

        val insuranceAmount = plafond * (insRatePercent / 100.0)
        val adminAmount = plafond * (adminRatePercent / 100.0)
        val totalDeductions = takeover + (blockAmount ?: 0.0) + insuranceAmount + adminAmount + stamp
        val netDisbursement = plafond - totalDeductions

        if (netDisbursement < 0.0) {
            return CalculationOutcome.ValidationError(
                message = "Total potongan (Rp ${formatRupiah(totalDeductions)}) melebihi plafond (Rp ${formatRupiah(plafond)}) sehingga terima bersih negatif (−Rp ${formatRupiah(-netDisbursement)}).\nRincian: Take Over Rp ${formatRupiah(takeover)}, Blokir Rp ${formatRupiah(blockAmount ?: 0.0)}, Asuransi Rp ${formatRupiah(insuranceAmount)}, Admin Rp ${formatRupiah(adminAmount)}, Materai Rp ${formatRupiah(stamp)}.",
                title = "Terima Bersih Negatif",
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
                maxDsrPercent = activeDsrPercent,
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
