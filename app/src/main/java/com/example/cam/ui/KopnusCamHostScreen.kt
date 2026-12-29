package com.example.cam.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cam.data.model.EmployeeProfile
import com.example.cam.di.AppContainer
import com.example.cam.ui.theme.KopnusposCamTheme

@Composable
fun rememberKopnusCamViewModel(): MainViewModel {
    val context = LocalContext.current.applicationContext
    val container = remember(context) { AppContainer(context) }
    val factory = remember(container) {
        MainViewModel.Factory(
            preferencesRepository = container.preferencesRepository,
            photoHistoryRepository = container.photoHistoryRepository,
            locationTracker = container.locationTracker,
            photoStorageManager = container.photoStorageManager,
            offlineAddressSyncManager = container.offlineAddressSyncManager,
        )
    }
    return viewModel(key = "kopnus_cam_vm", factory = factory)
}

@Composable
fun KopnusCamHostScreen(
    viewModel: MainViewModel,
    onExitCam: () -> Unit,
    onProfileSaved: (EmployeeProfile) -> Unit,
    onOpenCentralSettings: (() -> Unit)? = null,
) {
    KopnusposCamTheme {
        KopnusposAppRoot(
            viewModel = viewModel,
            onExitCam = onExitCam,
            onProfileSaved = onProfileSaved,
            onOpenCentralSettings = onOpenCentralSettings,
        )
    }
}
