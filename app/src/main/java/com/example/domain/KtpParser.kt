package com.example.domain

import java.util.Calendar
import java.util.Locale

data class KtpScanResult(
    val name: String,
    val birthDateIso: String?,
    val nikBirthDateIso: String?,
    val textBirthDateIso: String?,
    val nik: String?,
    val isDateVerifiedByNik: Boolean,
    val hasDateConflict: Boolean,
    val warnings: List<String> = emptyList(),
    val birthPlace: String = ""
) {
    val hasAnyData: Boolean get() = name.isNotBlank() || !birthDateIso.isNullOrBlank() || birthPlace.isNotBlank()
}

/**
 * Pure-Kotlin Indonesian e-KTP parser designed for ML Kit OCR output.
 * Cross-validates the printed birth date against NIK digits 7–12 (DDMMYY, +40 for female).
 */
object KtpParser {

    private val NON_NAME_KEYWORDS = listOf(
        "PROVINSI", "KABUPATEN", "KOTA", "NIK", "TEMPAT", "LAHIR", "TTL",
        "JENIS", "KELAMIN", "GOL", "DARAH", "ALAMAT", "RT/RW", "KEL/DESA",
        "KECAMATAN", "AGAMA", "STATUS", "PERKAWINAN", "PEKERJAAN",
        "KEWARGANEGARAAN", "BERLAKU", "HINGGA", "SEUMUR", "HIDUP",
        "LAKI", "PEREMPUAN", "WNI", "ISLAM", "KRISTEN", "KATOLIK",
        "HINDU", "BUDDHA", "KONGHUCU", "KAWIN", "BELUM", "CERAI"
    )

    private val NAMA_LABEL_REGEX = Regex("""^\s*[NH][A4][MN][A4]\b\s*[:;.\-|]?\s*(.*)$""", RegexOption.IGNORE_CASE)
    private val NIK_LABEL_REGEX = Regex("""\bN[I1L][K]\b\s*[:;.\-|]?\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val BIRTH_LABEL_REGEX = Regex("""\b(TEMPAT|TGL|LAHIR|TTL)\b""", RegexOption.IGNORE_CASE)
    private val DATE_TOKEN_REGEX = Regex("""([0-9OoQDIZSGBl|!]{1,2})\s*[-/.,\s]\s*([0-9OoQDIZSGBl|!]{1,2})\s*[-/.,\s]\s*([0-9OoQDIZSGBl|!]{4})""")
    private val SHORT_YEAR_DATE_REGEX = Regex("""([0-9]{1,2})\s*[-/]\s*([0-9]{1,2})\s*[-/]\s*([0-9]{2})\b""")

    fun parse(rawLines: List<String>, currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)): KtpScanResult {
        val lines = rawLines
            .map { it.replace(Regex("""\s+"""), " ").trim() }
            .filter { it.isNotEmpty() }

        val nik = extractNik(lines)
        val nikDate = nik?.let { decodeBirthDateFromNik(it, currentYear) }
        val textDate = extractTextBirthDate(lines)
        val birthPlace = extractBirthPlace(lines)

        val name = extractName(lines)

        val warnings = mutableListOf<String>()
        val isVerified = nikDate != null && textDate != null && nikDate == textDate
        val hasConflict = nikDate != null && textDate != null && nikDate != textDate

        val chosenBirthDate = when {
            isVerified -> textDate
            hasConflict -> nikDate // NIK digits are strictly structured, but we also flag conflict for 1-tap choice
            nikDate != null -> nikDate
            textDate != null -> textDate
            else -> null
        }

        if (hasConflict) {
            warnings.add("Tanggal lahir dari teks KTP dan digit NIK berbeda. Silakan pilih yang sesuai.")
        }
        if (name.isBlank()) {
            warnings.add("Nama belum terbaca jelas. Silakan ketik atau foto ulang dengan cahaya merata.")
        }
        if (chosenBirthDate == null) {
            warnings.add("Tanggal lahir belum terbaca. Pastikan bagian NIK dan Tempat/Tgl Lahir terlihat penuh.")
        }

        return KtpScanResult(
            name = name,
            birthDateIso = chosenBirthDate,
            nikBirthDateIso = nikDate,
            textBirthDateIso = textDate,
            nik = nik,
            isDateVerifiedByNik = isVerified,
            hasDateConflict = hasConflict,
            warnings = warnings,
            birthPlace = birthPlace
        )
    }

    internal fun extractNik(lines: List<String>): String? {
        // Priority 1: line containing "NIK"
        for (line in lines) {
            val match = NIK_LABEL_REGEX.find(line)
            if (match != null) {
                val digits = fixOcrDigits(match.groupValues[1]).filter { it.isDigit() }
                if (digits.length == 16) return digits
                if (digits.length > 16) return digits.take(16)
            }
        }
        // Priority 2: any line whose digit-normalized token is 16 digits
        for (line in lines) {
            val cleaned = fixOcrDigits(line).replace(Regex("""[^0-9]"""), "")
            if (cleaned.length == 16) return cleaned
            val longMatch = Regex("""\d{16}""").find(fixOcrDigits(line).replace(" ", ""))
            if (longMatch != null) return longMatch.value
        }
        return null
    }

    /**
     * Decodes birth date from Indonesian 16-digit NIK:
     * positions 6..7 = day (+40 if female), 8..9 = month, 10..11 = 2-digit year.
     */
    internal fun decodeBirthDateFromNik(nik: String, currentYear: Int): String? {
        val digits = nik.filter { it.isDigit() }
        if (digits.length != 16) return null
        val rawDay = digits.substring(6, 8).toIntOrNull() ?: return null
        val month = digits.substring(8, 10).toIntOrNull() ?: return null
        val yy = digits.substring(10, 12).toIntOrNull() ?: return null

        val day = if (rawDay > 40) rawDay - 40 else rawDay
        if (day !in 1..31 || month !in 1..12) return null

        val currentYy = currentYear % 100
        val candidate2000 = 2000 + yy
        val year = when {
            yy > currentYy -> 1900 + yy
            currentYear - candidate2000 < 17 -> 1900 + yy // KTP holders are at least 17 years old
            else -> candidate2000
        }
        return validateIsoDate(year, month, day)
    }

    internal fun extractTextBirthDate(lines: List<String>): String? {
        // Priority 1: lines near birth date label
        lines.forEachIndexed { idx, line ->
            if (BIRTH_LABEL_REGEX.containsMatchIn(line)) {
                findDateInLine(line)?.let { return it }
                if (idx + 1 < lines.size) {
                    findDateInLine(lines[idx + 1])?.let { return it }
                }
            }
        }
        // Priority 2: any line with a valid DD-MM-YYYY date
        for (line in lines) {
            findDateInLine(line)?.let { return it }
        }
        return null
    }

    internal fun extractBirthPlace(lines: List<String>): String {
        val labelStripRegex = Regex("""^.*?(?:TEMPAT\s*/?\s*TGL\.?\s*LAHIR|TEMPAT\s*LAHIR|TGL\.?\s*LAHIR|TTL)\s*[:;.\-|]?\s*""", RegexOption.IGNORE_CASE)
        lines.forEachIndexed { idx, line ->
            if (BIRTH_LABEL_REGEX.containsMatchIn(line)) {
                val afterLabel = labelStripRegex.replace(line, "").trim()
                parseBirthPlaceCandidate(afterLabel)?.let { return it }
                if (idx + 1 < lines.size) {
                    parseBirthPlaceCandidate(lines[idx + 1])?.let { return it }
                }
            }
        }
        // Fallback: any line containing a valid date preceded by a comma and a city name
        for (line in lines) {
            val dateMatch = DATE_TOKEN_REGEX.find(line.uppercase(Locale.ROOT)) ?: continue
            val prefix = line.substring(0, dateMatch.range.first).trim()
            if (prefix.contains(",") && !prefix.uppercase(Locale.ROOT).contains("BERLAKU")) {
                parseBirthPlaceCandidate(prefix)?.let { return it }
            }
        }
        return ""
    }

    private fun parseBirthPlaceCandidate(raw: String): String? {
        if (raw.isBlank()) return null
        val upper = raw.uppercase(Locale.ROOT)
        // Take the substring before any date token or comma separating place and date
        val beforeDate = DATE_TOKEN_REGEX.find(upper)?.let { upper.substring(0, it.range.first) } ?: upper
        val beforeComma = beforeDate.substringBefore(",")
        val cleaned = beforeComma
            .replace(Regex("""\b(TEMPAT|TGL|LAHIR|TTL|JENIS|KELAMIN|GOL|DARAH|ALAMAT)\b"""), " ")
            .replace(Regex("""[^A-Z\s.\-]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('.', '-', ' ')
        if (cleaned.length < 3 || cleaned.length > 40) return null
        if (NON_NAME_KEYWORDS.any { kw -> cleaned == kw }) return null
        return cleaned
    }

    private fun findDateInLine(line: String): String? {
        val normalized = line.uppercase(Locale.ROOT)
        for (m in DATE_TOKEN_REGEX.findAll(normalized)) {
            val d = fixOcrDigits(m.groupValues[1]).toIntOrNull() ?: continue
            val mo = fixOcrDigits(m.groupValues[2]).toIntOrNull() ?: continue
            val y = fixOcrDigits(m.groupValues[3]).toIntOrNull() ?: continue
            if (y in 1915..2025) {
                validateIsoDate(y, mo, d)?.let { return it }
            }
        }
        for (m in SHORT_YEAR_DATE_REGEX.findAll(normalized)) {
            val d = m.groupValues[1].toIntOrNull() ?: continue
            val mo = m.groupValues[2].toIntOrNull() ?: continue
            val yy = m.groupValues[3].toIntOrNull() ?: continue
            val currentYy = Calendar.getInstance().get(Calendar.YEAR) % 100
            val year = if (yy > currentYy) 1900 + yy else 1900 + yy
            validateIsoDate(year, mo, d)?.let { return it }
        }
        return null
    }

    internal fun extractName(lines: List<String>): String {
        // Priority 1: explicit "NAMA" label line
        lines.forEachIndexed { idx, line ->
            val match = NAMA_LABEL_REGEX.find(line)
            if (match != null) {
                val inline = cleanName(match.groupValues[1])
                if (isPlausibleName(inline)) return inline

                // Sometimes OCR puts the value on the very next row
                if (idx + 1 < lines.size) {
                    val nextLine = cleanName(lines[idx + 1])
                    if (isPlausibleName(nextLine)) return nextLine
                }
            }
        }

        // Priority 2: structural fallback — uppercase name line between NIK and Tempat/Tgl Lahir
        val nikIdx = lines.indexOfFirst {
            NIK_LABEL_REGEX.containsMatchIn(it) || fixOcrDigits(it).replace(Regex("""[^0-9]"""), "").length == 16
        }
        val birthIdx = lines.indexOfFirst { BIRTH_LABEL_REGEX.containsMatchIn(it) }
        if (nikIdx >= 0 && birthIdx > nikIdx + 1) {
            for (i in (nikIdx + 1) until birthIdx) {
                val candidate = cleanName(lines[i])
                if (isPlausibleName(candidate)) return candidate
            }
        }

        return ""
    }

    private fun cleanName(raw: String): String {
        var s = raw.trim()
            .replace(Regex("""^[:;.,\-|"'`\s]+"""), "")
            .replace(Regex("""[:;|"'`]+$"""), "")
            .uppercase(Locale.ROOT)
        // Strip accidental trailing label spill if OCR merged columns
        s = s.replace(Regex("""\b(TEMPAT|LAHIR|JENIS|KELAMIN|GOL|ALAMAT)\b.*$"""), "").trim()
        // Fix digit-for-letter substitutions inside alphabetic words
        val tokens = s.split(Regex("""\s+""")).filter { it.isNotBlank() }.map { token ->
            val alphaCount = token.count { it.isLetter() }
            if (alphaCount >= 2) {
                token.replace('0', 'O')
                    .replace('1', 'I')
                    .replace('5', 'S')
                    .replace('8', 'B')
                    .replace('|', 'I')
            } else token
        }
        return tokens.joinToString(" ")
            .replace(Regex("""[^A-Z\s.'\-]"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun isPlausibleName(candidate: String): Boolean {
        if (candidate.length < 3) return false
        val letters = candidate.count { it.isLetter() }
        if (letters < 3) return false
        val upper = candidate.uppercase(Locale.ROOT)
        if (NON_NAME_KEYWORDS.any { kw -> upper == kw || upper.startsWith("$kw ") }) return false
        return true
    }

    private fun fixOcrDigits(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            append(
                when (ch) {
                    'O', 'o', 'Q', 'D' -> '0'
                    'I', 'i', 'l', '|', '!' -> '1'
                    'Z', 'z' -> '2'
                    'S', 's', '$' -> '5'
                    'G' -> '6'
                    'B' -> '8'
                    'g', 'q' -> '9'
                    else -> ch
                }
            )
        }
    }

    private fun validateIsoDate(year: Int, month: Int, day: Int): String? {
        if (year !in 1915..2025 || month !in 1..12 || day !in 1..31) return null
        val cal = Calendar.getInstance().apply {
            isLenient = false
            clear()
            set(year, month - 1, day)
        }
        return try {
            cal.time
            LoanCalculator.formatDateIso(year, month, day)
        } catch (_: Exception) {
            null
        }
    }
}
