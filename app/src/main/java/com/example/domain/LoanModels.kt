package com.example.domain

enum class PensionType(val key: String, val label: String, val shortLabel: String, val maxTenorMonths: Int) {
    SENDIRI("sendiri", "Pensiun Sendiri", "Sendiri", 240),
    DUDA("duda", "Pensiun Duda", "Duda", 180),
    JANDA("janda", "Pensiun Janda", "Janda", 180);

    companion object {
        fun fromKey(key: String): PensionType = entries.firstOrNull { it.key == key } ?: SENDIRI
    }
}

enum class PensionInstitution(val key: String, val label: String) {
    ASABRI("asabri", "Asabri"),
    TASPEN("taspen", "Taspen");

    companion object {
        fun fromKey(key: String?): PensionInstitution = entries.firstOrNull { it.key == key } ?: ASABRI
    }
}

enum class InputMode(val key: String, val label: String) {
    AUTO("auto", "Otomatis"),
    MANUAL("manual", "Manual");

    companion object {
        fun fromKey(key: String): InputMode = entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class BlockMode(val key: String, val label: String) {
    AUTO("auto", "Otomatis: Angsuran aktual × 3"),
    EMPTY("empty", "Kosongkan blokir (Rp 0)"),
    MANUAL("manual", "Isi nominal manual");

    companion object {
        fun fromKey(key: String): BlockMode? = entries.firstOrNull { it.key == key }
    }
}

data class AgeGroup(
    val index: String,
    val minAge: Int,
    val maxAge: Int,
    val label: String
)

data class AgeBreakdown(
    val years: Int,
    val months: Int,
    val days: Int
) {
    val displayText: String get() = "$years tahun $months bulan $days hari"
    val totalCompletedMonths: Int get() = years * 12 + months
    val roundedAgeForInsurance: Int get() = roundedAgeFor(5)
    fun roundedAgeFor(roundingMonths: Int): Int = years + if (months >= roundingMonths) 1 else 0
}

enum class TenorLimitSource {
    PRODUCT_TIER_CAP,
    AGE_MATURITY,
    INSURANCE_TABLE,
    MIKRO_H_MINUS_1,
}

data class InsuranceRule(
    val group: AgeGroup,
    val targetAge: Int,
    val insuranceReferenceAge: Int,
    val roundedAge: Int,
    val isPlatinumPlus: Boolean,
    val remainingMonths: Int,
    val referenceTenor: Int,
    val baseMaxTenor: Int,
    val transactionMaxTenor: Int,
    val ratePercent: Double,
    val productTier: ProductTier = if (isPlatinumPlus) ProductTier.PLATINUM_PLUS else ProductTier.REGULAR,
    val eligibleTiers: List<ProductTier> = listOf(productTier),
    val bufferMonths: Int = TENOR_BUFFER_MONTHS,
    val tierMaxTenorCap: Int = transactionMaxTenor + bufferMonths,
    val tenorLimitSource: TenorLimitSource = TenorLimitSource.AGE_MATURITY,
)

data class LoanFormState(
    val officerName: String = "",
    val printDateIso: String = "",
    val pensionType: PensionType = PensionType.SENDIRI,
    val customerName: String = "",
    val nopen: String = "",
    val office: String = "KANTOR POS MUARA BUNGO",
    val phone: String = "",
    val birthDateIso: String = "",
    val salaryDigits: String = "",
    val inputMode: InputMode = InputMode.AUTO,
    val manualTenorText: String = "",
    val plafondDigits: String = "",
    val ratePercentText: String = "0.85",
    val manualInsuranceRateText: String = "",
    val takeoverDigits: String = "",
    val blockMode: BlockMode? = BlockMode.AUTO,
    val manualBlockDigits: String = "",
    val stampDigits: String = "50000",
    val loanProgram: LoanProgram = LoanProgram.NEW,
    val selectedTier: ProductTier? = null,
    val rateMode: RateMode = RateMode.TABLE,
    val pensionInstitution: PensionInstitution = PensionInstitution.ASABRI,
    val remainingMacroTenorText: String = "",
)

data class LivePreview(
    val installment: Double?,
    val maxInstallment: Double?,
    val remainingSalary: Double?,
    val dsrRatio: Float?,
    val isOverLimit: Boolean,
    val maxDsrPercent: Double = 95.0,
    val maxPlafondCap: Long? = null,
    val isOverPlafondCap: Boolean = false,
    val plafondCapLabel: String = "",
    val tierLabel: String = "",
)

data class SimulationResult(
    val officerName: String,
    val printDateIso: String,
    val pensionType: PensionType,
    val inputMode: InputMode,
    val blockMode: BlockMode,
    val customerName: String,
    val nopen: String,
    val office: String,
    val phone: String,
    val birthDateIso: String,
    val ageText: String,
    val ageYears: Int,
    val isPlatinumPlus: Boolean,
    val targetAge: Int,
    val insuranceAgeGroup: String,
    val insuranceReferenceTenor: Int,
    val maxTenorAllowed: Int,
    val salary: Double,
    val plafond: Double,
    val tenorMonths: Int,
    val interestRatePercent: Double,
    val insuranceRatePercent: Double,
    val takeover: Double,
    val blockAmount: Double?,
    val insuranceAmount: Double,
    val adminRatePercent: Double = DEFAULT_ADMIN_RATE_PERCENT,
    val adminAmount: Double,
    val stampAmount: Double,
    val totalDeductions: Double,
    val netDisbursement: Double,
    val installment: Double,
    val remainingSalary: Double,
    val maxInstallment: Double,
    val loanProgramLabel: String = "",
    val productTierLabel: String = "",
    val isPromoRate: Boolean = false,
    val pensionInstitutionLabel: String = "",
    val maxDsrPercent: Double = 95.0,
) {
    val dsrPercent: Double get() = if (salary > 0) (installment / salary) * 100.0 else 0.0
    val isCompliant: Boolean get() = installment <= maxInstallment
}

sealed interface CalculationOutcome {
    data class Success(val result: SimulationResult) : CalculationOutcome
    data class PlafondExceeded(
        val installment: Double,
        val maxInstallment: Double,
        val maxDsrPercent: Double = 95.0,
        val tierLabel: String = "",
        val actualDsrPercent: Double = 0.0,
        val suggestedMaxPlafond: Long? = null,
        val isMikro: Boolean = false,
    ) : CalculationOutcome
    data class TenorExceeded(
        val requestedTenor: Int,
        val maxTenor: Int,
        val targetAge: Int,
        val isPlatinumPlus: Boolean,
        val title: String = "Tenor Melebihi Batas",
        val reason: String = "",
        val limitSource: TenorLimitSource = TenorLimitSource.AGE_MATURITY,
    ) : CalculationOutcome
    data class ValidationError(
        val message: String,
        val title: String = "Periksa Data",
    ) : CalculationOutcome
}

data class SavedSimulation(
    val id: Long,
    val createdAt: Long,
    val form: LoanFormState,
    val result: SimulationResult
)

data class AoProfile(
    val name: String = "",
    val phone: String = "",
    val role: String = "ACCOUNT OFFICER",
    val nip: String = "",
    val branch: String = "",
    val signaturePath: String = "",
    val signatureLocked: Boolean = false,
    val signatureSizeLevel: Int = 0
)

data class LocalAccountInfo(
    val hasAccount: Boolean = false,
    val username: String = ""
)

data class TenorScenario(
    val tenorMonths: Int,
    val isMaxTenor: Boolean,
    val insuranceRatePercent: Double,
    val installment: Double,
    val insuranceAmount: Double,
    val adminRatePercent: Double,
    val adminAmount: Double,
    val blockAmount: Double?,
    val totalDeductions: Double,
    val netDisbursement: Double,
    val remainingSalary: Double,
    val dsrPercent: Double,
    val isOverLimit: Boolean,
    val isNegativeNet: Boolean,
    val maxDsrPercent: Double = 95.0,
)

const val DEFAULT_ADMIN_RATE_PERCENT = 4.0
const val ADMIN_RATE_RATIO = 0.04
const val MAX_DSR_RATIO = 0.95
const val PLATINUM_PLUS_MIN_ENTRY_AGE = 77
const val PLATINUM_PLUS_MAX_AGE = 83
const val STANDARD_MAX_AGE = 80
const val DUDA_MAX_AGE = 75
const val TENOR_BUFFER_MONTHS = 3
