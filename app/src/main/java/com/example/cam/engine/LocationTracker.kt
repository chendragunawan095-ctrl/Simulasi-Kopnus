package com.example.cam.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.location.Address
import android.location.Geocoder
import android.location.GnssStatus
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Surface
import androidx.core.content.ContextCompat
import com.example.cam.data.model.GpsData
import com.example.cam.data.model.GpsStatus
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class LocationTracker(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val geocoderLocale = Locale.forLanguageTag("id-ID")
    private val antiFakeDetector = AntiFakeGpsDetector(context)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _gpsState = MutableStateFlow(GpsData(status = GpsStatus.PERMISSION_REQUIRED))
    val gpsState: StateFlow<GpsData> = _gpsState.asStateFlow()

    private var isTrackingLocation = false
    private var isTrackingCompass = false
    private var isTrackingGnss = false
    @Volatile
    private var compassPaused = false
    private var lastGeocodedLat: Double? = null
    private var lastGeocodedLon: Double? = null
    private var satellitesUsed = 0
    private var satellitesVisible = 0
    private var lastGnssUpdateMillis = 0L

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var gravityValues: FloatArray? = null
    private var magneticValues: FloatArray? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { handleNewLocation(it) }
        }
    }

    private val gnssCallback = object : GnssStatus.Callback() {
        override fun onSatelliteStatusChanged(status: GnssStatus) {
            var used = 0
            val count = status.satelliteCount
            for (i in 0 until count) {
                if (status.usedInFix(i)) used++
            }
            satellitesVisible = count
            satellitesUsed = used
            lastGnssUpdateMillis = System.currentTimeMillis()
            _gpsState.update { current ->
                current.copy(
                    security = current.security.copy(
                        satellitesUsed = used,
                        satellitesVisible = count,
                    ),
                )
            }
        }
    }

    private val compassListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    updateHeadingFromMatrix()
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    gravityValues = event.values.clone()
                    computeFallbackHeading()
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    magneticValues = event.values.clone()
                    computeFallbackHeading()
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private fun computeFallbackHeading() {
        val g = gravityValues ?: return
        val m = magneticValues ?: return
        if (SensorManager.getRotationMatrix(rotationMatrix, null, g, m)) {
            updateHeadingFromMatrix()
        }
    }

    private fun updateHeadingFromMatrix() {
        if (compassPaused) return
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
            ?: Surface.ROTATION_0
        val (axisX, axisY) = when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
        SensorManager.getOrientation(remappedMatrix, orientationAngles)
        val azimuthDeg = ((Math.toDegrees(orientationAngles[0].toDouble()).toFloat()) + 360f) % 360f
        _gpsState.update { current ->
            val prev = current.compassDegrees
            if (prev == null || kotlin.math.abs(angleDiff(prev, azimuthDeg)) >= 2f) {
                current.copy(compassDegrees = azimuthDeg)
            } else {
                current
            }
        }
    }

    private fun angleDiff(a: Float, b: Float): Float {
        var diff = (b - a) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(): Boolean {
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    fun startTracking() {
        startCompass()
        val envReport = antiFakeDetector.inspectEnvironmentOnly(satellitesUsed, satellitesVisible)
        if (!hasLocationPermission()) {
            _gpsState.update { it.copy(status = GpsStatus.PERMISSION_REQUIRED, security = envReport) }
            return
        }
        if (!isLocationEnabled()) {
            _gpsState.update { it.copy(status = GpsStatus.LOCATION_DISABLED, security = envReport) }
            return
        }
        startGnssMonitor()
        if (isTrackingLocation) return

        val currentStatus = if (_gpsState.value.hasCoordinates) GpsStatus.LOCKED else GpsStatus.SEARCHING
        _gpsState.update { it.copy(status = currentStatus, security = envReport) }

        try {
            fusedClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    handleNewLocation(location)
                }
            }

            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3_000L)
                .setMinUpdateIntervalMillis(1_500L)
                .setWaitForAccurateLocation(false)
                .build()

            fusedClient.requestLocationUpdates(
                request,
                locationCallback,
                Looper.getMainLooper(),
            )
            isTrackingLocation = true
        } catch (_: SecurityException) {
            _gpsState.update { it.copy(status = GpsStatus.PERMISSION_REQUIRED) }
        }
    }

    fun refreshNow() {
        val envReport = antiFakeDetector.inspectEnvironmentOnly(satellitesUsed, satellitesVisible)
        if (!hasLocationPermission()) {
            _gpsState.update { it.copy(status = GpsStatus.PERMISSION_REQUIRED, security = envReport) }
            return
        }
        if (!isLocationEnabled()) {
            _gpsState.update { it.copy(status = GpsStatus.LOCATION_DISABLED, security = envReport) }
            return
        }
        if (!_gpsState.value.hasCoordinates) {
            _gpsState.update { it.copy(status = GpsStatus.SEARCHING, security = envReport) }
        }
        antiFakeDetector.resetHistory()
        try {
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        lastGeocodedLat = null
                        lastGeocodedLon = null
                        handleNewLocation(location)
                    }
                }
        } catch (_: SecurityException) {
            _gpsState.update { it.copy(status = GpsStatus.PERMISSION_REQUIRED) }
        }
        if (!isTrackingLocation) {
            startTracking()
        }
    }

    fun setCompassPaused(paused: Boolean) {
        compassPaused = paused
    }

    fun stopTracking() {
        if (isTrackingLocation) {
            fusedClient.removeLocationUpdates(locationCallback)
            isTrackingLocation = false
        }
        if (isTrackingGnss) {
            runCatching { locationManager.unregisterGnssStatusCallback(gnssCallback) }
            isTrackingGnss = false
        }
        if (isTrackingCompass) {
            sensorManager.unregisterListener(compassListener)
            isTrackingCompass = false
        }
    }

    private fun startGnssMonitor() {
        if (isTrackingGnss) return
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine) return
        try {
            locationManager.registerGnssStatusCallback(gnssCallback, mainHandler)
            isTrackingGnss = true
        } catch (_: SecurityException) {
            // Skip silently if permission revoked mid-flight
        } catch (_: Exception) {
            // Older/virtual devices without GNSS callback support
        }
    }

    private fun startCompass() {
        if (isTrackingCompass) return
        val rotSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotSensor != null) {
            sensorManager.registerListener(compassListener, rotSensor, SensorManager.SENSOR_DELAY_UI)
            isTrackingCompass = true
        } else {
            val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val mag = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            if (accel != null && mag != null) {
                sensorManager.registerListener(compassListener, accel, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(compassListener, mag, SensorManager.SENSOR_DELAY_UI)
                isTrackingCompass = true
            }
        }
    }

    private fun handleNewLocation(location: Location) {
        val securityReport = antiFakeDetector.evaluateLocation(
            location = location,
            satellitesUsed = satellitesUsed,
            satellitesVisible = satellitesVisible,
            lastGnssUpdateMillis = lastGnssUpdateMillis,
        )

        _gpsState.update { current ->
            current.copy(
                status = GpsStatus.LOCKED,
                latitude = location.latitude,
                longitude = location.longitude,
                altitude = if (location.hasAltitude()) location.altitude else current.altitude,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else current.accuracyMeters,
                updatedAtMillis = System.currentTimeMillis(),
                gpsUtcTimeMillis = if (location.time > 0L) location.time else current.gpsUtcTimeMillis,
                security = securityReport,
            )
        }

        val prevLat = lastGeocodedLat
        val prevLon = lastGeocodedLon
        val shouldGeocode = if (prevLat == null || prevLon == null) {
            true
        } else {
            val results = FloatArray(1)
            Location.distanceBetween(prevLat, prevLon, location.latitude, location.longitude, results)
            results[0] >= 15f
        }

        if (shouldGeocode) {
            lastGeocodedLat = location.latitude
            lastGeocodedLon = location.longitude
            scope.launch {
                val address = reverseGeocode(location.latitude, location.longitude)
                if (address != null) {
                    applyAddress(address)
                }
            }
        }
    }

    private suspend fun reverseGeocode(lat: Double, lon: Double): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, geocoderLocale)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCoroutine { continuation ->
                    geocoder.getFromLocation(
                        lat,
                        lon,
                        1,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                continuation.resume(addresses.firstOrNull())
                            }

                            override fun onError(errorMessage: String?) {
                                continuation.resume(null)
                            }
                        },
                    )
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun applyAddress(address: Address) {
        val streetParts = listOfNotNull(
            address.thoroughfare?.takeIf { it.isNotBlank() },
            address.subThoroughfare?.takeIf { it.isNotBlank() },
        ).joinToString(" No. ").ifBlank {
            address.featureName?.takeIf {
                it.isNotBlank() && !it.contains("+")
            }.orEmpty()
        }

        val districtParts = listOfNotNull(
            address.subLocality?.takeIf { it.isNotBlank() },
            address.locality?.takeIf { it.isNotBlank() },
        ).distinct().joinToString(", ")

        val cityProvParts = listOfNotNull(
            address.subAdminArea?.takeIf { it.isNotBlank() && it != address.locality },
            address.adminArea?.takeIf { it.isNotBlank() },
            address.postalCode?.takeIf { it.isNotBlank() },
        ).distinct().joinToString(", ")

        val full = listOf(streetParts, districtParts, cityProvParts)
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { address.getAddressLine(0).orEmpty() }

        _gpsState.update { current ->
            current.copy(
                streetAddress = streetParts,
                districtAddress = districtParts,
                cityProvincePostal = cityProvParts,
                fullAddress = full,
            )
        }
    }
}
