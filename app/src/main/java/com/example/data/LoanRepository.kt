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
}
