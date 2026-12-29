package com.example.scan.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScannedDocumentDao {
    @Query("SELECT * FROM scanned_documents ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ScannedDocument>>

    @Query("SELECT * FROM scanned_documents ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<ScannedDocument>

    @Query("SELECT * FROM scanned_documents WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ScannedDocument?>

    @Query("SELECT * FROM scanned_documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ScannedDocument?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: ScannedDocument)

    @Query("UPDATE scanned_documents SET title = :newTitle WHERE id = :id")
    suspend fun rename(id: String, newTitle: String)

    @Query("UPDATE scanned_documents SET folderName = :newFolder WHERE id = :id")
    suspend fun moveToFolder(id: String, newFolder: String)

    @Query("UPDATE scanned_documents SET sentToWaAt = :timestamp, sentCount = sentCount + 1 WHERE id IN (:ids)")
    suspend fun markSentToWa(ids: List<String>, timestamp: Long)

    @Query("DELETE FROM scanned_documents WHERE id = :id")
    suspend fun deleteById(id: String)
}
