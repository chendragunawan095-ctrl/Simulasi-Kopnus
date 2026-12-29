package com.example.cam.data.repository

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.cam.data.local.PhotoRecordDao
import com.example.cam.data.local.PhotoRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException

class PhotoHistoryRepository(
    private val context: Context,
    private val photoRecordDao: PhotoRecordDao,
) {
    val allPhotos: Flow<List<PhotoRecordEntity>> = photoRecordDao.observeAll()

    suspend fun saveRecord(record: PhotoRecordEntity): Long {
        return photoRecordDao.insert(record)
    }

    suspend fun deletePhoto(record: PhotoRecordEntity) {
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(record.mediaUri)
                when (uri.scheme) {
                    "content" -> context.contentResolver.delete(uri, null, null)
                    "file" -> uri.path?.let { File(it).delete() }
                    else -> Unit
                }
            }
            photoRecordDao.deleteById(record.id)
        }
    }

    /**
     * Checks all saved records against the device MediaStore / filesystem.
     * Removes any database entry whose photo was deleted or moved to Trash in the system Gallery.
     * Never removes records when access throws a SecurityException or unexpected error.
     */
    suspend fun pruneDeletedFromGallery(): Int = withContext(Dispatchers.IO) {
        val records = photoRecordDao.getAllOnce()
        if (records.isEmpty()) return@withContext 0

        val missingIds = mutableListOf<Long>()
        for (record in records) {
            if (!isMediaStillPresent(record.mediaUri)) {
                missingIds.add(record.id)
            }
        }
        if (missingIds.isNotEmpty()) {
            photoRecordDao.deleteByIds(missingIds)
        }
        missingIds.size
    }

    private fun isMediaStillPresent(uriString: String): Boolean {
        if (uriString.isBlank()) return false
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return when (uri.scheme) {
            "file" -> {
                val path = uri.path ?: return false
                File(path).exists()
            }
            "content" -> checkContentUriExists(uri)
            else -> true
        }
    }

    private fun checkContentUriExists(uri: Uri): Boolean {
        return try {
            val projection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.IS_TRASHED)
            } else {
                arrayOf(MediaStore.MediaColumns._ID)
            }
            val cursor = try {
                context.contentResolver.query(uri, projection, null, null, null)
            } catch (_: IllegalArgumentException) {
                // Fallback for providers that don't expose IS_TRASHED column
                context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns._ID), null, null, null)
            }
            if (cursor != null) {
                cursor.use { c ->
                    if (!c.moveToFirst()) return false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val trashIdx = c.getColumnIndex(MediaStore.MediaColumns.IS_TRASHED)
                        if (trashIdx >= 0 && c.getInt(trashIdx) == 1) {
                            return false
                        }
                    }
                    true
                }
            } else {
                // Null cursor: confirm with openAssetFileDescriptor
                try {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
                } catch (_: FileNotFoundException) {
                    false
                }
            }
        } catch (_: SecurityException) {
            // Do not falsely delete records when read permission is temporarily unavailable
            true
        } catch (_: Exception) {
            true
        }
    }
}
