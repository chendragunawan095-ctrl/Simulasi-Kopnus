package com.example.scan.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scanned_documents")
data class ScannedDocument(
    @PrimaryKey val id: String,
    val title: String,
    val pdfPath: String,
    val thumbnailPath: String,
    val pageCount: Int,
    val pdfSizeBytes: Long,
    val rawSizeBytes: Long,
    val paperSizeId: String,
    val qualityId: String,
    val filterId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val folderName: String = "",
    val docType: String = "",
    val devicePath: String = "",
    val sentToWaAt: Long = 0L,
    val sentCount: Int = 0,
)
