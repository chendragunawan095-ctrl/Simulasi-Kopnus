package com.example.cam.engine

import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.abs

enum class SecurityLevel(val label: String) {
    VERIFIED("Terverifikasi"),
    WARNING("Perlu Dicek"),
    FAKE_DETECTED("Fake GPS Terdeteksi"),
}

data class SecurityFlag(
    val code: String,
    val title: String,
    val detail: String,
    val isCritical: Boolean,
)

data class GpsSecurityReport(
    val level: SecurityLevel = SecurityLevel.VERIFIED,
    val trustScore: Int = 100,
    val flags: List<SecurityFlag> = emptyList(),
    val satellitesUsed: Int = 0,
    val satellitesVisible: Int = 0,
    val developerOptionsEnabled: Boolean = false,
    val autoTimeEnabled: Boolean = true,
    val gpsTimeOffsetSeconds: Long? = null,
    val providerMismatchMeters: Float? = null,
    val lastJumpSpeedKmh: Float? = null,
) {
    val isBlocked: Boolean
        get() = level == SecurityLevel.FAKE_DETECTED

    val summaryText: String
        get() = when (level) {
            SecurityLevel.VERIFIED -> "GPS Asli • Skor $trustScore"
            SecurityLevel.WARNING -> "Perlu Dicek • Skor $trustScore"
            SecurityLevel.FAKE_DETECTED -> "Terindikasi Fake GPS"
        }
}

/**
 * Multi-layer Anti Fake GPS & Anti-Tampering detector using standard Android APIs
 * (100% Google Play compliant — does NOT use QUERY_ALL_PACKAGES).
 *
 * Layers:
 * 1. OS mock-location flags (isMock / isFromMockProvider)
 * 2. Kinematic impossible speed / teleport jump detection
 * 3. Coordinate freeze & suspicious zero/exact metadata heuristics
 * 4. Elapsed-realtime timestamp skew check (injected stale fix detection)
 * 5. Device clock vs GPS satellite time tampering check + auto-time flag
 * 6. Dual-source GPS vs Network cross-provider consistency check
 * 7. Active GNSS satellite sanity check (accuracy < 10m with 0 satellites used)
 * 8. Developer options awareness (warning risk factor)
 */
class AntiFakeGpsDetector(private val context: Context) {

    private data class LocationSample(
        val latitude: Double,
        val longitude: Double,
        val elapsedNanos: Long,
        val accuracy: Float,
        val provider: String?,
    )

    private val history = ArrayDeque<LocationSample>(8)
    private var identicalCoordStreak = 0
    private var lastLat: Double? = null
    private var lastLon: Double? = null

    fun resetHistory() {
        history.clear()
        identicalCoordStreak = 0
        lastLat = null
        lastLon = null
    }

    fun inspectEnvironmentOnly(
        satellitesUsed: Int,
        satellitesVisible: Int,
    ): GpsSecurityReport {
        val devEnabled = isDeveloperOptionsEnabled()
        val autoTime = isAutoTimeEnabled()
        val flags = mutableListOf<SecurityFlag>()
        var penalty = 0

        if (devEnabled) {
            penalty += 15
            flags.add(
                SecurityFlag(
                    code = "DEV_OPTIONS",
                    title = "Opsi Pengembang Aktif",
                    detail = "Disarankan mematikan Opsi Pengembang untuk verifikasi maksimal.",
                    isCritical = false,
                ),
            )
        }
        if (!autoTime) {
            penalty += 25
            flags.add(
                SecurityFlag(
                    code = "MANUAL_TIME",
                    title = "Jam Otomatis Mati",
                    detail = "Aktifkan Tanggal & Waktu Otomatis agar stempel waktu akurat.",
                    isCritical = false,
                ),
            )
        }

        val score = (100 - penalty).coerceIn(0, 100)
        val level = if (flags.isNotEmpty()) SecurityLevel.WARNING else SecurityLevel.VERIFIED
        return GpsSecurityReport(
            level = level,
            trustScore = score,
            flags = flags,
            satellitesUsed = satellitesUsed,
            satellitesVisible = satellitesVisible,
            developerOptionsEnabled = devEnabled,
            autoTimeEnabled = autoTime,
        )
    }

    fun evaluateLocation(
        location: Location,
        satellitesUsed: Int,
        satellitesVisible: Int,
        lastGnssUpdateMillis: Long,
    ): GpsSecurityReport {
        val flags = mutableListOf<SecurityFlag>()
        var penalty = 0

        val devEnabled = isDeveloperOptionsEnabled()
        val autoTime = isAutoTimeEnabled()

        // Layer 1: Direct OS Mock Location detection
        val isMocked = isMockLocation(location)
        if (isMocked) {
            penalty += 100
            flags.add(
                SecurityFlag(
                    code = "OS_MOCK",
                    title = "Aplikasi Lokasi Palsu Terdeteksi",
                    detail = "Sistem Android menandai koordinat ini berasal dari Mock Location.",
                    isCritical = true,
                ),
            )
        }

        // Layer 2: Kinematic impossible speed / teleport jump detection
        var jumpSpeedKmh: Float? = null
        val prev = history.lastOrNull()
        val currElapsed = location.elapsedRealtimeNanos
        if (prev != null && currElapsed > prev.elapsedNanos) {
            val dtSeconds = (currElapsed - prev.elapsedNanos) / 1_000_000_000.0
            if (dtSeconds in 0.5..90.0 && location.accuracy <= 60f && prev.accuracy <= 60f) {
                val distResults = FloatArray(1)
                Location.distanceBetween(
                    prev.latitude,
                    prev.longitude,
                    location.latitude,
                    location.longitude,
                    distResults,
                )
                val distMeters = distResults[0]
                if (distMeters > 250f) {
                    val speedMps = distMeters / dtSeconds
                    val speedKmh = (speedMps * 3.6).toFloat()
                    jumpSpeedKmh = speedKmh
                    if (speedKmh > 250f) {
                        penalty += 60
                        flags.add(
                            SecurityFlag(
                                code = "TELEPORT_JUMP",
                                title = "Lompatan Lokasi Tidak Wajar",
                                detail = String.format(
                                    Locale.US,
                                    "Perpindahan %.0f m dalam %.1f dtk (%.0f km/jam).",
                                    distMeters,
                                    dtSeconds,
                                    speedKmh,
                                ),
                                isCritical = true,
                            ),
                        )
                    }
                }
            }
        }

        // Layer 3: Static coordinate freeze & suspicious exact metadata
        val prevLat = lastLat
        val prevLon = lastLon
        if (prevLat != null && prevLon != null && location.latitude == prevLat && location.longitude == prevLon) {
            identicalCoordStreak++
        } else {
            identicalCoordStreak = 0
        }
        lastLat = location.latitude
        lastLon = location.longitude

        val isExactZeroFakePattern = location.hasAccuracy() &&
            (location.accuracy == 0f || (location.accuracy == 1f && location.hasAltitude() && location.altitude == 0.0))
        if (isExactZeroFakePattern) {
            penalty += 45
            flags.add(
                SecurityFlag(
                    code = "ZERO_METADATA",
                    title = "Metadata GPS Tidak Alami",
                    detail = "Akurasi/ketinggian tepat nol tidak umum terjadi pada sensor GPS asli.",
                    isCritical = true,
                ),
            )
        } else if (identicalCoordStreak >= 6 && location.provider == LocationManager.GPS_PROVIDER) {
            penalty += 30
            flags.add(
                SecurityFlag(
                    code = "STATIC_FREEZE",
                    title = "Koordinat Terkunci Statis",
                    detail = "Posisi GPS tidak menunjukkan getaran alami selama beberapa pembaruan berturut-turut.",
                    isCritical = false,
                ),
            )
        }

        // Layer 4: Elapsed realtime freshness check (injected stale fix detection)
        val nowElapsedNanos = SystemClock.elapsedRealtimeNanos()
        val ageSeconds = abs(nowElapsedNanos - currElapsed) / 1_000_000_000L
        if (ageSeconds > 180L) {
            penalty += 25
            flags.add(
                SecurityFlag(
                    code = "STALE_FIX",
                    title = "Sinyal Lokasi Kedaluwarsa",
                    detail = "Umur titik lokasi $ageSeconds detik tidak sinkron dengan sistem perangkat.",
                    isCritical = false,
                ),
            )
        }

        // Layer 5: Device Clock vs GPS Time Anti-Tamper check
        val gpsOffsetSec = if (location.time > 0L) {
            (System.currentTimeMillis() - location.time) / 1_000L
        } else {
            null
        }
        if (gpsOffsetSec != null && abs(gpsOffsetSec) > 180L) {
            penalty += 55
            val minutes = abs(gpsOffsetSec) / 60L
            flags.add(
                SecurityFlag(
                    code = "CLOCK_TAMPERED",
                    title = "Manipulasi Jam Perangkat",
                    detail = "Waktu HP selisih $minutes menit dari waktu satelit GPS.",
                    isCritical = true,
                ),
            )
        } else if (!autoTime) {
            penalty += 20
            flags.add(
                SecurityFlag(
                    code = "MANUAL_TIME",
                    title = "Jam Otomatis Mati",
                    detail = "Aktifkan Tanggal & Waktu Otomatis untuk menjamin keaslian timestamp.",
                    isCritical = false,
                ),
            )
        }

        // Layer 6: Dual-source GPS vs Network cross-provider check
        val mismatchMeters = checkProviderMismatch(location)
        if (mismatchMeters != null && mismatchMeters > 3_000f) {
            penalty += 55
            flags.add(
                SecurityFlag(
                    code = "PROVIDER_MISMATCH",
                    title = "Selisih GPS vs Jaringan Seluler",
                    detail = String.format(
                        Locale.US,
                        "Posisi GPS berbeda %.1f km dari lokasi jaringan/BTS.",
                        mismatchMeters / 1000f,
                    ),
                    isCritical = true,
                ),
            )
        }

        // Layer 7: Active GNSS satellite sanity check
        val gnssFresh = lastGnssUpdateMillis > 0L && (System.currentTimeMillis() - lastGnssUpdateMillis) < 15_000L
        if (gnssFresh && location.provider == LocationManager.GPS_PROVIDER &&
            location.hasAccuracy() && location.accuracy < 10f && satellitesUsed == 0
        ) {
            penalty += 50
            flags.add(
                SecurityFlag(
                    code = "NO_SATELLITES",
                    title = "Akurasi Tinggi Tanpa Satelit",
                    detail = "Koordinat mengklaim akurasi tinggi namun 0 satelit GNSS terdeteksi.",
                    isCritical = true,
                ),
            )
        }

        // Layer 8: Developer Options warning risk factor
        if (devEnabled) {
            penalty += 15
            flags.add(
                SecurityFlag(
                    code = "DEV_OPTIONS",
                    title = "Opsi Pengembang Aktif",
                    detail = "Opsi Pengembang aktif dapat digunakan untuk aplikasi lokasi palsu.",
                    isCritical = false,
                ),
            )
        }

        // Append sample to rolling history
        if (history.size >= 8) history.removeFirst()
        history.addLast(
            LocationSample(
                latitude = location.latitude,
                longitude = location.longitude,
                elapsedNanos = currElapsed,
                accuracy = location.accuracy,
                provider = location.provider,
            ),
        )

        val trustScore = (100 - penalty).coerceIn(0, 100)
        val hasCritical = flags.any { it.isCritical }
        val level = when {
            hasCritical || trustScore < 50 -> SecurityLevel.FAKE_DETECTED
            flags.isNotEmpty() || trustScore < 85 -> SecurityLevel.WARNING
            else -> SecurityLevel.VERIFIED
        }

        return GpsSecurityReport(
            level = level,
            trustScore = trustScore,
            flags = flags,
            satellitesUsed = satellitesUsed,
            satellitesVisible = satellitesVisible,
            developerOptionsEnabled = devEnabled,
            autoTimeEnabled = autoTime,
            gpsTimeOffsetSeconds = gpsOffsetSec,
            providerMismatchMeters = mismatchMeters,
            lastJumpSpeedKmh = jumpSpeedKmh,
        )
    }

    private fun isMockLocation(location: Location): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            location.isMock
        } else {
            @Suppress("DEPRECATION")
            location.isFromMockProvider
        }
    }

    private fun isDeveloperOptionsEnabled(): Boolean {
        return runCatching {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                0,
            ) == 1
        }.getOrDefault(false)
    }

    private fun isAutoTimeEnabled(): Boolean {
        return runCatching {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.AUTO_TIME,
                1,
            ) == 1
        }.getOrDefault(true)
    }

    private fun checkProviderMismatch(primary: Location): Float? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val networkLoc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) ?: return null
            // Ensure network fix is fresh (< 5 minutes) and reasonably accurate (< 2 km)
            val ageMs = abs(System.currentTimeMillis() - networkLoc.time)
            if (ageMs > 300_000L || networkLoc.accuracy > 2_000f) return null
            // Avoid comparing network against itself
            if (primary.provider == LocationManager.NETWORK_PROVIDER) return null

            val results = FloatArray(1)
            Location.distanceBetween(
                primary.latitude,
                primary.longitude,
                networkLoc.latitude,
                networkLoc.longitude,
                results,
            )
            results[0]
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        /**
         * Generates a short deterministic SHA-256 verification code printed on every photo stamp
         * so Kopnuspos supervisors can verify metadata integrity against tampering.
         */
        fun generateVerificationCode(
            employeeName: String,
            employeeNip: String,
            timestampMillis: Long,
            latitude: Double?,
            longitude: Double?,
            activityNote: String,
            trustScore: Int,
        ): String {
            val raw = buildString {
                append("KOPNUSPOS|")
                append(employeeNip.trim().uppercase(Locale.US))
                append('|')
                append(employeeName.trim().uppercase(Locale.US))
                append('|')
                append(timestampMillis / 1000L)
                append('|')
                append(latitude?.let { String.format(Locale.US, "%.6f", it) } ?: "NA")
                append(',')
                append(longitude?.let { String.format(Locale.US, "%.6f", it) } ?: "NA")
                append('|')
                append(activityNote.trim().uppercase(Locale.US))
                append('|')
                append(trustScore)
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            val hex = digest.joinToString("") { "%02X".format(it) }
            return "KNP-${hex.substring(0, 4)}-${hex.substring(4, 8)}"
        }
    }
}
