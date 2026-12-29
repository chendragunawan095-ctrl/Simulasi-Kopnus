package com.example.cam.engine

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import com.example.cam.data.local.PhotoRecordDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * Monitors network availability via ConnectivityManager and automatically resolves
 * full Indonesian street addresses for photos taken offline (poor field signal).
 */
class OfflineAddressSyncManager(
    private val context: Context,
    private val photoRecordDao: PhotoRecordDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val locale = Locale.forLanguageTag("id-ID")

    private val _isOnline = MutableStateFlow(checkOnlineNow())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private var registered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
            scope.launch { syncPendingAddresses() }
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkOnlineNow()
        }
    }

    fun start() {
        if (registered) return
        _isOnline.value = checkOnlineNow()
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(request, networkCallback)
            registered = true
        }
        if (_isOnline.value) {
            scope.launch { syncPendingAddresses() }
        }
    }

    fun stop() {
        if (!registered) return
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
        registered = false
    }

    suspend fun syncPendingAddresses(): Int = withContext(Dispatchers.IO) {
        if (_isSyncing.value || !checkOnlineNow() || !Geocoder.isPresent()) return@withContext 0
        val pending = photoRecordDao.getPendingAddressRecords()
        if (pending.isEmpty()) return@withContext 0

        _isSyncing.value = true
        var resolvedCount = 0
        try {
            val geocoder = Geocoder(context, locale)
            for (record in pending) {
                val lat = record.latitude ?: continue
                val lon = record.longitude ?: continue
                val addr = reverseGeocode(geocoder, lat, lon)
                val formatted = addr?.let { formatAddress(it) }.orEmpty()
                if (formatted.isNotBlank()) {
                    photoRecordDao.updateResolvedAddress(record.id, formatted)
                    resolvedCount++
                }
            }
        } finally {
            _isSyncing.value = false
        }
        resolvedCount
    }

    private fun checkOnlineNow(): Boolean {
        return runCatching {
            val net = connectivityManager.activeNetwork ?: return false
            val caps = connectivityManager.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    private suspend fun reverseGeocode(geocoder: Geocoder, lat: Double, lon: Double): Address? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCoroutine { cont ->
                    geocoder.getFromLocation(
                        lat,
                        lon,
                        1,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                cont.resume(addresses.firstOrNull())
                            }

                            override fun onError(errorMessage: String?) {
                                cont.resume(null)
                            }
                        },
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun formatAddress(address: Address): String {
        val street = listOfNotNull(
            address.thoroughfare?.takeIf { it.isNotBlank() },
            address.subThoroughfare?.takeIf { it.isNotBlank() },
        ).joinToString(" No. ").ifBlank {
            address.featureName?.takeIf { it.isNotBlank() && !it.contains("+") }.orEmpty()
        }
        val district = listOfNotNull(
            address.subLocality?.takeIf { it.isNotBlank() },
            address.locality?.takeIf { it.isNotBlank() },
        ).distinct().joinToString(", ")
        val cityProv = listOfNotNull(
            address.subAdminArea?.takeIf { it.isNotBlank() && it != address.locality },
            address.adminArea?.takeIf { it.isNotBlank() },
            address.postalCode?.takeIf { it.isNotBlank() },
        ).distinct().joinToString(", ")
        return listOf(street, district, cityProv)
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { address.getAddressLine(0).orEmpty() }
    }
}
