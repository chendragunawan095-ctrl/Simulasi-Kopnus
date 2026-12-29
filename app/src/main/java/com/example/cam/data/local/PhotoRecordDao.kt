package com.example.cam.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoRecordDao {
    @Query("SELECT * FROM photo_records ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<PhotoRecordEntity>>

    @Query("SELECT * FROM photo_records")
    suspend fun getAllOnce(): List<PhotoRecordEntity>

    @Query("SELECT * FROM photo_records WHERE addressPending = 1 AND latitude IS NOT NULL AND longitude IS NOT NULL")
    suspend fun getPendingAddressRecords(): List<PhotoRecordEntity>

    @Query("UPDATE photo_records SET fullAddress = :address, addressPending = 0 WHERE id = :id")
    suspend fun updateResolvedAddress(id: Long, address: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: PhotoRecordEntity): Long

    @Query("DELETE FROM photo_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM photo_records WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT * FROM photo_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PhotoRecordEntity?
}
