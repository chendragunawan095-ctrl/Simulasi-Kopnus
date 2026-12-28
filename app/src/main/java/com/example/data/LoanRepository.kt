package com.example.data

import com.example.domain.BlockMode
import com.example.domain.DefaultInsuranceTables
import com.example.domain.InputMode
import com.example.domain.InsuranceTableMap
import com.example.domain.LoanFormState
import com.example.domain.PensionType
import com.example.domain.SavedSimulation
import com.example.domain.SimulationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LoanRepository(
    private val simulationDao: SimulationDao,
    private val insuranceRateDao: InsuranceRateDao
) {
    val savedSimulationsFlow: Flow<List<SavedSimulation>> =
        simulationDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    val insuranceTablesFlow: Flow<InsuranceTableMap> =
        insuranceRateDao.observeAll().map { overrides ->
            if (overrides.isEmpty()) {
                DefaultInsuranceTables.DEFAULT_TABLES
            } else {
                mergeTables(DefaultInsuranceTables.DEFAULT_TABLES, overrides)
            }
        }

    suspend fun saveSimulation(form: LoanFormState, result: SimulationResult): Long {
        val entity = SimulationEntity(
            officerName = result.officerName,
            printDateIso = result.printDateIso,
            pensionTypeKey = result.pensionType.key,
            inputModeKey = result.inputMode.key,
            blockModeKey = result.blockMode.key,
            customerName = result.customerName,
            nopen = result.nopen,
            office = result.office,
            phone = result.phone,
            birthDateIso = result.birthDateIso,
            ageText = result.ageText,
            ageYears = result.ageYears,
            isPlatinumPlus = result.isPlatinumPlus,
            targetAge = result.targetAge,
            insuranceAgeGroup = result.insuranceAgeGroup,
            insuranceReferenceTenor = result.insuranceReferenceTenor,
            maxTenorAllowed = result.maxTenorAllowed,
            salaryDigits = form.salaryDigits,
            plafondDigits = form.plafondDigits,
            manualTenorText = form.manualTenorText,
            ratePercentText = form.ratePercentText,
            manualInsuranceRateText = form.manualInsuranceRateText,
            takeoverDigits = form.takeoverDigits,
            manualBlockDigits = form.manualBlockDigits,
            stampDigits = form.stampDigits,
            salary = result.salary,
            plafond = result.plafond,
            tenorMonths = result.tenorMonths,
            interestRatePercent = result.interestRatePercent,
            insuranceRatePercent = result.insuranceRatePercent,
            takeover = result.takeover,
            blockAmount = result.blockAmount,
            insuranceAmount = result.insuranceAmount,
            adminRatePercent = result.adminRatePercent,
            adminAmount = result.adminAmount,
            stampAmount = result.stampAmount,
            totalDeductions = result.totalDeductions,
            netDisbursement = result.netDisbursement,
            installment = result.installment,
            remainingSalary = result.remainingSalary,
            maxInstallment = result.maxInstallment
        )
        return simulationDao.insert(entity)
    }

    suspend fun deleteSimulation(id: Long) = simulationDao.deleteById(id)

    suspend fun getAllSimulationsOnce(): List<SavedSimulation> =
        simulationDao.getAllOnce().map { it.toDomain() }

    fun exportSimulationsJsonArray(items: List<SavedSimulation>): org.json.JSONArray {
        val arr = org.json.JSONArray()
        items.forEach { item ->
            val f = item.form
            val r = item.result
            val obj = org.json.JSONObject().apply {
                put("createdAt", item.createdAt)
                put("officerName", r.officerName)
                put("printDateIso", r.printDateIso)
                put("pensionTypeKey", r.pensionType.key)
                put("inputModeKey", r.inputMode.key)
                put("blockModeKey", r.blockMode.key)
                put("customerName", r.customerName)
                put("nopen", r.nopen)
                put("office", r.office)
                put("phone", r.phone)
                put("birthDateIso", r.birthDateIso)
                put("ageText", r.ageText)
                put("ageYears", r.ageYears)
                put("isPlatinumPlus", r.isPlatinumPlus)
                put("targetAge", r.targetAge)
                put("insuranceAgeGroup", r.insuranceAgeGroup)
                put("insuranceReferenceTenor", r.insuranceReferenceTenor)
                put("maxTenorAllowed", r.maxTenorAllowed)
                put("salaryDigits", f.salaryDigits)
                put("plafondDigits", f.plafondDigits)
                put("manualTenorText", f.manualTenorText)
                put("ratePercentText", f.ratePercentText)
                put("manualInsuranceRateText", f.manualInsuranceRateText)
                put("takeoverDigits", f.takeoverDigits)
                put("manualBlockDigits", f.manualBlockDigits)
                put("stampDigits", f.stampDigits)
                put("salary", r.salary)
                put("plafond", r.plafond)
                put("tenorMonths", r.tenorMonths)
                put("interestRatePercent", r.interestRatePercent)
                put("insuranceRatePercent", r.insuranceRatePercent)
                put("takeover", r.takeover)
                if (r.blockAmount != null) put("blockAmount", r.blockAmount)
                put("insuranceAmount", r.insuranceAmount)
                put("adminRatePercent", r.adminRatePercent)
                put("adminAmount", r.adminAmount)
                put("stampAmount", r.stampAmount)
                put("totalDeductions", r.totalDeductions)
                put("netDisbursement", r.netDisbursement)
                put("installment", r.installment)
                put("remainingSalary", r.remainingSalary)
                put("maxInstallment", r.maxInstallment)
            }
            arr.put(obj)
        }
        return arr
    }

    fun exportSimulationsToJson(items: List<SavedSimulation>): String {
        val root = org.json.JSONObject()
        root.put("format", SIMS_BACKUP_FORMAT_ID)
        root.put("version", SIMS_BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("count", items.size)
        root.put("simulations", exportSimulationsJsonArray(items))
        return root.toString(2)
    }

    suspend fun importSimulationsFromJson(rawJson: String): Result<Int> = try {
        val root = org.json.JSONObject(rawJson.trim())
        val format = root.optString("format", "")
        when {
            root.has("simulations") && (format.isBlank() || format == SIMS_BACKUP_FORMAT_ID || format == UnifiedBackupManager.FULL_BACKUP_FORMAT_ID) -> {
                val arr = root.getJSONArray("simulations")
                Result.success(importSimulationsFromArray(arr))
            }
            format == com.example.form.data.LoanRepository.APPS_BACKUP_FORMAT_ID -> {
                Result.failure(IllegalArgumentException("Ini file cadangan Formulir Nasabah, bukan Simulasi."))
            }
            format == com.example.form.data.PrinterCalibrationStore.BACKUP_FORMAT_ID -> {
                Result.failure(IllegalArgumentException("Ini file cadangan posisi printer, bukan file Simulasi."))
            }
            else -> {
                Result.failure(IllegalArgumentException("Format file tidak dikenali. Pilih file .json hasil Export Simulasi atau Cadangan Semua."))
            }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun importSimulationsFromArray(arr: org.json.JSONArray): Int {
        if (arr.length() > MAX_IMPORT_SIMULATIONS) {
            throw IllegalArgumentException("Maksimal $MAX_IMPORT_SIMULATIONS simulasi per file import.")
        }
        val existingKeys = simulationDao.getAllOnce().map {
            simulationSignature(it.createdAt, it.customerName, it.nopen, it.plafond, it.tenorMonths)
        }.toMutableSet()

        val toInsert = mutableListOf<SimulationEntity>()
        val now = System.currentTimeMillis()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val createdAt = o.optLong("createdAt", now).takeIf { it > 0L } ?: now
            val customerName = o.optString("customerName", "").take(120)
            val nopen = o.optString("nopen", "").take(60)
            val plafond = o.optDouble("plafond", 0.0).takeIf { it.isFinite() } ?: 0.0
            val tenorMonths = o.optInt("tenorMonths", 0)

            val sig = simulationSignature(createdAt, customerName, nopen, plafond, tenorMonths)
            if (!existingKeys.add(sig)) continue

            val blockAmt = if (o.has("blockAmount") && !o.isNull("blockAmount")) {
                o.optDouble("blockAmount", 0.0).takeIf { it.isFinite() }
            } else null

            toInsert.add(
                SimulationEntity(
                    id = 0,
                    createdAt = createdAt,
                    officerName = o.optString("officerName", "").take(120),
                    printDateIso = o.optString("printDateIso", ""),
                    pensionTypeKey = o.optString("pensionTypeKey", PensionType.SENDIRI.key),
                    inputModeKey = o.optString("inputModeKey", InputMode.AUTO.key),
                    blockModeKey = o.optString("blockModeKey", BlockMode.AUTO.key),
                    customerName = customerName,
                    nopen = nopen,
                    office = o.optString("office", ""),
                    phone = o.optString("phone", ""),
                    birthDateIso = o.optString("birthDateIso", ""),
                    ageText = o.optString("ageText", ""),
                    ageYears = o.optInt("ageYears", 0),
                    isPlatinumPlus = o.optBoolean("isPlatinumPlus", false),
                    targetAge = o.optInt("targetAge", 0),
                    insuranceAgeGroup = o.optString("insuranceAgeGroup", ""),
                    insuranceReferenceTenor = o.optInt("insuranceReferenceTenor", 0),
                    maxTenorAllowed = o.optInt("maxTenorAllowed", 0),
                    salaryDigits = o.optString("salaryDigits", ""),
                    plafondDigits = o.optString("plafondDigits", ""),
                    manualTenorText = o.optString("manualTenorText", ""),
                    ratePercentText = o.optString("ratePercentText", ""),
                    manualInsuranceRateText = o.optString("manualInsuranceRateText", ""),
                    takeoverDigits = o.optString("takeoverDigits", ""),
                    manualBlockDigits = o.optString("manualBlockDigits", ""),
                    stampDigits = o.optString("stampDigits", ""),
                    salary = o.optDouble("salary", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    plafond = plafond,
                    tenorMonths = tenorMonths,
                    interestRatePercent = o.optDouble("interestRatePercent", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    insuranceRatePercent = o.optDouble("insuranceRatePercent", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    takeover = o.optDouble("takeover", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    blockAmount = blockAmt,
                    insuranceAmount = o.optDouble("insuranceAmount", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    adminRatePercent = o.optDouble("adminRatePercent", 4.0).takeIf { it.isFinite() } ?: 4.0,
                    adminAmount = o.optDouble("adminAmount", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    stampAmount = o.optDouble("stampAmount", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    totalDeductions = o.optDouble("totalDeductions", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    netDisbursement = o.optDouble("netDisbursement", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    installment = o.optDouble("installment", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    remainingSalary = o.optDouble("remainingSalary", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    maxInstallment = o.optDouble("maxInstallment", 0.0).takeIf { it.isFinite() } ?: 0.0
                )
            )
        }
        if (toInsert.isNotEmpty()) {
            simulationDao.insertAll(toInsert)
        }
        return toInsert.size
    }

    private fun simulationSignature(
        createdAt: Long,
        customerName: String,
        nopen: String,
        plafond: Double,
        tenorMonths: Int
    ): String = "$createdAt|${customerName.trim().uppercase()}|${nopen.trim().uppercase()}|${plafond.toLong()}|$tenorMonths"

    suspend fun saveInsuranceTables(tables: InsuranceTableMap) {
        val entities = buildList {
            tables.forEach { (type, groups) ->
                groups.forEach { (groupIdx, rates) ->
                    rates.forEach { (tenor, rate) ->
                        add(
                            InsuranceRateEntity(
                                pensionTypeKey = type.key,
                                ageGroupIndex = groupIdx,
                                tenorMonths = tenor,
                                ratePercent = rate
                            )
                        )
                    }
                }
            }
        }
        insuranceRateDao.upsertAll(entities)
    }

    suspend fun resetInsuranceTables() {
        insuranceRateDao.clearAll()
    }

    private fun mergeTables(
        base: InsuranceTableMap,
        overrides: List<InsuranceRateEntity>
    ): InsuranceTableMap {
        val mutable = mutableMapOf<PensionType, MutableMap<String, MutableMap<Int, Double>>>()
        base.forEach { (type, groups) ->
            mutable[type] = groups.mapValuesTo(mutableMapOf()) { (_, rates) ->
                LinkedHashMap(rates)
            }
        }
        overrides.forEach { item ->
            val type = PensionType.fromKey(item.pensionTypeKey)
            val groupMap = mutable[type]?.get(item.ageGroupIndex)
            if (groupMap != null && item.tenorMonths in groupMap && item.ratePercent in 0.0..100.0) {
                groupMap[item.tenorMonths] = item.ratePercent
            }
        }
        return mutable
    }

    private fun SimulationEntity.toDomain(): SavedSimulation {
        val pensionType = PensionType.fromKey(pensionTypeKey)
        val inputMode = InputMode.fromKey(inputModeKey)
        val blockMode = BlockMode.fromKey(blockModeKey) ?: BlockMode.AUTO
        return SavedSimulation(
            id = id,
            createdAt = createdAt,
            form = LoanFormState(
                officerName = officerName,
                printDateIso = printDateIso,
                pensionType = pensionType,
                customerName = customerName,
                nopen = nopen,
                office = office,
                phone = phone,
                birthDateIso = birthDateIso,
                salaryDigits = salaryDigits,
                inputMode = inputMode,
                manualTenorText = manualTenorText,
                plafondDigits = plafondDigits,
                ratePercentText = ratePercentText,
                manualInsuranceRateText = manualInsuranceRateText,
                takeoverDigits = takeoverDigits,
                blockMode = blockMode,
                manualBlockDigits = manualBlockDigits,
                stampDigits = stampDigits
            ),
            result = SimulationResult(
                officerName = officerName,
                printDateIso = printDateIso,
                pensionType = pensionType,
                inputMode = inputMode,
                blockMode = blockMode,
                customerName = customerName,
                nopen = nopen,
                office = office,
                phone = phone,
                birthDateIso = birthDateIso,
                ageText = ageText,
                ageYears = ageYears,
                isPlatinumPlus = isPlatinumPlus,
                targetAge = targetAge,
                insuranceAgeGroup = insuranceAgeGroup,
                insuranceReferenceTenor = insuranceReferenceTenor,
                maxTenorAllowed = maxTenorAllowed,
                salary = salary,
                plafond = plafond,
                tenorMonths = tenorMonths,
                interestRatePercent = interestRatePercent,
                insuranceRatePercent = insuranceRatePercent,
                takeover = takeover,
                blockAmount = blockAmount,
                insuranceAmount = insuranceAmount,
                adminRatePercent = adminRatePercent,
                adminAmount = adminAmount,
                stampAmount = stampAmount,
                totalDeductions = totalDeductions,
                netDisbursement = netDisbursement,
                installment = installment,
                remainingSalary = remainingSalary,
                maxInstallment = maxInstallment
            )
        )
    }

    companion object {
        const val SIMS_BACKUP_FORMAT_ID = "kopnus_simulations_backup"
        const val SIMS_BACKUP_VERSION = 1
        private const val MAX_IMPORT_SIMULATIONS = 1000
    }
}
