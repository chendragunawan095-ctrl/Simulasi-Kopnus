package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.KtpCropSpec
import com.example.data.KtpOcrScanner
import com.example.data.LoanRepository
import com.example.data.PdfAndQrExporter
import com.example.data.PreferencesRepository
import com.example.domain.AoProfile
import com.example.domain.BlockMode
import com.example.domain.CalculationOutcome
import com.example.domain.DEFAULT_ADMIN_RATE_PERCENT
import com.example.domain.DefaultInsuranceTables
import com.example.domain.InputMode
import com.example.domain.InsuranceRule
import com.example.domain.InsuranceTableMap
import com.example.domain.KtpScanResult
import com.example.domain.LivePreview
import com.example.domain.LoanCalculator
import com.example.domain.LoanFormState
import com.example.domain.LoanFormulaConfig
import com.example.domain.LoanProgram
import com.example.domain.LocalAccountInfo
import com.example.domain.PensionInstitution
import com.example.domain.PensionType
import com.example.domain.ProductTier
import com.example.domain.RateMode
import com.example.domain.SavedSimulation
import com.example.domain.SimulationResult
import com.example.domain.SimulationToFormMapper
import com.example.domain.TenorScenario
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.BatikMotif
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class AppTab(val label: String) {
    CALCULATOR("Simulasi"),
    REPORT("Laporan"),
    FORM("Formulir"),
    TOOLS("Alat"),
    SETTINGS("Setelan")
}

sealed interface AuthTransitionEvent {
    data class LoginSuccess(val username: String, val eventId: Long = System.nanoTime()) : AuthTransitionEvent
    data class LogoutSuccess(val eventId: Long = System.nanoTime()) : AuthTransitionEvent
}

sealed interface AlertDialogState {
    data class PlafondExceeded(
        val installment: Double,
        val maxInstallment: Double,
        val maxDsrPercent: Double = 95.0,
        val tierLabel: String = "",
        val actualDsrPercent: Double = 0.0,
        val suggestedMaxPlafond: Long? = null,
        val isMikro: Boolean = false,
    ) : AlertDialogState
    data class TenorExceeded(
        val requested: Int,
        val maxAllowed: Int,
        val targetAge: Int,
        val isPlatinumPlus: Boolean,
        val title: String = "Tenor Melebihi Batas",
        val reason: String = "",
    ) : AlertDialogState
    data class Info(val title: String, val message: String) : AlertDialogState
}

data class MainUiState(
    val activeTab: AppTab = AppTab.CALCULATOR,
    val form: LoanFormState = LoanFormState(printDateIso = LoanCalculator.todayIso()),
    val latestResult: SimulationResult? = null,
    val historyQuery: String = "",
    val dialog: AlertDialogState? = null,
    val showInsuranceMaster: Boolean = false,
    val showResetConfirm: Boolean = false,
    val showLogoutConfirm: Boolean = false,
    val showExitConfirm: Boolean = false,
    val isUnlocked: Boolean = false,
    val authRecoveryCode: String? = null,
    val authRecoveryUser: String = "",
    val authError: String = "",
    val isExportingPdf: Boolean = false,
    val isScanningKtp: Boolean = false,
    val showKtpCamera: Boolean = false,
    val ktpReviewResult: KtpScanResult? = null,
    val lastKtpNik: String? = null,
    val lastKtpName: String = "",
    val lastKtpBirthPlace: String = "",
    val pendingFormPrefill: Map<String, String>? = null,
    val showTenorComparison: Boolean = false,
    val comparisonScenarios: List<TenorScenario> = emptyList(),
    val previewSimulationResult: SimulationResult? = null
)

class AppViewModel(
    private val appContext: Context,
    private val loanRepo: LoanRepository,
    private val prefsRepo: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private val _authTransitionEvent = MutableSharedFlow<AuthTransitionEvent>(extraBufferCapacity = 2)
    val authTransitionEvent: SharedFlow<AuthTransitionEvent> = _authTransitionEvent.asSharedFlow()

    val darkMode: StateFlow<Boolean> = prefsRepo.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val themeStyle: StateFlow<AppThemeStyle> = prefsRepo.appThemeStyleFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppThemeStyle.CURVED_DYNAMIC)

    val batikMotif: StateFlow<BatikMotif> = prefsRepo.batikMotifFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BatikMotif.NONE)

    val adminRatePercent: StateFlow<Double> = prefsRepo.adminRatePercentFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_ADMIN_RATE_PERCENT)

    val formulaConfig: StateFlow<LoanFormulaConfig> = prefsRepo.loanFormulaConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LoanFormulaConfig.DEFAULT)

    val aoProfile: StateFlow<AoProfile> = prefsRepo.aoProfileFlow
        .map { profile ->
            if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
                profile.copy(signaturePath = "", signatureLocked = false)
            } else {
                profile
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AoProfile())

    val accountInfo: StateFlow<LocalAccountInfo> = prefsRepo.accountInfoFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LocalAccountInfo())

    val insuranceTables: StateFlow<InsuranceTableMap> = loanRepo.insuranceTablesFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            DefaultInsuranceTables.DEFAULT_TABLES
        )

    val savedSimulations: StateFlow<List<SavedSimulation>> = loanRepo.savedSimulationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentRule: StateFlow<InsuranceRule?> = combine(
        _uiState,
        insuranceTables,
        formulaConfig
    ) { state, tables, config ->
        if (state.form.birthDateIso.isBlank()) null
        else LoanCalculator.getInsuranceRule(
            type = state.form.pensionType,
            birthIso = state.form.birthDateIso,
            referenceIso = state.form.printDateIso.ifBlank { LoanCalculator.todayIso() },
            tables = tables,
            config = config,
            preferredTier = state.form.selectedTier,
            institution = state.form.pensionInstitution
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val livePreview: StateFlow<LivePreview> = combine(
        _uiState,
        insuranceTables,
        formulaConfig
    ) { state, tables, config ->
        LoanCalculator.computeLivePreview(state.form, tables, config)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        LivePreview(null, null, null, null, false)
    )

    val filteredHistory: StateFlow<List<SavedSimulation>> = combine(
        savedSimulations,
        _uiState
    ) { list, state ->
        val q = state.historyQuery.trim().lowercase()
        if (q.isEmpty()) list
        else list.filter {
            it.result.customerName.lowercase().contains(q) ||
                it.result.nopen.lowercase().contains(q) ||
                it.result.pensionType.label.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var initialAccountChecked = false

    init {
        if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
            viewModelScope.launch {
                val current = prefsRepo.getAoProfileOnce()
                withContext(Dispatchers.IO) { deleteAoSignatureFiles() }
                if (current.signaturePath.isNotBlank() || current.signatureLocked) {
                    prefsRepo.saveSignature("", locked = false)
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.aoProfileFlow.collect { profile ->
                if (profile.name.isNotBlank()) {
                    _uiState.update { s ->
                        if (s.form.officerName.isBlank()) {
                            s.copy(form = s.form.copy(officerName = profile.name))
                        } else s
                    }
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.accountInfoFlow.collect { info ->
                if (!initialAccountChecked) {
                    initialAccountChecked = true
                    if (info.hasAccount) {
                        _uiState.update { it.copy(isUnlocked = false) }
                    }
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.loanFormulaConfigFlow.collect { config ->
                _uiState.update { state ->
                    val synced = syncRateFromConfig(state.form, config)
                    if (synced != state.form) state.copy(form = synced) else state
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun updateForm(transform: (LoanFormState) -> LoanFormState) {
        val config = formulaConfig.value
        _uiState.update { state ->
            val rawNext = transform(state.form)
            val synced = syncRateFromConfig(rawNext, config)
            state.copy(
                form = synced,
                latestResult = null
            )
        }
    }

    fun setPensionType(type: PensionType) {
        updateForm { it.copy(pensionType = type) }
    }

    fun setPensionInstitution(institution: PensionInstitution) {
        updateForm { it.copy(pensionInstitution = institution) }
    }

    fun setLoanProgram(program: LoanProgram) {
        val config = formulaConfig.value
        val activeTier = resolveActiveTier(_uiState.value.form, config)
        if (!config.isProgramAvailable(program, activeTier)) {
            emitMessage("Program ${program.label} tidak tersedia untuk tier ${activeTier.label}.")
            return
        }
        updateForm { it.copy(loanProgram = program) }
    }

    fun setProductTier(tier: ProductTier?) {
        updateForm { current ->
            val adjustedProgram = if (tier == ProductTier.PLATINUM_PLUS && current.loanProgram == LoanProgram.MIKRO) {
                LoanProgram.NEW
            } else {
                current.loanProgram
            }
            current.copy(selectedTier = tier, loanProgram = adjustedProgram)
        }
    }

    fun setRateMode(mode: RateMode) {
        val config = formulaConfig.value
        _uiState.update { state ->
            val nextForm = when (mode) {
                RateMode.TABLE -> syncRateFromConfig(state.form.copy(rateMode = RateMode.TABLE), config)
                RateMode.PROMO -> {
                    val prefillRate = if (state.form.rateMode == RateMode.TABLE && config.promoEnabled) {
                        formatTableRate(config.promoRatePercent)
                    } else {
                        state.form.ratePercentText
                    }
                    state.form.copy(rateMode = RateMode.PROMO, ratePercentText = prefillRate)
                }
            }
            state.copy(form = nextForm, latestResult = null)
        }
    }

    fun applyPromoRate() {
        val config = formulaConfig.value
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    rateMode = RateMode.PROMO,
                    ratePercentText = formatTableRate(config.promoRatePercent)
                ),
                latestResult = null
            )
        }
    }

    fun setInputMode(mode: InputMode) {
        updateForm { current ->
            if (mode == InputMode.MANUAL) {
                val rule = currentRule.value
                current.copy(
                    inputMode = mode,
                    manualTenorText = current.manualTenorText.ifBlank { rule?.transactionMaxTenor?.toString() ?: "" },
                    manualInsuranceRateText = current.manualInsuranceRateText.ifBlank {
                        rule?.let { r -> LoanCalculator.formatRate(r.ratePercent) } ?: ""
                    }
                )
            } else {
                current.copy(inputMode = mode)
            }
        }
    }

    fun setBlockMode(mode: BlockMode) {
        updateForm { it.copy(blockMode = mode) }
    }

    fun calculateSimulation() {
        val state = _uiState.value
        when (val outcome = LoanCalculator.calculate(state.form, insuranceTables.value, adminRatePercent.value, formulaConfig.value)) {
            is CalculationOutcome.Success -> {
                _uiState.update {
                    it.copy(
                        latestResult = outcome.result,
                        activeTab = AppTab.REPORT
                    )
                }
                emitMessage("Simulasi berhasil dihitung.")
            }
            else -> {
                val dialog = toAlertDialogState(outcome)
                _uiState.update { it.copy(latestResult = null, dialog = dialog) }
            }
        }
    }

    private fun toAlertDialogState(outcome: CalculationOutcome): AlertDialogState = when (outcome) {
        is CalculationOutcome.PlafondExceeded -> AlertDialogState.PlafondExceeded(
            installment = outcome.installment,
            maxInstallment = outcome.maxInstallment,
            maxDsrPercent = outcome.maxDsrPercent,
            tierLabel = outcome.tierLabel,
            actualDsrPercent = outcome.actualDsrPercent,
            suggestedMaxPlafond = outcome.suggestedMaxPlafond,
            isMikro = outcome.isMikro,
        )
        is CalculationOutcome.TenorExceeded -> AlertDialogState.TenorExceeded(
            requested = outcome.requestedTenor,
            maxAllowed = outcome.maxTenor,
            targetAge = outcome.targetAge,
            isPlatinumPlus = outcome.isPlatinumPlus,
            title = outcome.title,
            reason = outcome.reason,
        )
        is CalculationOutcome.ValidationError -> AlertDialogState.Info(
            title = outcome.title,
            message = outcome.message,
        )
        is CalculationOutcome.Success -> AlertDialogState.Info("", "")
    }

    fun dismissDialog() {
        _uiState.update { it.copy(dialog = null) }
    }

    fun requestResetForm() {
        _uiState.update { it.copy(showResetConfirm = true) }
    }

    fun dismissResetForm() {
        _uiState.update { it.copy(showResetConfirm = false) }
    }

    fun confirmResetForm() {
        val aoName = aoProfile.value.name
        val config = formulaConfig.value
        _uiState.update {
            val fresh = LoanFormState(
                officerName = aoName,
                printDateIso = LoanCalculator.todayIso(),
                stampDigits = config.defaultStampAmount.toString()
            )
            it.copy(
                showResetConfirm = false,
                latestResult = null,
                form = syncRateFromConfig(fresh, config)
            )
        }
        emitMessage("Formulir dikosongkan.")
    }

    fun saveCurrentSimulation() {
        val result = _uiState.value.latestResult
        if (result == null) {
            calculateSimulation()
            return
        }
        val form = _uiState.value.form
        viewModelScope.launch {
            loanRepo.saveSimulation(form, result)
            emitMessage("Simulasi disimpan ke perangkat ini.")
        }
    }

    fun openSavedSimulation(saved: SavedSimulation) {
        _uiState.update {
            it.copy(
                form = saved.form,
                latestResult = saved.result,
                activeTab = AppTab.REPORT
            )
        }
        emitMessage("Simulasi ${saved.result.customerName.ifBlank { "tersimpan" }} dibuka.")
    }

    fun recalculateCurrentSimulation() {
        val config = formulaConfig.value
        _uiState.update { state ->
            state.copy(
                form = syncRateFromConfig(state.form, config),
                latestResult = null,
                activeTab = AppTab.CALCULATOR
            )
        }
        emitMessage("Data dimuat kembali ke Simulasi. Silakan hitung ulang atau sesuaikan.")
    }

    fun recalculateSavedSimulation(saved: SavedSimulation) {
        val config = formulaConfig.value
        _uiState.update { state ->
            state.copy(
                form = syncRateFromConfig(saved.form, config),
                latestResult = null,
                activeTab = AppTab.CALCULATOR
            )
        }
        val name = saved.result.customerName.ifBlank { "tersimpan" }
        emitMessage("Data $name dimuat ke Simulasi untuk hitung ulang.")
    }

    fun deleteSavedSimulation(id: Long) {
        viewModelScope.launch {
            loanRepo.deleteSimulation(id)
            emitMessage("Simulasi dihapus.")
        }
    }

    fun updateHistoryQuery(query: String) {
        _uiState.update { it.copy(historyQuery = query) }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkMode(enabled) }
    }

    fun saveAdminRatePercent(ratePercent: Double) {
        viewModelScope.launch {
            prefsRepo.saveAdminRatePercent(ratePercent)
            _uiState.update { it.copy(latestResult = null) }
            emitMessage("Biaya administrasi diatur ke ${LoanCalculator.formatAdminRate(ratePercent)}%.")
        }
    }

    fun saveFormulaConfig(config: LoanFormulaConfig) {
        viewModelScope.launch {
            prefsRepo.saveLoanFormulaConfig(config)
            _uiState.update { state ->
                state.copy(
                    form = syncRateFromConfig(state.form, config),
                    latestResult = null
                )
            }
            emitMessage("Pengaturan rumus & tabel bunga disimpan.")
        }
    }

    fun resetFormulaConfig() {
        viewModelScope.launch {
            prefsRepo.resetLoanFormulaConfig()
            val defaults = LoanFormulaConfig.DEFAULT
            _uiState.update { state ->
                state.copy(
                    form = syncRateFromConfig(state.form, defaults),
                    latestResult = null
                )
            }
            emitMessage("Pengaturan rumus dikembalikan ke standar Kopnuspos.")
        }
    }

    private fun validateAgeAndProgram(form: LoanFormState): InsuranceRule? {
        if (form.birthDateIso.isBlank()) return null
        val config = formulaConfig.value
        val tables = insuranceTables.value
        val refDate = form.printDateIso.ifBlank { LoanCalculator.todayIso() }
        val age = LoanCalculator.calculateAge(form.birthDateIso, refDate)
        if (age == null) {
            _uiState.update {
                it.copy(
                    latestResult = null,
                    dialog = AlertDialogState.Info(
                        "Tanggal Lahir Tidak Valid",
                        "Tanggal lahir tidak valid atau melebihi tanggal cetak simulasi."
                    )
                )
            }
            return null
        }
        val rule = LoanCalculator.getInsuranceRule(
            type = form.pensionType,
            birthIso = form.birthDateIso,
            referenceIso = refDate,
            tables = tables,
            config = config,
            preferredTier = form.selectedTier,
            institution = form.pensionInstitution,
        )
        if (rule == null) {
            _uiState.update {
                it.copy(
                    latestResult = null,
                    dialog = AlertDialogState.Info(
                        config.entryAgeValidationTitle(form.pensionType, age, form.pensionInstitution),
                        config.entryAgeValidationMessage(
                            type = form.pensionType,
                            age = age,
                            institution = form.pensionInstitution,
                            preferredTier = form.selectedTier,
                            tables = tables,
                        )
                    )
                )
            }
            return null
        }
        if (!config.isProgramAvailable(form.loanProgram, rule.productTier)) {
            _uiState.update {
                it.copy(
                    latestResult = null,
                    dialog = AlertDialogState.Info(
                        "Program Tidak Tersedia",
                        if (form.loanProgram == LoanProgram.MIKRO && rule.productTier == ProductTier.PLATINUM_PLUS) {
                            "Program Mikro hanya tersedia untuk produk Regular dan Platinum (tidak tersedia pada Platinum Plus). Silakan pilih program New, Take Over, atau Top Up."
                        } else {
                            "Program ${form.loanProgram.label} tidak tersedia untuk produk ${rule.productTier.label}."
                        }
                    )
                )
            }
            return null
        }
        return rule
    }

    fun applyMaxPlafond() {
        val form = _uiState.value.form
        val validatedRule = if (form.birthDateIso.isNotBlank()) {
            validateAgeAndProgram(form) ?: return
        } else null
        val salary = LoanCalculator.parseMoney(form.salaryDigits)
        if (salary == null || salary <= 0.0) {
            emitMessage("Isi Gaji Bersih terlebih dahulu.")
            return
        }
        val tenor = if (form.inputMode == InputMode.AUTO) {
            (validatedRule ?: currentRule.value)?.transactionMaxTenor
        } else {
            form.manualTenorText.trim().toIntOrNull()
        }
        if (tenor == null || tenor <= 0) {
            emitMessage("Pilih Tanggal Lahir atau isi Tenor terlebih dahulu.")
            return
        }
        val interestRate = LoanCalculator.parsePercent(form.ratePercentText)
        if (interestRate == null || interestRate < 0.0) {
            emitMessage("Isi bunga per bulan (%) dengan benar.")
            return
        }
        val config = formulaConfig.value
        val activeTier = validatedRule?.productTier ?: resolveActiveTier(form, config)
        val refDate = form.printDateIso.ifBlank { LoanCalculator.todayIso() }
        val age = if (form.birthDateIso.isNotBlank()) LoanCalculator.calculateAge(form.birthDateIso, refDate) else null
        val tierCap = age?.let {
            config.maxPlafondCapFor(form.pensionType, form.loanProgram, activeTier, it.years)
        }
        val dsrRatio = config.maxDsrRatioFor(activeTier)
        val maxPlafond = LoanCalculator.calculateMaxPlafond(salary, tenor, interestRate, dsrRatio, tierCap)
        if (maxPlafond == null) {
            emitMessage("Plafond maksimal tidak dapat dihitung dengan nilai saat ini.")
            return
        }
        updateForm { it.copy(plafondDigits = maxPlafond.toString()) }
        val capNote = if (tierCap != null && maxPlafond == tierCap) {
            " (dibatasi plafon ${activeTier.label} Rp ${LoanCalculator.formatRupiah(tierCap.toDouble())})"
        } else ""
        emitMessage("Plafond maksimal: Rp ${LoanCalculator.formatRupiah(maxPlafond.toDouble())}$capNote")
    }

    fun openTenorComparison() {
        val state = _uiState.value
        val form = state.form
        val config = formulaConfig.value
        val tables = insuranceTables.value
        if (form.birthDateIso.isNotBlank()) {
            validateAgeAndProgram(form) ?: return
        }
        val scenarios = LoanCalculator.generateTenorScenarios(
            form = form,
            tables = tables,
            adminRatePercent = adminRatePercent.value,
            config = config
        )
        if (scenarios.isEmpty()) {
            _uiState.update {
                it.copy(
                    dialog = AlertDialogState.Info(
                        "Data Belum Lengkap",
                        "Isi tanggal lahir, gaji bersih, plafond, dan bunga terlebih dahulu untuk membandingkan skenario tenor."
                    )
                )
            }
            return
        }
        _uiState.update {
            it.copy(showTenorComparison = true, comparisonScenarios = scenarios)
        }
    }

    fun dismissTenorComparison() {
        _uiState.update { it.copy(showTenorComparison = false) }
    }

    fun selectTenorScenario(scenario: TenorScenario) {
        _uiState.update { state ->
            val updatedForm = if (scenario.isMaxTenor) {
                state.form.copy(inputMode = InputMode.AUTO)
            } else {
                state.form.copy(
                    inputMode = InputMode.MANUAL,
                    manualTenorText = scenario.tenorMonths.toString(),
                    manualInsuranceRateText = LoanCalculator.formatRate(scenario.insuranceRatePercent)
                )
            }
            state.copy(
                form = updatedForm,
                latestResult = null,
                showTenorComparison = false
            )
        }
        emitMessage("Skenario ${scenario.tenorMonths} bulan dipilih.")
    }

    suspend fun getAoProfileOnce(): AoProfile = prefsRepo.getAoProfileOnce()

    fun saveAoProfile(
        name: String,
        phone: String,
        role: String = "ACCOUNT OFFICER",
        nip: String = "",
        branch: String = ""
    ) {
        if (name.trim().isEmpty()) {
            emitMessage("Nama AO wajib diisi.")
            return
        }
        val cleanRole = role.trim().ifEmpty { "ACCOUNT OFFICER" }
        viewModelScope.launch {
            prefsRepo.saveAoProfile(name, phone, cleanRole, nip, branch)
            _uiState.update { s ->
                s.copy(form = s.form.copy(officerName = name.trim()))
            }
            emitMessage("Profil AO disimpan & disinkronkan ke Simulasi, Formulir, dan KopnusCam.")
        }
    }

    fun saveAoSignature(bitmap: Bitmap) {
        if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
            clearAoSignatureSilently()
            emitMessage(com.example.form.util.SignatureFeaturePolicy.DISABLED_MESSAGE)
            return
        }
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) { writeAoSignaturePng(bitmap) }
            prefsRepo.saveSignature(path, locked = true)
            emitMessage("Tanda tangan AO disimpan dan dikunci.")
        }
    }

    /**
     * Saves either a background-removed gallery PNG ("png:<base64>") or vector stroke signature
     * from the shared SignatureSlotCard into the main AO PNG file and syncs to Pengaturan Cabang.
     */
    fun saveAoSignatureEncoded(encoded: String, onSynced: (String) -> Unit = {}) {
        if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
            clearAoSignatureSilently()
            onSynced("")
            emitMessage(com.example.form.util.SignatureFeaturePolicy.DISABLED_MESSAGE)
            return
        }
        viewModelScope.launch {
            if (encoded.isBlank()) {
                withContext(Dispatchers.IO) { deleteAoSignatureFiles() }
                prefsRepo.saveSignature("", locked = false)
                onSynced("")
                emitMessage("Tanda tangan AO dihapus dari Pengaturan & Formulir.")
                return@launch
            }
            val savedPath = withContext(Dispatchers.IO) {
                val bmp = com.example.form.util.SignatureCodec.renderToBitmap(encoded)
                    ?: return@withContext ""
                val path = writeAoSignaturePng(bmp)
                bmp.recycle()
                path
            }
            if (savedPath.isBlank()) {
                emitMessage("Gagal memproses tanda tangan. Silakan coba lagi.")
                return@launch
            }
            prefsRepo.saveSignature(savedPath, locked = true)
            onSynced(encoded)
            emitMessage("Tanda tangan AO disimpan & disinkronkan ke Formulir.")
        }
    }

    fun saveAoSignatureSizeLevel(level: Int, onSynced: (Int) -> Unit = {}) {
        val clamped = com.example.form.util.SignatureSizeHelper.clamp(level)
        viewModelScope.launch {
            prefsRepo.saveAoSignatureSizeLevel(clamped)
            onSynced(clamped)
        }
    }

    /**
     * Mirrors AO name, NIP, branch, signature, and signature size saved inside Formulir -> Pengaturan Cabang
     * back into the main Pengaturan profile (preserving Nomor HP AO and Jabatan).
     */
    fun syncAoFromForm(
        name: String,
        nip: String = "",
        branch: String = "",
        encodedSignature: String,
        previousFormSignature: String = "",
        aoSigSize: Int? = null
    ) {
        viewModelScope.launch {
            val current = prefsRepo.getAoProfileOnce()
            val cleanName = name.trim()
            val cleanNip = nip.trim()
            val cleanBranch = branch.trim()
            val targetName = if (cleanName.isNotBlank()) cleanName else current.name
            val targetNip = if (cleanNip.isNotBlank()) cleanNip else current.nip
            val targetBranch = if (cleanBranch.isNotBlank()) cleanBranch else current.branch
            if (targetName != current.name || targetNip != current.nip || targetBranch != current.branch) {
                prefsRepo.saveAoProfile(
                    name = targetName,
                    phone = current.phone,
                    role = current.role.ifBlank { "ACCOUNT OFFICER" },
                    nip = targetNip,
                    branch = targetBranch
                )
                if (targetName != current.name) {
                    _uiState.update { s ->
                        s.copy(form = s.form.copy(officerName = targetName))
                    }
                }
            }
            if (aoSigSize != null) {
                val clamped = com.example.form.util.SignatureSizeHelper.clamp(aoSigSize)
                if (clamped != current.signatureSizeLevel) {
                    prefsRepo.saveAoSignatureSizeLevel(clamped)
                }
            }
            if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
                if (current.signaturePath.isNotBlank() || current.signatureLocked) {
                    withContext(Dispatchers.IO) { deleteAoSignatureFiles() }
                    prefsRepo.saveSignature("", locked = false)
                }
                return@launch
            }
            if (encodedSignature == previousFormSignature) return@launch
            if (encodedSignature.isBlank()) {
                if (current.signaturePath.isNotBlank()) {
                    withContext(Dispatchers.IO) { deleteAoSignatureFiles() }
                    prefsRepo.saveSignature("", locked = false)
                }
            } else {
                val savedPath = withContext(Dispatchers.IO) {
                    val bmp = com.example.form.util.SignatureCodec.renderToBitmap(encodedSignature)
                        ?: return@withContext ""
                    val path = writeAoSignaturePng(bmp)
                    bmp.recycle()
                    path
                }
                if (savedPath.isNotBlank()) {
                    prefsRepo.saveSignature(savedPath, locked = true)
                }
            }
        }
    }

    /**
     * Mirrors AO profile saved inside KopnusCam back into main Pengaturan & Simulasi
     * (preserving Nomor HP AO and signature).
     */
    fun syncAoFromCam(
        name: String,
        role: String,
        nip: String,
        branch: String
    ) {
        viewModelScope.launch {
            val current = prefsRepo.getAoProfileOnce()
            val targetName = name.trim().ifEmpty { current.name }
            val targetRole = role.trim().ifEmpty { "ACCOUNT OFFICER" }
            val targetNip = nip.trim()
            val targetBranch = branch.trim()
            if (targetName == current.name &&
                targetRole == current.role &&
                targetNip == current.nip &&
                targetBranch == current.branch
            ) {
                return@launch
            }
            prefsRepo.saveAoProfile(
                name = targetName,
                phone = current.phone,
                role = targetRole,
                nip = targetNip,
                branch = targetBranch
            )
            if (targetName != current.name) {
                _uiState.update { s ->
                    s.copy(form = s.form.copy(officerName = targetName))
                }
            }
        }
    }

    private fun writeAoSignaturePng(bitmap: Bitmap): String {
        deleteAoSignatureFiles()
        val file = File(appContext.filesDir, "ao_signature_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file.absolutePath
    }

    private fun deleteAoSignatureFiles() {
        appContext.filesDir.listFiles()?.forEach { file ->
            if (file.name == "ao_signature.png" ||
                (file.name.startsWith("ao_signature_") && file.name.endsWith(".png"))
            ) {
                file.delete()
            }
        }
    }

    private fun clearAoSignatureSilently() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { deleteAoSignatureFiles() }
            prefsRepo.saveSignature("", locked = false)
        }
    }

    fun unlockAoSignature() {
        if (com.example.form.util.SignatureFeaturePolicy.SIGNATURES_TEMPORARILY_DISABLED) {
            emitMessage(com.example.form.util.SignatureFeaturePolicy.DISABLED_MESSAGE)
            return
        }
        viewModelScope.launch {
            prefsRepo.setSignatureLocked(false)
            emitMessage("Tanda tangan dibuka untuk diubah.")
        }
    }

    fun clearAoSignature() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { deleteAoSignatureFiles() }
            prefsRepo.saveSignature("", locked = false)
            emitMessage("Tanda tangan dihapus.")
        }
    }

    fun setInsuranceMasterVisible(visible: Boolean) {
        _uiState.update { it.copy(showInsuranceMaster = visible) }
    }

    fun saveInsuranceTables(tables: InsuranceTableMap) {
        viewModelScope.launch {
            loanRepo.saveInsuranceTables(tables)
            _uiState.update { it.copy(showInsuranceMaster = false, latestResult = null) }
            emitMessage("Master tabel asuransi berhasil disimpan.")
        }
    }

    fun resetInsuranceTables() {
        viewModelScope.launch {
            loanRepo.resetInsuranceTables()
            _uiState.update { it.copy(latestResult = null) }
            emitMessage("Tabel asuransi dipulihkan ke nilai awal.")
        }
    }

    fun openSimulationPdfPreview(result: SimulationResult) {
        _uiState.update { it.copy(previewSimulationResult = result) }
    }

    fun dismissSimulationPdfPreview() {
        _uiState.update { it.copy(previewSimulationResult = null) }
    }

    fun calculateAndPreviewPdf() {
        val state = _uiState.value
        when (val outcome = LoanCalculator.calculate(state.form, insuranceTables.value, adminRatePercent.value, formulaConfig.value)) {
            is CalculationOutcome.Success -> {
                _uiState.update {
                    it.copy(
                        latestResult = outcome.result,
                        previewSimulationResult = outcome.result
                    )
                }
            }
            else -> {
                _uiState.update {
                    it.copy(
                        latestResult = null,
                        previewSimulationResult = null,
                        dialog = toAlertDialogState(outcome)
                    )
                }
            }
        }
    }

    fun calculateAndPrintPdf(context: Context) {
        val state = _uiState.value
        when (val outcome = LoanCalculator.calculate(state.form, insuranceTables.value, adminRatePercent.value, formulaConfig.value)) {
            is CalculationOutcome.Success -> {
                _uiState.update { it.copy(latestResult = outcome.result) }
                printSimulationPdf(context, outcome.result)
            }
            else -> {
                _uiState.update {
                    it.copy(
                        latestResult = null,
                        previewSimulationResult = null,
                        dialog = toAlertDialogState(outcome)
                    )
                }
            }
        }
    }

    fun printSimulationPdf(context: Context, overrideResult: SimulationResult? = null) {
        val result = overrideResult ?: _uiState.value.latestResult ?: run {
            emitMessage("Hitung simulasi terlebih dahulu.")
            return
        }
        val profile = aoProfile.value
        _uiState.update { it.copy(isExportingPdf = true) }
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    PdfAndQrExporter.generateReportPdf(
                        context = appContext,
                        result = result,
                        aoPhone = profile.phone,
                        signaturePath = profile.signaturePath,
                        signatureSizeLevel = profile.signatureSizeLevel
                    )
                }
            }
            _uiState.update { it.copy(isExportingPdf = false) }
            outcome.onSuccess { pdfFile ->
                val jobName = "Laporan_Simulasi_${result.customerName.ifBlank { "Kopnus" }}"
                com.example.form.pdf.PdfPrintHelper.printA4Pdf(
                    context = context,
                    pdfFile = pdfFile,
                    jobName = jobName,
                    forceLandscape = false
                )
            }.onFailure { err ->
                emitMessage("Gagal menyiapkan cetak PDF: ${err.message}")
            }
        }
    }

    fun exportPdf(context: Context, share: Boolean, overrideResult: SimulationResult? = null) {
        val result = overrideResult ?: _uiState.value.latestResult ?: run {
            emitMessage("Hitung simulasi terlebih dahulu.")
            return
        }
        val profile = aoProfile.value
        _uiState.update { it.copy(isExportingPdf = true) }
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val file = PdfAndQrExporter.generateReportPdf(
                        context = appContext,
                        result = result,
                        aoPhone = profile.phone,
                        signaturePath = profile.signaturePath,
                        signatureSizeLevel = profile.signatureSizeLevel
                    )
                    if (share) {
                        file to null
                    } else {
                        val savedPath = PdfAndQrExporter.savePdfToDownloads(appContext, file).getOrThrow()
                        file to savedPath
                    }
                }
            }
            _uiState.update { it.copy(isExportingPdf = false) }
            outcome.onSuccess { (file, savedPath) ->
                if (share) {
                    PdfAndQrExporter.sharePdf(
                        context = context,
                        pdfFile = file,
                        title = "Laporan Simulasi - ${result.customerName}"
                    )
                } else {
                    emitMessage("PDF disimpan di $savedPath")
                }
            }.onFailure { err ->
                emitMessage("Gagal menyiapkan PDF: ${err.message}")
            }
        }
    }

    fun shareWhatsApp(context: Context, overrideResult: SimulationResult? = null) {
        val result = overrideResult ?: _uiState.value.latestResult ?: run {
            emitMessage("Hitung simulasi terlebih dahulu.")
            return
        }
        PdfAndQrExporter.shareToWhatsApp(context, LoanCalculator.buildWhatsAppMessage(result))
    }

    // Offline ML Kit e-KTP Scan Actions
    fun openKtpCamera() {
        _uiState.update { it.copy(showKtpCamera = true) }
    }

    fun closeKtpCamera() {
        _uiState.update { it.copy(showKtpCamera = false) }
    }

    fun notifyCameraPermissionDenied() {
        _uiState.update {
            it.copy(
                dialog = AlertDialogState.Info(
                    "Izin Kamera Diperlukan",
                    "Aktifkan izin kamera agar bingkai panduan scan e-KTP bisa tampil. Anda tetap bisa memilih foto e-KTP dari tombol Galeri."
                )
            )
        }
    }

    fun scanKtpFromUri(
        uri: android.net.Uri,
        tempFileToDelete: File? = null,
        cropSpec: KtpCropSpec? = null
    ) {
        _uiState.update { it.copy(isScanningKtp = true, showKtpCamera = false) }
        viewModelScope.launch {
            val outcome = KtpOcrScanner.scanFromUri(appContext, uri, tempFileToDelete, cropSpec)
            _uiState.update { it.copy(isScanningKtp = false) }
            outcome.onSuccess { scanResult ->
                _uiState.update { it.copy(ktpReviewResult = scanResult) }
                if (!scanResult.hasAnyData) {
                    emitMessage("Teks e-KTP belum terbaca jelas. Silakan isi atau foto ulang.")
                }
            }.onFailure { err ->
                emitMessage("Gagal membaca foto KTP: ${err.message ?: "coba foto ulang"}")
            }
        }
    }

    fun applyKtpResult(name: String, birthDateIso: String, birthPlace: String = "") {
        val currentScan = _uiState.value.ktpReviewResult
        val config = formulaConfig.value
        val cleanBirthPlace = birthPlace.trim().uppercase()
            .ifBlank { currentScan?.birthPlace?.trim()?.uppercase().orEmpty() }
        _uiState.update { state ->
            val updatedForm = state.form.copy(
                customerName = if (name.isNotBlank()) name else state.form.customerName,
                birthDateIso = if (birthDateIso.isNotBlank()) birthDateIso else state.form.birthDateIso
            )
            state.copy(
                ktpReviewResult = null,
                latestResult = null,
                lastKtpNik = currentScan?.nik ?: state.lastKtpNik,
                lastKtpName = if (name.isNotBlank()) name else state.lastKtpName,
                lastKtpBirthPlace = cleanBirthPlace.ifBlank { state.lastKtpBirthPlace },
                form = syncRateFromConfig(updatedForm, config)
            )
        }
        emitMessage("Data e-KTP berhasil diisi ke formulir.")
    }

    fun openFormFromCurrentSimulation() {
        val result = _uiState.value.latestResult ?: run {
            emitMessage("Hitung simulasi terlebih dahulu.")
            return
        }
        openFormWithSimulation(result)
    }

    fun openFormWithSimulation(result: SimulationResult) {
        val state = _uiState.value
        val isSameKtpCustomer = state.lastKtpName.isNotBlank() &&
            state.lastKtpName.equals(result.customerName, ignoreCase = true)
        val matchingNik = if (!state.lastKtpNik.isNullOrBlank() && isSameKtpCustomer) {
            state.lastKtpNik
        } else null
        val matchingBirthPlace = if (state.lastKtpBirthPlace.isNotBlank() && isSameKtpCustomer) {
            state.lastKtpBirthPlace
        } else null
        val prefill = SimulationToFormMapper.toFormPayload(
            result = result,
            aoProfile = aoProfile.value,
            scannedNik = matchingNik,
            scannedBirthPlace = matchingBirthPlace
        )
        _uiState.update {
            it.copy(
                pendingFormPrefill = prefill,
                activeTab = AppTab.FORM
            )
        }
        emitMessage("Data simulasi diteruskan ke formulir pengajuan.")
    }

    fun consumePendingFormPrefill() {
        _uiState.update { it.copy(pendingFormPrefill = null) }
    }

    fun dismissKtpReview() {
        _uiState.update { it.copy(ktpReviewResult = null) }
    }

    fun selectThemeStyle(style: AppThemeStyle) {
        viewModelScope.launch {
            prefsRepo.saveAppThemeStyle(style, applyDefaultBatik = true)
            emitMessage("Tema diganti ke ${style.displayName}.")
        }
    }

    fun selectBatikMotif(motif: BatikMotif) {
        viewModelScope.launch {
            prefsRepo.saveBatikMotif(motif)
            val label = if (motif == BatikMotif.NONE) "Motif batik dimatikan" else "Motif Batik ${motif.label} aktif"
            emitMessage(label)
        }
    }

    // Local AO Auth Actions
    fun login(username: String, password: String) {
        viewModelScope.launch {
            prefsRepo.verifyLogin(username, password)
                .onSuccess {
                    val cleanUser = username.trim()
                    _uiState.update { it.copy(isUnlocked = true, authError = "") }
                    emitMessage("Selamat datang, $cleanUser.")
                    _authTransitionEvent.tryEmit(AuthTransitionEvent.LoginSuccess(cleanUser))
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authError = err.message ?: "Login gagal.") }
                }
        }
    }

    fun register(username: String, password: String, confirm: String) {
        if (password != confirm) {
            _uiState.update { it.copy(authError = "Konfirmasi password tidak sama.") }
            return
        }
        viewModelScope.launch {
            prefsRepo.registerAccount(username, password)
                .onSuccess { code ->
                    _uiState.update {
                        it.copy(
                            authRecoveryCode = code,
                            authRecoveryUser = username.trim(),
                            authError = ""
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authError = err.message ?: "Registrasi gagal.") }
                }
        }
    }

    fun recoverPassword(username: String, code: String, newPassword: String) {
        viewModelScope.launch {
            prefsRepo.resetPasswordWithRecovery(username, code, newPassword)
                .onSuccess {
                    _uiState.update { it.copy(authError = "") }
                    emitMessage("Password berhasil diubah. Silakan login.")
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authError = err.message ?: "Pemulihan gagal.") }
                }
        }
    }

    fun dismissRecoveryCard() {
        _uiState.update {
            it.copy(authRecoveryCode = null, authRecoveryUser = "", isUnlocked = false, authError = "")
        }
        emitMessage("Akun tersimpan. Silakan login menggunakan username yang didaftarkan.")
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = "") }
    }

    fun saveRecoveryCard(username: String, code: String) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                val bmp = PdfAndQrExporter.generateRecoveryCardBitmap(username, code)
                PdfAndQrExporter.saveBitmapToGallery(appContext, bmp, "Kartu-Pemulihan-AO.png")
            }
            saved.onSuccess { path ->
                emitMessage("Kartu pemulihan disimpan ke $path")
            }.onFailure { err ->
                emitMessage("Gagal menyimpan kartu: ${err.message}")
            }
        }
    }

    fun lockApp() {
        _uiState.update { it.copy(isUnlocked = false, authError = "") }
    }

    fun setLogoutConfirmVisible(visible: Boolean) {
        _uiState.update { it.copy(showLogoutConfirm = visible) }
    }

    fun confirmLogout() {
        _uiState.update { it.copy(showLogoutConfirm = false, isUnlocked = false, authError = "") }
        _authTransitionEvent.tryEmit(AuthTransitionEvent.LogoutSuccess())
    }

    fun notifyUseLogoutToExit() {
        emitMessage("Tekan tombol Log Out di pojok kanan atas untuk ke halaman login.")
    }

    fun setExitConfirmVisible(visible: Boolean) {
        _uiState.update { it.copy(showExitConfirm = visible) }
    }

    fun exportSimulationsToUri(context: Context, uri: android.net.Uri) {
        viewModelScope.launch {
            val sims = withContext(Dispatchers.IO) { loanRepo.getAllSimulationsOnce() }
            if (sims.isEmpty()) {
                emitMessage("Belum ada laporan simulasi untuk diekspor.")
                return@launch
            }
            val json = loanRepo.exportSimulationsToJson(sims)
            com.example.data.UnifiedBackupManager.writeJsonToUri(context, uri, json)
                .onSuccess {
                    emitMessage("${sims.size} laporan simulasi berhasil diekspor.")
                }
                .onFailure { err ->
                    emitMessage("Gagal mengekspor simulasi: ${err.localizedMessage ?: "Coba lokasi lain."}")
                }
        }
    }

    fun shareSimulationsBackup(context: Context, fileName: String) {
        viewModelScope.launch {
            val sims = withContext(Dispatchers.IO) { loanRepo.getAllSimulationsOnce() }
            if (sims.isEmpty()) {
                emitMessage("Belum ada laporan simulasi untuk dibagikan.")
                return@launch
            }
            val json = loanRepo.exportSimulationsToJson(sims)
            com.example.data.UnifiedBackupManager.shareBackupJson(context, json, fileName)
        }
    }

    fun exportFullBackupToUri(
        context: Context,
        uri: android.net.Uri,
        formDocs: List<com.example.form.model.LoanApplicationDoc>
    ) {
        viewModelScope.launch {
            val sims = withContext(Dispatchers.IO) { loanRepo.getAllSimulationsOnce() }
            if (sims.isEmpty() && formDocs.isEmpty()) {
                emitMessage("Belum ada data simulasi maupun formulir untuk dicadangkan.")
                return@launch
            }
            val json = com.example.data.UnifiedBackupManager.buildCombinedBackupJson(loanRepo, sims, formDocs)
            com.example.data.UnifiedBackupManager.writeJsonToUri(context, uri, json)
                .onSuccess {
                    emitMessage("Cadangan berhasil disimpan (${sims.size} simulasi, ${formDocs.size} formulir).")
                }
                .onFailure { err ->
                    emitMessage("Gagal menyimpan cadangan: ${err.localizedMessage ?: "Coba lokasi lain."}")
                }
        }
    }

    fun shareFullBackup(
        context: Context,
        formDocs: List<com.example.form.model.LoanApplicationDoc>,
        fileName: String
    ) {
        viewModelScope.launch {
            val sims = withContext(Dispatchers.IO) { loanRepo.getAllSimulationsOnce() }
            if (sims.isEmpty() && formDocs.isEmpty()) {
                emitMessage("Belum ada data simulasi maupun formulir untuk dibagikan.")
                return@launch
            }
            val json = com.example.data.UnifiedBackupManager.buildCombinedBackupJson(loanRepo, sims, formDocs)
            com.example.data.UnifiedBackupManager.shareBackupJson(context, json, fileName)
        }
    }

    fun importBackupFromUri(
        context: Context,
        uri: android.net.Uri,
        importFormDocs: suspend (String) -> Result<Int>
    ) {
        viewModelScope.launch {
            val readResult = com.example.data.UnifiedBackupManager.readJsonFromUri(context, uri)
            val rawJson = readResult.getOrElse { err ->
                emitMessage(err.localizedMessage ?: "Gagal membaca file cadangan.")
                return@launch
            }
            when (com.example.data.UnifiedBackupManager.detectFormat(rawJson)) {
                com.example.data.BackupFileType.FULL -> {
                    val simRes = loanRepo.importSimulationsFromJson(rawJson)
                    val formRes = importFormDocs(rawJson)
                    val simCount = simRes.getOrElse { err ->
                        emitMessage("Gagal import simulasi: ${err.localizedMessage ?: "Format tidak valid."}")
                        return@launch
                    }
                    val formCount = formRes.getOrElse { err ->
                        emitMessage("Gagal import formulir: ${err.localizedMessage ?: "Format tidak valid."}")
                        return@launch
                    }
                    emitMessage("Berhasil pulihkan $simCount simulasi baru & $formCount berkas formulir.")
                }
                com.example.data.BackupFileType.SIMULATIONS -> {
                    loanRepo.importSimulationsFromJson(rawJson)
                        .onSuccess { count ->
                            if (count > 0) {
                                emitMessage("Berhasil import $count laporan simulasi.")
                            } else {
                                emitMessage("Semua simulasi dalam file ini sudah ada di perangkat.")
                            }
                        }
                        .onFailure { err ->
                            emitMessage(err.localizedMessage ?: "File cadangan simulasi tidak valid.")
                        }
                }
                com.example.data.BackupFileType.APPLICATIONS -> {
                    importFormDocs(rawJson)
                        .onSuccess { count ->
                            emitMessage("Berhasil import $count berkas formulir nasabah.")
                        }
                        .onFailure { err ->
                            emitMessage(err.localizedMessage ?: "File cadangan formulir tidak valid.")
                        }
                }
                com.example.data.BackupFileType.LAYOUT -> {
                    emitMessage("Ini file cadangan posisi printer. Import melalui menu Formulir → Pengaturan.")
                }
                com.example.data.BackupFileType.UNKNOWN -> {
                    emitMessage("Format file tidak dikenali. Pilih file .json hasil Export dari aplikasi ini.")
                }
            }
        }
    }

    private fun resolveActiveTier(form: LoanFormState, config: LoanFormulaConfig): ProductTier {
        if (form.birthDateIso.isBlank()) return form.selectedTier ?: ProductTier.REGULAR
        val refDate = form.printDateIso.ifBlank { LoanCalculator.todayIso() }
        val age = LoanCalculator.calculateAge(form.birthDateIso, refDate)
            ?: return form.selectedTier ?: ProductTier.REGULAR
        return config.resolveTier(form.pensionType, age.years, form.selectedTier, age.months, form.pensionInstitution)
    }

    private fun syncRateFromConfig(form: LoanFormState, config: LoanFormulaConfig): LoanFormState {
        val refDate = form.printDateIso.ifBlank { LoanCalculator.todayIso() }
        val age = if (form.birthDateIso.isNotBlank()) LoanCalculator.calculateAge(form.birthDateIso, refDate) else null
        val cleanedSelectedTier = if (age != null && form.selectedTier != null) {
            val eligible = config.eligibleTiers(form.pensionType, age.years, age.months, form.pensionInstitution)
            if (form.selectedTier in eligible) form.selectedTier else null
        } else {
            form.selectedTier
        }
        val activeTier = if (age != null) {
            config.resolveTier(form.pensionType, age.years, cleanedSelectedTier, age.months, form.pensionInstitution)
        } else {
            cleanedSelectedTier ?: ProductTier.REGULAR
        }
        val resolvedProgram = if (!config.isProgramAvailable(form.loanProgram, activeTier)) {
            LoanProgram.NEW
        } else {
            form.loanProgram
        }
        val baseForm = form.copy(
            selectedTier = cleanedSelectedTier,
            loanProgram = resolvedProgram
        )
        if (baseForm.rateMode != RateMode.TABLE) return baseForm
        val tableRate = config.resolveRatePercent(baseForm.pensionType, baseForm.loanProgram, activeTier)
            ?: return baseForm
        return baseForm.copy(ratePercentText = formatTableRate(tableRate))
    }

    private fun formatTableRate(rate: Double): String = String.format(Locale.US, "%.2f", rate)

    private fun emitMessage(message: String) {
        _snackbar.tryEmit(message)
    }

    class Factory(
        private val appContext: Context,
        private val loanRepo: LoanRepository,
        private val prefsRepo: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(appContext, loanRepo, prefsRepo) as T
        }
    }
}
