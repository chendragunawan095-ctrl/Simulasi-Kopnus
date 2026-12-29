package com.example.scan.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ScannedDocument::class],
    version = 3,
    exportSchema = false,
)
abstract class KopnusDatabase : RoomDatabase() {
    abstract fun documentDao(): ScannedDocumentDao

    companion object {
        @Volatile
        private var INSTANCE: KopnusDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE scanned_documents ADD COLUMN folderName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE scanned_documents ADD COLUMN docType TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE scanned_documents ADD COLUMN devicePath TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE scanned_documents ADD COLUMN sentToWaAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE scanned_documents ADD COLUMN sentCount INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): KopnusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KopnusDatabase::class.java,
                    "kopnus_scan.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
