package com.example.form.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "loan_applications")
data class LoanApplicationEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val nik: String,
    val nopen: String,
    val mitraBayar: String,
    val jenisPinjaman: String,
    val plafon: Long,
    val status: String,
    val payloadJson: String,
    val selectedFormsJson: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "branch_defaults")
data class BranchDefaultsEntity(
    @PrimaryKey val id: String = "branch",
    val kotaCabang: String = "Muara Bungo",
    val namaCabang: String = "Muara Bungo",
    val petugasNama: String = "",
    val petugasNik: String = "",
    val diperiksaOleh: String = "",
    val adminNik: String = "",
    val ccoNama: String = "",
    val ccoNik: String = "",
    val mengetahuiNama: String = "JON EKA SAPUTRA",
    val mengetahuiJabatan: String = "Kepala Kantor Cabang",
    val kacabNama: String = "",
    val kacabNik: String = "",
    val kacabNoRek: String = "",
    val aoSignature: String = "",
    val adminSignature: String = "",
    val kacabSignature: String = "",
    val aoSigSize: Int = 0,
    val adminSigSize: Int = 0,
    val kacabSigSize: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface LoanDao {
    @Query("SELECT * FROM loan_applications ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<LoanApplicationEntity>>

    @Query("SELECT * FROM loan_applications WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LoanApplicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LoanApplicationEntity)

    @Query("UPDATE loan_applications SET status = :status, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long)

    @Query("DELETE FROM loan_applications WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM branch_defaults WHERE id = 'branch' LIMIT 1")
    fun observeBranchDefaults(): Flow<BranchDefaultsEntity?>

    @Query("SELECT * FROM branch_defaults WHERE id = 'branch' LIMIT 1")
    suspend fun getBranchDefaults(): BranchDefaultsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBranchDefaults(entity: BranchDefaultsEntity)
}

@Database(
    entities = [LoanApplicationEntity::class, BranchDefaultsEntity::class],
    version = 5,
    exportSchema = false
)
abstract class KopnusDatabase : RoomDatabase() {
    abstract fun loanDao(): LoanDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE branch_defaults ADD COLUMN adminNik TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE branch_defaults ADD COLUMN ccoNama TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE branch_defaults ADD COLUMN ccoNik TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE branch_defaults ADD COLUMN kacabNik TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE branch_defaults ADD COLUMN aoSignature TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE branch_defaults ADD COLUMN adminSignature TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE branch_defaults ADD COLUMN kacabSignature TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE branch_defaults ADD COLUMN aoSigSize INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE branch_defaults ADD COLUMN adminSigSize INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE branch_defaults ADD COLUMN kacabSigSize INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
