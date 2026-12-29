package com.example.cam.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PhotoRecordEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class KopnusposDatabase : RoomDatabase() {
    abstract fun photoRecordDao(): PhotoRecordDao

    companion object {
        @Volatile
        private var instance: KopnusposDatabase? = null

        fun getInstance(context: Context): KopnusposDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KopnusposDatabase::class.java,
                    "kopnuspos_cam.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
