package com.example.cam.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.cam.data.model.BeautyPreset
import com.example.cam.data.model.BeautySettings
import com.example.cam.data.model.EmployeeProfile
import com.example.cam.data.model.GeofenceConfig
import com.example.cam.data.model.PhotoQualitySettings
import com.example.cam.data.model.PhotoResolutionOption
import com.example.cam.data.model.StampPosition
import com.example.cam.data.model.StampPreferences
import com.example.cam.data.model.StampStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kopnuspos_cam_prefs",
)

data class StoredAppSettings(
    val profile: EmployeeProfile = EmployeeProfile(),
    val beauty: BeautySettings = BeautySettings(),
    val stamp: StampPreferences = StampPreferences(),
    val geofence: GeofenceConfig = GeofenceConfig(),
    val photoQuality: PhotoQualitySettings = PhotoQualitySettings(),
    val hasSeenWelcomePrompt: Boolean = false,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val EMPLOYEE_NAME = stringPreferencesKey("employee_name")
        val EMPLOYEE_NIP = stringPreferencesKey("employee_nip")
        val EMPLOYEE_ROLE = stringPreferencesKey("employee_role")
        val BRANCH_NAME = stringPreferencesKey("branch_name")
        val DEFAULT_ACTIVITY = stringPreferencesKey("default_activity")

        val BEAUTY_PRESET = stringPreferencesKey("beauty_preset")
        val BEAUTY_SMOOTH = floatPreferencesKey("beauty_smooth")
        val BEAUTY_BRIGHTEN = floatPreferencesKey("beauty_brighten")
        val BEAUTY_WARMTH = floatPreferencesKey("beauty_warmth")
        val BEAUTY_DESHINE = floatPreferencesKey("beauty_deshine")
        val BEAUTY_CLARITY = floatPreferencesKey("beauty_clarity")
        val BEAUTY_TEMPERATURE = floatPreferencesKey("beauty_temperature")

        val STAMP_STYLE = stringPreferencesKey("stamp_style")
        val STAMP_POSITION = stringPreferencesKey("stamp_position")
        val SHOW_LOGO = booleanPreferencesKey("show_logo")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val SHOW_ALTITUDE = booleanPreferencesKey("show_altitude")
        val SHOW_COMPASS = booleanPreferencesKey("show_compass")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val SHUTTER_FEEDBACK = booleanPreferencesKey("shutter_feedback")
        val STRICT_ANTI_FAKE = booleanPreferencesKey("strict_anti_fake_gps")
        val SHOW_VERIFY_CODE = booleanPreferencesKey("show_verify_code")
        val SHOW_MINI_MAP = booleanPreferencesKey("show_mini_map")

        val GEOFENCE_ENABLED = booleanPreferencesKey("geofence_enabled")
        val GEOFENCE_LABEL = stringPreferencesKey("geofence_label")
        val GEOFENCE_LAT = doublePreferencesKey("geofence_lat")
        val GEOFENCE_LON = doublePreferencesKey("geofence_lon")
        val GEOFENCE_RADIUS = floatPreferencesKey("geofence_radius")

        val PHOTO_RESOLUTION = stringPreferencesKey("photo_resolution")
        val PHOTO_JPEG_QUALITY = intPreferencesKey("photo_jpeg_quality")

        val WELCOME_SEEN = booleanPreferencesKey("welcome_seen")
    }

    val settingsFlow: Flow<StoredAppSettings> = context.dataStore.data.map { prefs ->
        val preset = BeautyPreset.fromId(prefs[Keys.BEAUTY_PRESET] ?: BeautyPreset.REAL_SKIN.id)
        StoredAppSettings(
            profile = EmployeeProfile(
                name = prefs[Keys.EMPLOYEE_NAME] ?: "",
                nip = prefs[Keys.EMPLOYEE_NIP] ?: "",
                role = prefs[Keys.EMPLOYEE_ROLE] ?: "ACCOUNT OFFICER",
                branch = prefs[Keys.BRANCH_NAME] ?: "",
                defaultActivity = prefs[Keys.DEFAULT_ACTIVITY] ?: "Kunjungan Nasabah",
            ),
            beauty = BeautySettings(
                preset = preset,
                smoothLevel = prefs[Keys.BEAUTY_SMOOTH] ?: preset.smooth,
                brightenLevel = prefs[Keys.BEAUTY_BRIGHTEN] ?: preset.brighten,
                warmthLevel = prefs[Keys.BEAUTY_WARMTH] ?: preset.warmth,
                deShineLevel = prefs[Keys.BEAUTY_DESHINE] ?: preset.deShine,
                clarityLevel = prefs[Keys.BEAUTY_CLARITY] ?: preset.clarity,
                temperature = prefs[Keys.BEAUTY_TEMPERATURE] ?: preset.temperature,
            ),
            stamp = StampPreferences(
                style = StampStyle.fromId(prefs[Keys.STAMP_STYLE] ?: StampStyle.GLASS.id),
                position = StampPosition.fromId(
                    prefs[Keys.STAMP_POSITION] ?: StampPosition.BOTTOM_FULL.id,
                ),
                showLogo = prefs[Keys.SHOW_LOGO] ?: true,
                showSeconds = prefs[Keys.SHOW_SECONDS] ?: true,
                showAltitude = prefs[Keys.SHOW_ALTITUDE] ?: true,
                showCompass = prefs[Keys.SHOW_COMPASS] ?: true,
                showGrid = prefs[Keys.SHOW_GRID] ?: false,
                shutterFeedback = prefs[Keys.SHUTTER_FEEDBACK] ?: true,
                strictAntiFakeGps = prefs[Keys.STRICT_ANTI_FAKE] ?: true,
                showVerificationCode = prefs[Keys.SHOW_VERIFY_CODE] ?: true,
                showMiniMap = prefs[Keys.SHOW_MINI_MAP] ?: true,
            ),
            geofence = GeofenceConfig(
                enabled = prefs[Keys.GEOFENCE_ENABLED] ?: false,
                label = prefs[Keys.GEOFENCE_LABEL] ?: "",
                targetLat = prefs[Keys.GEOFENCE_LAT],
                targetLon = prefs[Keys.GEOFENCE_LON],
                radiusMeters = prefs[Keys.GEOFENCE_RADIUS] ?: 150f,
            ),
            photoQuality = PhotoQualitySettings(
                resolution = PhotoResolutionOption.fromId(
                    prefs[Keys.PHOTO_RESOLUTION] ?: PhotoResolutionOption.MAX_DEVICE.id,
                ),
                jpegQuality = (prefs[Keys.PHOTO_JPEG_QUALITY] ?: 100).coerceIn(70, 100),
            ),
            hasSeenWelcomePrompt = prefs[Keys.WELCOME_SEEN] ?: false,
        )
    }

    suspend fun saveProfile(profile: EmployeeProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EMPLOYEE_NAME] = profile.name.trim()
            prefs[Keys.EMPLOYEE_NIP] = profile.nip.trim()
            prefs[Keys.EMPLOYEE_ROLE] = profile.role.trim().ifEmpty { "ACCOUNT OFFICER" }
            prefs[Keys.BRANCH_NAME] = profile.branch.trim()
            prefs[Keys.DEFAULT_ACTIVITY] = profile.defaultActivity.trim()
                .ifEmpty { "Kunjungan Nasabah" }
            prefs[Keys.WELCOME_SEEN] = true
        }
    }

    suspend fun markWelcomeSeen() {
        context.dataStore.edit { prefs ->
            prefs[Keys.WELCOME_SEEN] = true
        }
    }

    suspend fun saveBeautySettings(settings: BeautySettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BEAUTY_PRESET] = settings.preset.id
            prefs[Keys.BEAUTY_SMOOTH] = settings.smoothLevel.coerceIn(0f, 1f)
            prefs[Keys.BEAUTY_BRIGHTEN] = settings.brightenLevel.coerceIn(0f, 1f)
            prefs[Keys.BEAUTY_WARMTH] = settings.warmthLevel.coerceIn(0f, 1f)
            prefs[Keys.BEAUTY_DESHINE] = settings.deShineLevel.coerceIn(0f, 1f)
            prefs[Keys.BEAUTY_CLARITY] = settings.clarityLevel.coerceIn(0f, 1f)
            prefs[Keys.BEAUTY_TEMPERATURE] = settings.temperature.coerceIn(-1f, 1f)
        }
    }

    suspend fun saveStampPreferences(stamp: StampPreferences) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STAMP_STYLE] = stamp.style.id
            prefs[Keys.STAMP_POSITION] = stamp.position.id
            prefs[Keys.SHOW_LOGO] = stamp.showLogo
            prefs[Keys.SHOW_SECONDS] = stamp.showSeconds
            prefs[Keys.SHOW_ALTITUDE] = stamp.showAltitude
            prefs[Keys.SHOW_COMPASS] = stamp.showCompass
            prefs[Keys.SHOW_GRID] = stamp.showGrid
            prefs[Keys.SHUTTER_FEEDBACK] = stamp.shutterFeedback
            prefs[Keys.STRICT_ANTI_FAKE] = stamp.strictAntiFakeGps
            prefs[Keys.SHOW_VERIFY_CODE] = stamp.showVerificationCode
            prefs[Keys.SHOW_MINI_MAP] = stamp.showMiniMap
        }
    }

    suspend fun saveGeofenceConfig(config: GeofenceConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GEOFENCE_ENABLED] = config.enabled
            prefs[Keys.GEOFENCE_LABEL] = config.label.trim()
            if (config.targetLat != null) prefs[Keys.GEOFENCE_LAT] = config.targetLat
            else prefs.remove(Keys.GEOFENCE_LAT)
            if (config.targetLon != null) prefs[Keys.GEOFENCE_LON] = config.targetLon
            else prefs.remove(Keys.GEOFENCE_LON)
            prefs[Keys.GEOFENCE_RADIUS] = config.radiusMeters.coerceIn(50f, 1000f)
        }
    }

    suspend fun savePhotoQuality(quality: PhotoQualitySettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PHOTO_RESOLUTION] = quality.resolution.id
            prefs[Keys.PHOTO_JPEG_QUALITY] = quality.safeJpegQuality
        }
    }
}
