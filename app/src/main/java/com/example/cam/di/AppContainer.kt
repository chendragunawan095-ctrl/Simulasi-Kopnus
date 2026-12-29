package com.example.cam.di

import android.content.Context
import com.example.cam.data.local.KopnusposDatabase
import com.example.cam.data.preferences.UserPreferencesRepository
import com.example.cam.data.repository.PhotoHistoryRepository
import com.example.cam.engine.LocationTracker
import com.example.cam.engine.OfflineAddressSyncManager
import com.example.cam.engine.PhotoStorageManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = KopnusposDatabase.getInstance(appContext)

    val preferencesRepository = UserPreferencesRepository(appContext)
    val photoHistoryRepository = PhotoHistoryRepository(appContext, database.photoRecordDao())
    val locationTracker = LocationTracker(appContext)
    val photoStorageManager = PhotoStorageManager(appContext)
    val offlineAddressSyncManager = OfflineAddressSyncManager(appContext, database.photoRecordDao())
}
