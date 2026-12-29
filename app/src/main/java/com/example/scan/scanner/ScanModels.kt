package com.example.scan.scanner

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.hypot

@Immutable
data class NormPoint(
    val x: Float,
    val y: Float,
) {
    fun clamped(): NormPoint = NormPoint(x.coerceIn(0.01f, 0.99f), y.coerceIn(0.01f, 0.99f))
    fun distanceTo(other: NormPoint): Float = hypot(x - other.x, y - other.y)
}

@Immutable
data class DocumentQuad(
    val topLeft: NormPoint,
    val topRight: NormPoint,
    val bottomRight: NormPoint,
    val bottomLeft: NormPoint,
    val confidence: Float = 0f,
) {
    fun asList(): List<NormPoint> = listOf(topLeft, topRight, bottomRight, bottomLeft)

    fun area(): Float {
        val pts = asList()
        var sum = 0f
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            sum += (a.x * b.y - b.x * a.y)
        }
        return abs(sum) * 0.5f
    }

    fun isReasonable(): Boolean {
        val a = area()
        return a in 0.08f..0.98f && isConvex()
    }

    private fun isConvex(): Boolean {
        val pts = asList()
        var sign = 0f
        for (i in pts.indices) {
            val p0 = pts[i]
            val p1 = pts[(i + 1) % 4]
            val p2 = pts[(i + 2) % 4]
            val cross = (p1.x - p0.x) * (p2.y - p1.y) - (p1.y - p0.y) * (p2.x - p1.x)
            if (abs(cross) > 1e-5f) {
                if (sign == 0f) {
                    sign = cross
                } else if (sign * cross < 0f) {
                    return false
                }
            }
        }
        return true
    }

    fun averageCornerDelta(other: DocumentQuad): Float {
        return (
            topLeft.distanceTo(other.topLeft) +
                topRight.distanceTo(other.topRight) +
                bottomRight.distanceTo(other.bottomRight) +
                bottomLeft.distanceTo(other.bottomLeft)
            ) / 4f
    }

    companion object {
        fun fullFrame(inset: Float = 0.04f): DocumentQuad = DocumentQuad(
            topLeft = NormPoint(inset, inset),
            topRight = NormPoint(1f - inset, inset),
            bottomRight = NormPoint(1f - inset, 1f - inset),
            bottomLeft = NormPoint(inset, 1f - inset),
            confidence = 0f,
        )
    }
}

enum class ScanFilter(
    val id: String,
    val label: String,
    val isMonochrome: Boolean,
) {
    AUTO("auto", "Otomatis", false),
    BW_SHARP("bw_sharp", "Tajam B&W", true),
    MAGIC_COLOR("magic_color", "Warna Cerah", false),
    GRAYSCALE("grayscale", "Abu-abu", true),
    ORIGINAL("original", "Asli", false);

    companion object {
        fun fromId(id: String): ScanFilter = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class PaperSize(
    val id: String,
    val label: String,
    val subtitle: String,
    val widthPt: Int,
    val heightPt: Int,
) {
    A4("a4", "A4", "210 × 297 mm", 595, 842),
    F4("f4", "F4 / Folio", "216 × 330 mm", 612, 936),
    LETTER("letter", "Letter", "216 × 279 mm", 612, 792),
    AUTO("auto", "Sesuai Foto", "Tanpa margin", 595, 842);

    companion object {
        fun fromId(id: String): PaperSize = entries.firstOrNull { it.id == id } ?: A4
    }
}

enum class PdfQuality(
    val id: String,
    val label: String,
    val description: String,
    val maxLongEdgePx: Int,
    val jpegQualityColor: Int,
    val jpegQualityMono: Int,
    val minJpegQuality: Int,
    val targetMaxKbColor: Int,
    val targetMaxKbMono: Int,
) {
    COMPACT(
        id = "compact",
        label = "Hemat Maksimal",
        description = "Sangat kecil & tetap tajam untuk kirim cepat WA",
        maxLongEdgePx = 1560,
        jpegQualityColor = 66,
        jpegQualityMono = 58,
        minJpegQuality = 44,
        targetMaxKbColor = 185,
        targetMaxKbMono = 105,
    ),
    BALANCED(
        id = "balanced",
        label = "Seimbang",
        description = "Rekomendasi: render tajam & kapasitas ringan",
        maxLongEdgePx = 2000,
        jpegQualityColor = 76,
        jpegQualityMono = 68,
        minJpegQuality = 52,
        targetMaxKbColor = 300,
        targetMaxKbMono = 165,
    ),
    HIGH(
        id = "high",
        label = "Kualitas Tinggi",
        description = "Detail maksimal untuk cetak & arsip resmi",
        maxLongEdgePx = 2560,
        jpegQualityColor = 86,
        jpegQualityMono = 78,
        minJpegQuality = 64,
        targetMaxKbColor = 520,
        targetMaxKbMono = 280,
    );

    companion object {
        fun fromId(id: String): PdfQuality = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

@Immutable
data class DraftPage(
    val id: String,
    val originalPath: String,
    val quad: DocumentQuad,
    val rotationDegrees: Int = 0,
    val filter: ScanFilter = ScanFilter.AUTO,
    val brightness: Float = 0f,
    val contrast: Float = 1.0f,
    val rawSizeBytes: Long = 0L,
    val hasAutoDetectedQuad: Boolean = false,
)

enum class SortOption(val label: String) {
    NEWEST("Terbaru"),
    NAME("A–Z"),
    SMALLEST("Terkecil"),
}

object DocNaming {
    val PRESET_TYPES = listOf(
        "karip",
        "sk",
        "ktp",
        "kk",
        "npwp",
        "tabungan",
        "formulir",
        "ijazah",
        "transkrip",
        "berkas",
    )

    fun sanitizeFolderName(raw: String): String {
        val cleaned = raw
            .replace(Regex("[\\\\/:*?\"<>|]"), " ")
            .trim()
            .replace(Regex("\\s+"), "_")
            .trim('_', '.', '-')
        return cleaned.take(48)
    }

    fun sanitizeSlug(raw: String): String {
        val cleaned = raw
            .replace(Regex("[\\\\/:*?\"<>|]"), "")
            .trim()
            .replace(Regex("\\s+"), "-")
            .trim('-', '_', '.')
        return cleaned.take(40)
    }

    /**
     * Composes "<PersonName>-<docType>" (e.g. "Kusyono-karip") matching user's exact request.
     * Falls back cleanly if either part is blank.
     */
    fun composeDocumentTitle(personName: String, docType: String): String {
        val person = sanitizeSlug(personName)
        val type = sanitizeSlug(docType).lowercase()
        return when {
            person.isNotEmpty() && type.isNotEmpty() -> "$person-$type"
            person.isNotEmpty() -> person
            type.isNotEmpty() -> "scan-$type"
            else -> FormatUtils.defaultDocumentName()
        }
    }

    fun displayFolderPath(folderName: String, docTitle: String): String {
        val safeFolder = sanitizeFolderName(folderName)
        val safeFile = sanitizeSlug(docTitle).ifEmpty { "scan" }
        return if (safeFolder.isNotEmpty()) {
            "Download/KopnusScan/$safeFolder/$safeFile.pdf"
        } else {
            "Download/KopnusScan/$safeFile.pdf"
        }
    }
}

object FormatUtils {
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> {
                val kb = (bytes / 1024.0).toInt().coerceAtLeast(1)
                "$kb KB"
            }
            else -> {
                val mb = bytes / (1024.0 * 1024.0)
                val formatted = String.format(java.util.Locale.US, "%.1f", mb).replace('.', ',')
                "$formatted MB"
            }
        }
    }

    fun formatDateId(timestampMs: Long): String {
        val locale = java.util.Locale("id", "ID")
        val formatter = java.text.SimpleDateFormat("d MMM yyyy, HH:mm", locale)
        return formatter.format(java.util.Date(timestampMs))
    }

    fun defaultDocumentName(): String {
        val formatter = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US)
        return "Kopnus_Scan_${formatter.format(java.util.Date())}"
    }

    fun savingsPercent(rawBytes: Long, pdfBytes: Long): Int {
        if (rawBytes <= 0L || pdfBytes <= 0L || pdfBytes >= rawBytes) return 0
        return (((rawBytes - pdfBytes) * 100.0) / rawBytes).toInt().coerceIn(0, 99)
    }
}
