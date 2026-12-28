package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "simulations")
data class SimulationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val officerName: String,
    val printDateIso: String,
    val pensionTypeKey: String,
    val inputModeKey: String,
    val blockModeKey: String,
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
    val salaryDigits: String,
    val plafondDigits: String,
    val manualTenorText: String,
    val ratePercentText: String,
    val manualInsuranceRateText: String,
    val takeoverDigits: String,
    val manualBlockDigits: String,
    val stampDigits: String,
    val salary: Double,
    val plafond: Double,
    val tenorMonths: Int,
    val interestRatePercent: Double,
    val insuranceRatePercent: Double,
    val takeover: Double,
    val blockAmount: Double?,
    val insuranceAmount: Double,
    val adminRatePercent: Double = 4.0,
    val adminAmount: Double,
    val stampAmount: Double,
    val totalDeductions: Double,
    val netDisbursement: Double,
    val installment: Double,
    val remainingSalary: Double,
    val maxInstallment: Double
)

@Entity(
    tableName = "insurance_rates",
    primaryKeys = ["pensionTypeKey", "ageGroupIndex", "tenorMonths"]
)
data class InsuranceRateEntity(
    val pensionTypeKey: String,
    val ageGroupIndex: String,
    val tenorMonths: Int,
    val ratePercent: Double
)

@Dao
interface SimulationDao {
    @Query("SELECT * FROM simulations ORDER BY createdAt DESC LIMIT 500")
    fun observeAll(): Flow<List<SimulationEntity>>

    @Query("SELECT * FROM simulations ORDER BY createdAt DESC LIMIT 1000")
    suspend fun getAllOnce(): List<SimulationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SimulationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SimulationEntity>)

    @Query("DELETE FROM simulations WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface InsuranceRateDao {
    @Query("SELECT * FROM insurance_rates")
    fun observeAll(): Flow<List<InsuranceRateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<InsuranceRateEntity>)

    @Query("DELETE FROM insurance_rates")
    suspend fun clearAll()
}

@Database(
    entities = [SimulationEntity::class, InsuranceRateEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun simulationDao(): SimulationDao
    abstract fun insuranceRateDao(): InsuranceRateDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE simulations ADD COLUMN adminRatePercent REAL NOT NULL DEFAULT 4.0")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kopnuspos_local.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
