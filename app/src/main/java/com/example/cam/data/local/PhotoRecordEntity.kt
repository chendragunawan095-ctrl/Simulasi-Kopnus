package com.example.cam.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "photo_records")
data class PhotoRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaUri: String,
    val fileName: String,
    val employeeName: String,
    val employeeNip: String,
    val employeeRole: String,
    val branchName: String,
    val activityNote: String,
    val latitude: Double?,
    val longitude: Double?,
    val altitude: Double?,
    val accuracyMeters: Float?,
    val compassLabel: String,
    val fullAddress: String,
    val timestampMillis: Long,
    val beautyPreset: String,
    val beautyPercent: Int,
    val stampStyle: String,
    val verificationCode: String = "",
    val securityLevel: String = "Terverifikasi",
    val trustScore: Int = 100,
    val customerName: String = "",
    val visitStatus: String = "",
    val visitNote: String = "",
    val geofenceStatus: String = "",
    val geofenceInside: Boolean? = null,
    val geofenceDistanceMeters: Float? = null,
    val addressPending: Boolean = false,
)
