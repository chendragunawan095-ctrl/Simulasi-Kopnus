package com.example.cam.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class BeautyPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val smooth: Float,
    val brighten: Float,
    val warmth: Float,
    val deShine: Float,
    val clarity: Float,
    val temperature: Float,
) {
    OFF("off", "Asli", "Tanpa filter", 0f, 0f, 0f, 0f, 0f, 0f),
    REAL_SKIN("real_skin", "Kulit Asli", "Pori tajam & 3D alami", 0.50f, 0.18f, 0.06f, 0.48f, 0.44f, 0.0f),
    NATURAL("natural", "Natural", "Halus tipis netral", 0.36f, 0.16f, 0.06f, 0.38f, 0.36f, 0.0f),
    CLEAN("clean", "Bersih", "Rapi & jernih", 0.60f, 0.28f, 0.08f, 0.56f, 0.48f, 0.0f),
    GLOWING("glowing", "Glowing", "Cerah sehat natural", 0.72f, 0.42f, 0.14f, 0.46f, 0.40f, 0.02f),
    FRESH_MORNING("fresh_morning", "Segar Pagi", "Adem & jernih", 0.50f, 0.32f, 0.04f, 0.54f, 0.50f, -0.14f),
    WARM_STUDIO("warm_studio", "Warm Studio", "Hangat elegan", 0.56f, 0.26f, 0.24f, 0.48f, 0.44f, 0.14f),
    KOREA_SOFT("korea_soft", "Korea Soft", "Mulus cerah lembut", 0.76f, 0.46f, 0.10f, 0.58f, 0.28f, -0.06f),
    HD_CRISP("hd_crisp", "HD Tegas", "Tajam profesional", 0.38f, 0.18f, 0.04f, 0.64f, 0.78f, 0f);

    companion object {
        fun fromId(id: String): BeautyPreset = entries.firstOrNull { it.id == id } ?: REAL_SKIN
    }
}

data class BeautySettings(
    val preset: BeautyPreset = BeautyPreset.REAL_SKIN,
    val smoothLevel: Float = BeautyPreset.REAL_SKIN.smooth,
    val brightenLevel: Float = BeautyPreset.REAL_SKIN.brighten,
    val warmthLevel: Float = BeautyPreset.REAL_SKIN.warmth,
    val deShineLevel: Float = BeautyPreset.REAL_SKIN.deShine,
    val clarityLevel: Float = BeautyPreset.REAL_SKIN.clarity,
    val temperature: Float = BeautyPreset.REAL_SKIN.temperature,
) {
    val isEnabled: Boolean
        get() = smoothLevel > 0.01f ||
            brightenLevel > 0.01f ||
            warmthLevel > 0.01f ||
            deShineLevel > 0.01f ||
            clarityLevel > 0.01f ||
            kotlin.math.abs(temperature) > 0.01f

    val overallPercent: Int
        get() {
            val weighted = (smoothLevel * 0.28f) +
                (brightenLevel * 0.22f) +
                (warmthLevel * 0.14f) +
                (deShineLevel * 0.16f) +
                (clarityLevel * 0.14f) +
                (kotlin.math.abs(temperature) * 0.06f)
            return (weighted * 100f).toInt().coerceIn(0, 100)
        }
}

enum class StampStyle(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    FROST_STAMP("frost_stamp", "Glass Kartu", "Kaca buram & chip"),
    SLIM_RIBBON("slim_ribbon", "Pita Tipis", "Bar ringkas bawah"),
    TACTICAL_HUD("tactical_hud", "HUD Taktis", "Radar & telemetri"),
    CORP_FRAME("corp_frame", "Kartu Resmi", "Bingkai oranye"),
    MAP_MODERN("map_modern", "Peta Modern", "Ikon peta lipat"),
    POS_OFFICIAL("pos_official", "Korporat Pos", "Kop resmi kantor"),
    GLASS("glass", "Glass Korporat", "Kaca modern"),
    COMPLETE_PRO("complete_pro", "Lengkap Pro", "DMS & telemetri"),
    MINIMAL("minimal", "Minimal Bersih", "Simpel elegan"),
    BANNER("banner", "Pita Resmi", "Bar horizontal"),
    GAUL_VIBE("gaul_vibe", "Anak Gaul", "Stiker kekinian"),
    POLAROID("polaroid", "Polaroid Retro", "Bingkai krem"),
    BADGE_SEAL("badge_seal", "Cap Bundar", "Stempel pos");

    companion object {
        fun fromId(id: String): StampStyle = entries.firstOrNull { it.id == id } ?: FROST_STAMP
    }
}

enum class StampPosition(val id: String, val label: String) {
    BOTTOM_FULL("bottom_full", "Bawah Penuh"),
    BOTTOM_LEFT("bottom_left", "Bawah Kiri"),
    BOTTOM_RIGHT("bottom_right", "Bawah Kanan"),
    TOP_LEFT("top_left", "Atas Kiri");

    companion object {
        fun fromId(id: String): StampPosition = entries.firstOrNull { it.id == id } ?: BOTTOM_FULL
    }
}

data class StampPreferences(
    val style: StampStyle = StampStyle.GLASS,
    val position: StampPosition = StampPosition.BOTTOM_FULL,
    val showLogo: Boolean = true,
    val showSeconds: Boolean = true,
    val showAltitude: Boolean = true,
    val showCompass: Boolean = true,
    val showGrid: Boolean = false,
    val shutterFeedback: Boolean = true,
    val strictAntiFakeGps: Boolean = true,
    val showVerificationCode: Boolean = true,
    val showMiniMap: Boolean = true,
)

enum class PhotoResolutionOption(
    val id: String,
    val label: String,
    val shortBadge: String,
    val subtitle: String,
    val maxEdgePx: Int,
) {
    MAX_DEVICE("max_device", "Maksimal HP", "MAX", "Tertinggi sesuai sensor", 4608),
    ULTRA_4K("ultra_4k", "Ultra 4K", "4K", "Tajam maks 3840 px", 3840),
    HIGH_2K("high_2k", "Tinggi 2K", "2K", "Seimbang 2560 px", 2560),
    STD_FHD("std_fhd", "Standar FHD", "FHD", "Hemat ruang 1920 px", 1920);

    companion object {
        fun fromId(id: String): PhotoResolutionOption = entries.firstOrNull { it.id == id } ?: MAX_DEVICE
    }
}

data class PhotoQualitySettings(
    val resolution: PhotoResolutionOption = PhotoResolutionOption.HIGH_2K,
    val jpegQuality: Int = 92,
) {
    val safeJpegQuality: Int
        get() = jpegQuality.coerceIn(70, 100)

    val badgeLabel: String
        get() = "${resolution.shortBadge} $safeJpegQuality%"
}

data class CameraQualityInfo(
    val maxWidth: Int = 0,
    val maxHeight: Int = 0,
    val facingLabel: String = "",
) {
    val hasInfo: Boolean
        get() = maxWidth > 0 && maxHeight > 0

    val summaryLabel: String
        get() {
            if (!hasInfo) return "Menyesuaikan perangkat"
            val mp = (maxWidth.toLong() * maxHeight.toLong()) / 1_000_000.0
            return String.format(Locale.US, "%d × %d px (%.1f MP)", maxWidth, maxHeight, mp)
        }
}

data class DeviceCameraCapabilities(
    val backMax: CameraQualityInfo = CameraQualityInfo(facingLabel = "Belakang"),
    val frontMax: CameraQualityInfo = CameraQualityInfo(facingLabel = "Depan"),
) {
    fun maxEdgeFor(isFront: Boolean): Int {
        val info = if (isFront) frontMax else backMax
        return maxOf(info.maxWidth, info.maxHeight)
    }
}

data class EmployeeProfile(
    val name: String = "",
    val nip: String = "",
    val role: String = "ACCOUNT OFFICER",
    val branch: String = "",
    val defaultActivity: String = "Kunjungan Nasabah",
) {
    val displayName: String
        get() = name.trim().ifEmpty { "Nama Pegawai Belum Diatur" }

    val hasValidName: Boolean
        get() = name.trim().isNotEmpty()
}

enum class GpsStatus {
    PERMISSION_REQUIRED,
    LOCATION_DISABLED,
    SEARCHING,
    LOCKED,
}

data class GpsData(
    val status: GpsStatus = GpsStatus.SEARCHING,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitude: Double? = null,
    val accuracyMeters: Float? = null,
    val compassDegrees: Float? = null,
    val streetAddress: String = "",
    val districtAddress: String = "",
    val cityProvincePostal: String = "",
    val fullAddress: String = "",
    val updatedAtMillis: Long = 0L,
    val gpsUtcTimeMillis: Long? = null,
    val security: com.example.cam.engine.GpsSecurityReport = com.example.cam.engine.GpsSecurityReport(),
) {
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null

    val coordinatesFormatted: String
        get() = if (latitude != null && longitude != null) {
            String.format(Locale.US, "%.6f, %.6f", latitude, longitude)
        } else {
            "— , —"
        }

    val latDms: String
        get() = latitude?.let { toDms(it, isLat = true) } ?: "—"

    val lonDms: String
        get() = longitude?.let { toDms(it, isLat = false) } ?: "—"

    val compassLabel: String
        get() {
            val deg = compassDegrees ?: return ""
            val normalized = ((deg % 360f) + 360f) % 360f
            val dir = when {
                normalized < 22.5f || normalized >= 337.5f -> "U"
                normalized < 67.5f -> "TL"
                normalized < 112.5f -> "T"
                normalized < 157.5f -> "TG"
                normalized < 202.5f -> "S"
                normalized < 247.5f -> "BD"
                normalized < 292.5f -> "B"
                else -> "BL"
            }
            return "${normalized.toInt()}° $dir"
        }

    private fun toDms(value: Double, isLat: Boolean): String {
        val hemisphere = if (isLat) {
            if (value >= 0) "LU" else "LS"
        } else {
            if (value >= 0) "BT" else "BB"
        }
        val abs = kotlin.math.abs(value)
        val deg = abs.toInt()
        val minFull = (abs - deg) * 60.0
        val min = minFull.toInt()
        val sec = (minFull - min) * 60.0
        return String.format(Locale.US, "%d°%02d'%04.1f\"%s", deg, min, sec, hemisphere)
    }
}

object ActivityPresets {
    val items = listOf(
        "Kunjungan Nasabah",
        "Survei Lokasi",
        "Absensi Masuk",
        "Absensi Pulang",
        "Penyaluran Kredit",
        "Monitoring Usaha",
    )
}

enum class TimerOption(val seconds: Int, val label: String) {
    OFF(0, "Mati"),
    THREE(3, "3 dtk"),
    FIVE(5, "5 dtk");

    fun next(): TimerOption = when (this) {
        OFF -> THREE
        THREE -> FIVE
        FIVE -> OFF
    }
}

enum class VisitStatus(val label: String) {
    NONE("—"),
    PROSPEK("Prospek"),
    SURVEI("Survei"),
    PENCAIRAN("Pencairan"),
    PENAGIHAN("Penagihan"),
    FOLLOW_UP("Follow-up"),
}

data class VisitInfo(
    val customerName: String = "",
    val status: VisitStatus = VisitStatus.NONE,
    val note: String = "",
) {
    val hasContent: Boolean
        get() = customerName.isNotBlank() || status != VisitStatus.NONE || note.isNotBlank()

    val summaryLine: String
        get() = buildList {
            if (customerName.isNotBlank()) add("Nasabah: ${customerName.trim()}")
            if (status != VisitStatus.NONE) add(status.label)
            if (note.isNotBlank()) add(note.trim())
        }.joinToString(" • ")
}

data class GeofenceConfig(
    val enabled: Boolean = false,
    val label: String = "",
    val targetLat: Double? = null,
    val targetLon: Double? = null,
    val radiusMeters: Float = 150f,
) {
    val isConfigured: Boolean
        get() = enabled && targetLat != null && targetLon != null
}

data class GeofenceEvaluation(
    val isActive: Boolean = false,
    val insideRadius: Boolean = false,
    val distanceMeters: Float? = null,
    val label: String = "",
    val statusText: String = "",
) {
    companion object {
        fun evaluate(config: GeofenceConfig, gps: GpsData): GeofenceEvaluation {
            if (!config.isConfigured || gps.latitude == null || gps.longitude == null) {
                return GeofenceEvaluation()
            }
            val result = FloatArray(1)
            android.location.Location.distanceBetween(
                gps.latitude,
                gps.longitude,
                config.targetLat!!,
                config.targetLon!!,
                result,
            )
            val dist = result[0]
            val inside = dist <= config.radiusMeters
            val distLabel = if (dist >= 1000f) {
                String.format(Locale.forLanguageTag("id-ID"), "%.1f km", dist / 1000f)
            } else {
                "${dist.toInt()} m"
            }
            val branchTag = config.label.trim().ifBlank { "Cabang" }
            val text = if (inside) {
                "Dalam Area $branchTag • $distLabel"
            } else {
                "Jarak Anda $distLabel dari $branchTag"
            }
            return GeofenceEvaluation(
                isActive = true,
                insideRadius = inside,
                distanceMeters = dist,
                label = branchTag,
                statusText = text,
            )
        }
    }
}

object IndonesianTimeFormatter {
    private val indonesianLocale = Locale.forLanguageTag("id-ID")

    fun formatDate(timestampMillis: Long): String {
        val sdf = SimpleDateFormat("EEEE, dd MMM yyyy", indonesianLocale)
        sdf.timeZone = TimeZone.getDefault()
        return sdf.format(Date(timestampMillis)).replaceFirstChar { it.titlecase(indonesianLocale) }
    }

    fun formatShortDate(timestampMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", indonesianLocale)
        sdf.timeZone = TimeZone.getDefault()
        return sdf.format(Date(timestampMillis))
    }

    fun formatTime(timestampMillis: Long, showSeconds: Boolean = true): String {
        val pattern = if (showSeconds) "HH:mm:ss" else "HH:mm"
        val sdf = SimpleDateFormat(pattern, indonesianLocale)
        sdf.timeZone = TimeZone.getDefault()
        return "${sdf.format(Date(timestampMillis))} ${zoneLabel()}"
    }

    fun formatTimeFileSafe(timestampMillis: Long): String {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        sdf.timeZone = TimeZone.getDefault()
        return sdf.format(Date(timestampMillis))
    }

    private fun zoneLabel(): String {
        val tz = TimeZone.getDefault()
        val offsetHours = tz.getOffset(System.currentTimeMillis()) / 3_600_000.0
        return when {
            offsetHours == 7.0 -> "WIB"
            offsetHours == 8.0 -> "WITA"
            offsetHours == 9.0 -> "WIT"
            else -> {
                val sign = if (offsetHours >= 0) "+" else "-"
                val abs = kotlin.math.abs(offsetHours).toInt()
                "GMT$sign$abs"
            }
        }
    }
}
