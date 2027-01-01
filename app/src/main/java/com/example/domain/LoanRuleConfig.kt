package com.example.domain

import org.json.JSONObject

enum class ProductTier(val key: String, val label: String) {
    REGULAR("regular", "Regular"),
    PLATINUM("platinum", "Platinum"),
    PLATINUM_PLUS("platinum_plus", "Platinum Plus");

    companion object {
        fun fromKey(key: String?): ProductTier? = entries.firstOrNull { it.key == key }
    }
}

enum class LoanProgram(val key: String, val label: String) {
    NEW("new", "New"),
    TAKE_OVER("take_over", "Take Over"),
    TOP_UP("top_up", "Top Up"),
    MIKRO("mikro", "Mikro");

    companion object {
        fun fromKey(key: String?): LoanProgram = entries.firstOrNull { it.key == key } ?: NEW
    }
}

enum class RateMode(val key: String, val label: String) {
    TABLE("table", "Tabel Normal"),
    PROMO("promo", "Promo / Manual");

    companion object {
        fun fromKey(key: String?): RateMode = entries.firstOrNull { it.key == key } ?: TABLE
    }
}

data class TierAgeRule(
    val minEntryAgeYears: Int,
    val maxEntryAgeYears: Int,
    val targetAgeYears: Int,
    val bufferMonths: Int,
    val maxTenorMonths: Int,
    val minEntryAgeMonths: Int = 0,
)

data class PensionAgeRules(
    val regular: TierAgeRule,
    val platinum: TierAgeRule,
    val platinumPlus: TierAgeRule,
) {
    fun ruleFor(tier: ProductTier): TierAgeRule = when (tier) {
        ProductTier.REGULAR -> regular
        ProductTier.PLATINUM -> platinum
        ProductTier.PLATINUM_PLUS -> platinumPlus
    }

    fun withRule(tier: ProductTier, rule: TierAgeRule): PensionAgeRules = when (tier) {
        ProductTier.REGULAR -> copy(regular = rule)
        ProductTier.PLATINUM -> copy(platinum = rule)
        ProductTier.PLATINUM_PLUS -> copy(platinumPlus = rule)
    }
}

data class LoanFormulaConfig(
    val maxDsrPercent: Double = 95.0,
    val platinumMaxDsrPercent: Double = 95.0,
    val platinumPlusMaxDsrPercent: Double = 90.0,
    val ageRoundingMonths: Int = 5,
    val defaultBlockMonths: Int = 3,
    val defaultStampAmount: Long = 50_000L,
    val promoEnabled: Boolean = false,
    val promoRatePercent: Double = 0.75,
    val promoLabel: String = "Promo Spesial",
    val taspenMinEntryAgeYears: Int = 55,
    val sendiriRules: PensionAgeRules = DEFAULT_SENDIRI_RULES,
    val jandaRules: PensionAgeRules = DEFAULT_JANDA_RULES,
    val dudaRules: PensionAgeRules = DEFAULT_DUDA_RULES,
    val ratesSendiri: Map<LoanProgram, Map<ProductTier, Double?>> = DEFAULT_RATES_SENDIRI,
    val ratesJandaDuda: Map<LoanProgram, Map<ProductTier, Double?>> = DEFAULT_RATES_JANDA_DUDA,
) {
    val maxDsrRatio: Double get() = (maxDsrPercent / 100.0).coerceIn(0.1, 1.0)

    fun maxDsrPercentFor(tier: ProductTier): Double = when (tier) {
        ProductTier.REGULAR -> maxDsrPercent
        ProductTier.PLATINUM -> platinumMaxDsrPercent
        ProductTier.PLATINUM_PLUS -> platinumPlusMaxDsrPercent
    }.coerceIn(10.0, 100.0)

    fun maxDsrRatioFor(tier: ProductTier): Double = (maxDsrPercentFor(tier) / 100.0).coerceIn(0.1, 1.0)

    /**
     * Official Tiering Plafon Maksimal (Tables 10.1 & 10.2).
     * Returns null for MIKRO because Mikro ceiling follows total Makro + Mikro DSR.
     */
    fun maxPlafondCapFor(
        type: PensionType,
        program: LoanProgram,
        tier: ProductTier,
        ageYears: Int,
    ): Long? {
        if (program == LoanProgram.MIKRO) return null
        return when (tier) {
            ProductTier.PLATINUM_PLUS -> 75_000_000L
            ProductTier.PLATINUM -> 200_000_000L
            ProductTier.REGULAR -> when (type) {
                PensionType.SENDIRI -> when {
                    ageYears <= 60 -> if (program == LoanProgram.TOP_UP) 300_000_000L else 500_000_000L
                    ageYears <= 70 -> if (program == LoanProgram.TOP_UP) 300_000_000L else 350_000_000L
                    else -> 200_000_000L
                }
                PensionType.JANDA, PensionType.DUDA -> if (ageYears <= 70) 300_000_000L else 200_000_000L
            }
        }
    }

    /**
     * Human-readable policy bracket label matching Tables 10.1 & 10.2 so rejection messages
     * state the exact age/tier/program rule being enforced.
     */
    fun plafondCapDescription(
        type: PensionType,
        program: LoanProgram,
        tier: ProductTier,
        ageYears: Int,
    ): String {
        if (program == LoanProgram.MIKRO) {
            return "${type.label} • Mikro • ${tier.label} (mengikuti DSR maks. ${LoanCalculator.formatAdminRate(maxDsrPercentFor(tier))}% total Makro + Mikro)"
        }
        return when (tier) {
            ProductTier.PLATINUM_PLUS ->
                "${type.label} • Platinum Plus (usia masuk 77–82 thn) • ${program.label}"
            ProductTier.PLATINUM ->
                "${type.label} • Platinum (usia masuk 74–78 thn) • ${program.label}"
            ProductTier.REGULAR -> when (type) {
                PensionType.SENDIRI -> when {
                    ageYears <= 60 -> "Pensiun Sendiri • Regular (usia s/d 60 thn) • ${program.label}"
                    ageYears <= 70 -> "Pensiun Sendiri • Regular (usia 61–70 thn) • ${program.label}"
                    else -> "Pensiun Sendiri • Regular (usia 71–73 thn) • ${program.label}"
                }
                PensionType.JANDA, PensionType.DUDA -> when {
                    ageYears <= 70 -> "${type.label} • Regular (usia s/d 70 thn) • ${program.label}"
                    else -> "${type.label} • Regular (usia 71–73 thn) • ${program.label}"
                }
            }
        }
    }

    fun rulesFor(type: PensionType): PensionAgeRules = when (type) {
        PensionType.SENDIRI -> sendiriRules
        PensionType.JANDA -> jandaRules
        PensionType.DUDA -> dudaRules
    }

    fun withRulesFor(type: PensionType, rules: PensionAgeRules): LoanFormulaConfig = when (type) {
        PensionType.SENDIRI -> copy(sendiriRules = rules)
        PensionType.JANDA -> copy(jandaRules = rules)
        PensionType.DUDA -> copy(dudaRules = rules)
    }

    fun effectiveMinEntryYears(
        type: PensionType,
        tier: ProductTier,
        institution: PensionInstitution = PensionInstitution.ASABRI,
    ): Int {
        val rule = rulesFor(type).ruleFor(tier)
        return if (type == PensionType.SENDIRI && tier == ProductTier.REGULAR && institution == PensionInstitution.TASPEN) {
            taspenMinEntryAgeYears
        } else {
            rule.minEntryAgeYears
        }
    }

    /**
     * Strictly returns all tiers eligible for the applicant's exact entry age (years + months).
     * Never falls back to Regular when the applicant is below the minimum entry age or above max.
     * Note: ages 77–78 overlap between Platinum and Platinum Plus so AO can choose.
     */
    fun eligibleTiers(
        type: PensionType,
        ageYears: Int,
        ageMonths: Int = 0,
        institution: PensionInstitution = PensionInstitution.ASABRI,
    ): List<ProductTier> {
        val rules = rulesFor(type)
        val totalMonths = ageYears * 12 + ageMonths.coerceIn(0, 11)
        return ProductTier.entries.filter { tier ->
            val r = rules.ruleFor(tier)
            val minYears = effectiveMinEntryYears(type, tier, institution)
            val minTotalMonths = minYears * 12 + r.minEntryAgeMonths.coerceIn(0, 11)
            totalMonths >= minTotalMonths && ageYears <= r.maxEntryAgeYears
        }
    }

    /**
     * Returns a clear, exact Indonesian reason explaining why the applicant's age or remaining
     * tenor does not satisfy Tables 7.2.1–7.2.3 and the insurance rate table.
     */
    fun entryAgeValidationMessage(
        type: PensionType,
        age: AgeBreakdown,
        institution: PensionInstitution = PensionInstitution.ASABRI,
        preferredTier: ProductTier? = null,
        tables: InsuranceTableMap = DefaultInsuranceTables.DEFAULT_TABLES,
    ): String {
        val rules = rulesFor(type)
        val regMinYears = effectiveMinEntryYears(type, ProductTier.REGULAR, institution)
        val regMinMonths = rules.regular.minEntryAgeMonths.coerceIn(0, 11)
        val maxEntryYears = ProductTier.entries.maxOf { rules.ruleFor(it).maxEntryAgeYears }
        val minText = if (regMinMonths > 0) "$regMinYears tahun $regMinMonths bulan" else "$regMinYears tahun"
        val label = if (type == PensionType.SENDIRI) "${type.label} (${institution.label})" else type.label
        val minTotalMonths = regMinYears * 12 + regMinMonths

        if (age.totalCompletedMonths < minTotalMonths) {
            return "Usia ${age.displayText} belum memenuhi syarat. Usia masuk minimal $label (Produk Regular) adalah $minText."
        }
        if (age.years > maxEntryYears) {
            return "Usia ${age.displayText} melebihi batas maksimal. Usia masuk maksimal $label (Produk Platinum Plus) adalah $maxEntryYears tahun."
        }

        val eligible = eligibleTiers(type, age.years, age.months, institution)
        if (eligible.isEmpty()) {
            return "Usia ${age.displayText} tidak masuk dalam rentang usia produk manapun ($minText s/d $maxEntryYears tahun)."
        }

        val tier = resolveTier(type, age.years, preferredTier, age.months, institution)
        val tierRule = rules.ruleFor(tier)
        val roundedAge = age.roundedAgeFor(ageRoundingMonths)
        val maturityText = if (tierRule.bufferMonths > 0) {
            val totalM = tierRule.targetAgeYears * 12 - tierRule.bufferMonths
            "${totalM / 12} tahun ${totalM % 12} bulan"
        } else {
            "${tierRule.targetAgeYears} tahun"
        }
        val group = DefaultInsuranceTables.AGE_GROUPS.firstOrNull { roundedAge in it.minAge..it.maxAge }
        if (group == null) {
            return "Usia pembulatan asuransi ($roundedAge tahun, pembulatan naik mulai $ageRoundingMonths bulan) tidak memiliki kelompok usia pada tabel asuransi ${type.label}."
        }
        val remaining = (tierRule.targetAgeYears - roundedAge) * 12
        val minNeeded = tierRule.bufferMonths + 1
        if (remaining <= 0) {
            return "Usia pembulatan asuransi sudah mencapai $roundedAge tahun (usia ${age.displayText}, naik 1 tahun jika ≥ $ageRoundingMonths bulan), sehingga telah mencapai batas usia jatuh tempo ${tier.label} (${tierRule.targetAgeYears} tahun) dan sisa tenor 0 bulan."
        }
        if (remaining < minNeeded) {
            return "Sisa tenor hingga batas usia akhir ${tier.label} ($maturityText) tidak mencukupi minimal 1 bulan setelah dikurangi buffer ${tierRule.bufferMonths} bulan (usia pembulatan $roundedAge tahun, sisa bruto $remaining bulan)."
        }
        val maxReferenceTenor = kotlin.math.min(remaining, tierRule.maxTenorMonths)
        val rows = tables[type]?.get(group.index).orEmpty()
        val eligibleTenors = rows.keys.filter { it <= maxReferenceTenor }.sortedDescending()
        val referenceTenor = eligibleTenors.firstOrNull()
            ?: return "Tidak ditemukan tarif tabel asuransi ${type.label} (${group.label}) untuk sisa tenor maksimal $maxReferenceTenor bulan."
        if (kotlin.math.min(referenceTenor, tierRule.maxTenorMonths) < minNeeded) {
            return "Tenor acuan tabel asuransi ($referenceTenor bulan) terlalu pendek untuk memenuhi minimal 1 bulan setelah dikurangi buffer ${tierRule.bufferMonths} bulan pada produk ${tier.label}."
        }
        return "Usia ${age.displayText} atau sisa tenor tidak memenuhi ketentuan batas usia dan tabel asuransi ${tier.label} (jatuh tempo $maturityText)."
    }

    fun entryAgeValidationTitle(
        type: PensionType,
        age: AgeBreakdown,
        institution: PensionInstitution = PensionInstitution.ASABRI,
    ): String {
        val rules = rulesFor(type)
        val regMinYears = effectiveMinEntryYears(type, ProductTier.REGULAR, institution)
        val regMinMonths = rules.regular.minEntryAgeMonths.coerceIn(0, 11)
        val minTotalMonths = regMinYears * 12 + regMinMonths
        val maxEntryYears = ProductTier.entries.maxOf { rules.ruleFor(it).maxEntryAgeYears }
        return when {
            age.totalCompletedMonths < minTotalMonths -> "Usia Belum Memenuhi Syarat"
            age.years > maxEntryYears -> "Usia Melebihi Batas Maksimal"
            else -> "Sisa Tenor / Asuransi Tidak Cukup"
        }
    }

    /**
     * Picks the active tier: honors [preferredTier] if eligible, otherwise picks the default
     * tier (Platinum Plus at >= 77 for overlap ages, Platinum in 74–76, Regular <= 73).
     */
    fun resolveTier(
        type: PensionType,
        ageYears: Int,
        preferredTier: ProductTier? = null,
        ageMonths: Int = 0,
        institution: PensionInstitution = PensionInstitution.ASABRI,
    ): ProductTier {
        val eligible = eligibleTiers(type, ageYears, ageMonths, institution)
        if (preferredTier != null && preferredTier in eligible) return preferredTier
        return when {
            ProductTier.PLATINUM_PLUS in eligible -> ProductTier.PLATINUM_PLUS
            ProductTier.PLATINUM in eligible -> ProductTier.PLATINUM
            else -> eligible.firstOrNull() ?: ProductTier.REGULAR
        }
    }

    fun resolveRatePercent(
        type: PensionType,
        program: LoanProgram,
        tier: ProductTier,
    ): Double? {
        val matrix = if (type == PensionType.SENDIRI) ratesSendiri else ratesJandaDuda
        return matrix[program]?.get(tier)
    }

    fun isProgramAvailable(program: LoanProgram, tier: ProductTier): Boolean {
        if (program == LoanProgram.MIKRO && tier == ProductTier.PLATINUM_PLUS) return false
        return resolveRatePercent(PensionType.SENDIRI, program, tier) != null ||
            resolveRatePercent(PensionType.JANDA, program, tier) != null
    }

    fun withRate(
        isSendiri: Boolean,
        program: LoanProgram,
        tier: ProductTier,
        ratePercent: Double?,
    ): LoanFormulaConfig {
        val target = if (isSendiri) ratesSendiri else ratesJandaDuda
        val updatedRow = target[program].orEmpty().toMutableMap()
        updatedRow[tier] = ratePercent
        val updatedMatrix = target.toMutableMap()
        updatedMatrix[program] = updatedRow
        return if (isSendiri) copy(ratesSendiri = updatedMatrix) else copy(ratesJandaDuda = updatedMatrix)
    }

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("policySchemaVersion", POLICY_SCHEMA_VERSION)
        root.put("maxDsrPercent", maxDsrPercent)
        root.put("platinumMaxDsrPercent", platinumMaxDsrPercent)
        root.put("platinumPlusMaxDsrPercent", platinumPlusMaxDsrPercent)
        root.put("ageRoundingMonths", ageRoundingMonths)
        root.put("defaultBlockMonths", defaultBlockMonths)
        root.put("defaultStampAmount", defaultStampAmount)
        root.put("promoEnabled", promoEnabled)
        root.put("promoRatePercent", promoRatePercent)
        root.put("promoLabel", promoLabel)
        root.put("taspenMinEntryAgeYears", taspenMinEntryAgeYears)
        root.put("sendiriRules", pensionRulesToJson(sendiriRules))
        root.put("jandaRules", pensionRulesToJson(jandaRules))
        root.put("dudaRules", pensionRulesToJson(dudaRules))
        root.put("ratesSendiri", rateMatrixToJson(ratesSendiri))
        root.put("ratesJandaDuda", rateMatrixToJson(ratesJandaDuda))
        return root.toString()
    }

    companion object {
        const val POLICY_SCHEMA_VERSION = 2

        val DEFAULT_SENDIRI_RULES = PensionAgeRules(
            regular = TierAgeRule(
                minEntryAgeYears = 53,
                maxEntryAgeYears = 73,
                targetAgeYears = 80,
                bufferMonths = 3,
                maxTenorMonths = 240,
            ),
            platinum = TierAgeRule(
                minEntryAgeYears = 74,
                maxEntryAgeYears = 78,
                targetAgeYears = 80,
                bufferMonths = 3,
                maxTenorMonths = 69,
            ),
            platinumPlus = TierAgeRule(
                minEntryAgeYears = 77,
                maxEntryAgeYears = 82,
                targetAgeYears = 83,
                bufferMonths = 0,
                maxTenorMonths = 60,
            ),
        )

        val DEFAULT_JANDA_RULES = PensionAgeRules(
            regular = TierAgeRule(
                minEntryAgeYears = 45,
                maxEntryAgeYears = 73,
                targetAgeYears = 80,
                bufferMonths = 3,
                maxTenorMonths = 180,
                minEntryAgeMonths = 0,
            ),
            platinum = TierAgeRule(
                minEntryAgeYears = 74,
                maxEntryAgeYears = 78,
                targetAgeYears = 80,
                bufferMonths = 3,
                maxTenorMonths = 69,
            ),
            platinumPlus = TierAgeRule(
                minEntryAgeYears = 77,
                maxEntryAgeYears = 82,
                targetAgeYears = 83,
                bufferMonths = 0,
                maxTenorMonths = 60,
            ),
        )

        val DEFAULT_DUDA_RULES = PensionAgeRules(
            regular = TierAgeRule(
                minEntryAgeYears = 50,
                maxEntryAgeYears = 73,
                targetAgeYears = 75,
                bufferMonths = 3,
                maxTenorMonths = 180,
            ),
            platinum = TierAgeRule(
                minEntryAgeYears = 74,
                maxEntryAgeYears = 78,
                targetAgeYears = 80,
                bufferMonths = 3,
                maxTenorMonths = 69,
            ),
            platinumPlus = TierAgeRule(
                minEntryAgeYears = 77,
                maxEntryAgeYears = 82,
                targetAgeYears = 83,
                bufferMonths = 0,
                maxTenorMonths = 60,
            ),
        )

        val DEFAULT_RATES_SENDIRI: Map<LoanProgram, Map<ProductTier, Double?>> = mapOf(
            LoanProgram.NEW to mapOf(
                ProductTier.REGULAR to 0.85,
                ProductTier.PLATINUM to 1.15,
                ProductTier.PLATINUM_PLUS to 1.75,
            ),
            LoanProgram.TAKE_OVER to mapOf(
                ProductTier.REGULAR to 0.80,
                ProductTier.PLATINUM to 1.05,
                ProductTier.PLATINUM_PLUS to 1.75,
            ),
            LoanProgram.TOP_UP to mapOf(
                ProductTier.REGULAR to 1.10,
                ProductTier.PLATINUM to 1.40,
                ProductTier.PLATINUM_PLUS to 1.75,
            ),
            LoanProgram.MIKRO to mapOf(
                ProductTier.REGULAR to 1.45,
                ProductTier.PLATINUM to 1.55,
                ProductTier.PLATINUM_PLUS to null,
            ),
        )

        val DEFAULT_RATES_JANDA_DUDA: Map<LoanProgram, Map<ProductTier, Double?>> = mapOf(
            LoanProgram.NEW to mapOf(
                ProductTier.REGULAR to 1.00,
                ProductTier.PLATINUM to 1.25,
                ProductTier.PLATINUM_PLUS to 1.80,
            ),
            LoanProgram.TAKE_OVER to mapOf(
                ProductTier.REGULAR to 0.90,
                ProductTier.PLATINUM to 1.15,
                ProductTier.PLATINUM_PLUS to 1.80,
            ),
            LoanProgram.TOP_UP to mapOf(
                ProductTier.REGULAR to 1.20,
                ProductTier.PLATINUM to 1.40,
                ProductTier.PLATINUM_PLUS to 1.80,
            ),
            LoanProgram.MIKRO to mapOf(
                ProductTier.REGULAR to 1.45,
                ProductTier.PLATINUM to 1.55,
                ProductTier.PLATINUM_PLUS to null,
            ),
        )

        val DEFAULT = LoanFormulaConfig()

        fun fromJsonString(raw: String?): LoanFormulaConfig {
            if (raw.isNullOrBlank()) return DEFAULT
            return runCatching {
                val obj = JSONObject(raw)
                // Auto-migrate older policy schemas so updated official rules apply immediately
                val schemaVersion = obj.optInt("policySchemaVersion", 1)
                if (schemaVersion < POLICY_SCHEMA_VERSION) {
                    return DEFAULT.copy(
                        promoEnabled = obj.optBoolean("promoEnabled", DEFAULT.promoEnabled),
                        promoRatePercent = obj.optDouble("promoRatePercent", DEFAULT.promoRatePercent).coerceAtLeast(0.0),
                        promoLabel = obj.optString("promoLabel", DEFAULT.promoLabel).ifBlank { DEFAULT.promoLabel },
                        defaultStampAmount = obj.optLong("defaultStampAmount", DEFAULT.defaultStampAmount).coerceAtLeast(0L),
                    )
                }
                LoanFormulaConfig(
                    maxDsrPercent = obj.optDouble("maxDsrPercent", DEFAULT.maxDsrPercent).coerceIn(10.0, 100.0),
                    platinumMaxDsrPercent = obj.optDouble("platinumMaxDsrPercent", DEFAULT.platinumMaxDsrPercent).coerceIn(10.0, 100.0),
                    platinumPlusMaxDsrPercent = obj.optDouble("platinumPlusMaxDsrPercent", DEFAULT.platinumPlusMaxDsrPercent).coerceIn(10.0, 100.0),
                    ageRoundingMonths = obj.optInt("ageRoundingMonths", DEFAULT.ageRoundingMonths).coerceIn(1, 12),
                    defaultBlockMonths = obj.optInt("defaultBlockMonths", DEFAULT.defaultBlockMonths).coerceIn(0, 12),
                    defaultStampAmount = obj.optLong("defaultStampAmount", DEFAULT.defaultStampAmount).coerceAtLeast(0L),
                    promoEnabled = obj.optBoolean("promoEnabled", DEFAULT.promoEnabled),
                    promoRatePercent = obj.optDouble("promoRatePercent", DEFAULT.promoRatePercent).coerceAtLeast(0.0),
                    promoLabel = obj.optString("promoLabel", DEFAULT.promoLabel).ifBlank { DEFAULT.promoLabel },
                    taspenMinEntryAgeYears = obj.optInt("taspenMinEntryAgeYears", DEFAULT.taspenMinEntryAgeYears).coerceIn(0, 100),
                    sendiriRules = obj.optJSONObject("sendiriRules")
                        ?.let { jsonToPensionRules(it, DEFAULT_SENDIRI_RULES) } ?: DEFAULT_SENDIRI_RULES,
                    jandaRules = obj.optJSONObject("jandaRules")
                        ?.let { jsonToPensionRules(it, DEFAULT_JANDA_RULES) } ?: DEFAULT_JANDA_RULES,
                    dudaRules = obj.optJSONObject("dudaRules")
                        ?.let { jsonToPensionRules(it, DEFAULT_DUDA_RULES) } ?: DEFAULT_DUDA_RULES,
                    ratesSendiri = obj.optJSONObject("ratesSendiri")
                        ?.let { jsonToRateMatrix(it, DEFAULT_RATES_SENDIRI) } ?: DEFAULT_RATES_SENDIRI,
                    ratesJandaDuda = obj.optJSONObject("ratesJandaDuda")
                        ?.let { jsonToRateMatrix(it, DEFAULT_RATES_JANDA_DUDA) } ?: DEFAULT_RATES_JANDA_DUDA,
                )
            }.getOrDefault(DEFAULT)
        }

        private fun pensionRulesToJson(rules: PensionAgeRules): JSONObject = JSONObject().apply {
            put(ProductTier.REGULAR.key, tierRuleToJson(rules.regular))
            put(ProductTier.PLATINUM.key, tierRuleToJson(rules.platinum))
            put(ProductTier.PLATINUM_PLUS.key, tierRuleToJson(rules.platinumPlus))
        }

        private fun tierRuleToJson(rule: TierAgeRule): JSONObject = JSONObject().apply {
            put("minEntry", rule.minEntryAgeYears)
            put("minEntryMonths", rule.minEntryAgeMonths)
            put("maxEntry", rule.maxEntryAgeYears)
            put("targetAge", rule.targetAgeYears)
            put("bufferMonths", rule.bufferMonths)
            put("maxTenor", rule.maxTenorMonths)
        }

        private fun jsonToPensionRules(obj: JSONObject, fallback: PensionAgeRules): PensionAgeRules =
            PensionAgeRules(
                regular = obj.optJSONObject(ProductTier.REGULAR.key)
                    ?.let { jsonToTierRule(it, fallback.regular) } ?: fallback.regular,
                platinum = obj.optJSONObject(ProductTier.PLATINUM.key)
                    ?.let { jsonToTierRule(it, fallback.platinum) } ?: fallback.platinum,
                platinumPlus = obj.optJSONObject(ProductTier.PLATINUM_PLUS.key)
                    ?.let { jsonToTierRule(it, fallback.platinumPlus) } ?: fallback.platinumPlus,
            )

        private fun jsonToTierRule(obj: JSONObject, fallback: TierAgeRule): TierAgeRule = TierAgeRule(
            minEntryAgeYears = obj.optInt("minEntry", fallback.minEntryAgeYears).coerceIn(0, 100),
            minEntryAgeMonths = obj.optInt("minEntryMonths", fallback.minEntryAgeMonths).coerceIn(0, 11),
            maxEntryAgeYears = obj.optInt("maxEntry", fallback.maxEntryAgeYears).coerceIn(0, 100),
            targetAgeYears = obj.optInt("targetAge", fallback.targetAgeYears).coerceIn(1, 120),
            bufferMonths = obj.optInt("bufferMonths", fallback.bufferMonths).coerceIn(0, 24),
            maxTenorMonths = obj.optInt("maxTenor", fallback.maxTenorMonths).coerceIn(1, 360),
        )

        private fun rateMatrixToJson(matrix: Map<LoanProgram, Map<ProductTier, Double?>>): JSONObject =
            JSONObject().apply {
                LoanProgram.entries.forEach { program ->
                    val rowObj = JSONObject()
                    ProductTier.entries.forEach { tier ->
                        val v = matrix[program]?.get(tier)
                        if (v != null && v.isFinite()) {
                            rowObj.put(tier.key, v)
                        } else {
                            rowObj.put(tier.key, JSONObject.NULL)
                        }
                    }
                    put(program.key, rowObj)
                }
            }

        private fun jsonToRateMatrix(
            obj: JSONObject,
            fallback: Map<LoanProgram, Map<ProductTier, Double?>>,
        ): Map<LoanProgram, Map<ProductTier, Double?>> = LoanProgram.entries.associateWith { program ->
            val rowObj = obj.optJSONObject(program.key)
            val fbRow = fallback[program].orEmpty()
            ProductTier.entries.associateWith { tier ->
                if (rowObj != null && rowObj.has(tier.key)) {
                    if (rowObj.isNull(tier.key)) null else rowObj.optDouble(tier.key).takeIf { it.isFinite() && it >= 0.0 }
                } else {
                    fbRow[tier]
                }
            }
        }
    }
}
