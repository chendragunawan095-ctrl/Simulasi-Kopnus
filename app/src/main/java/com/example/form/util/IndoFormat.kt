package com.example.form.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object IndoFormat {
    private val indoSymbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val rupiahFmt = DecimalFormat("#,###", indoSymbols)

    private val satuan = arrayOf(
        "", "Satu", "Dua", "Tiga", "Empat", "Lima",
        "Enam", "Tujuh", "Delapan", "Sembilan", "Sepuluh", "Sebelas"
    )

    fun formatRupiah(amount: Long): String {
        if (amount <= 0L) return "0"
        return rupiahFmt.format(amount)
    }

    fun formatRupiahPrefix(amount: Long): String = "Rp ${formatRupiah(amount)}"

    fun parseLongSafe(raw: String): Long {
        val digits = raw.filter { it.isDigit() }
        return digits.toLongOrNull() ?: 0L
    }

    fun terbilang(n: Long): String {
        if (n == 0L) return "Nol"
        if (n < 0L) return "Minus ${terbilang(-n)}"
        return convertTerbilang(n).trim().replace(Regex("\\s+"), " ")
    }

    fun terbilangRupiah(n: Long): String {
        if (n <= 0L) return ""
        return "${terbilang(n)} Rupiah"
    }

    private fun convertTerbilang(n: Long): String = when {
        n < 12L -> satuan[n.toInt()]
        n < 20L -> "${convertTerbilang(n - 10L)} Belas"
        n < 100L -> "${convertTerbilang(n / 10L)} Puluh ${convertTerbilang(n % 10L)}"
        n < 200L -> "Seratus ${convertTerbilang(n - 100L)}"
        n < 1000L -> "${convertTerbilang(n / 100L)} Ratus ${convertTerbilang(n % 100L)}"
        n < 2000L -> "Seribu ${convertTerbilang(n - 1000L)}"
        n < 1_000_000L -> "${convertTerbilang(n / 1000L)} Ribu ${convertTerbilang(n % 1000L)}"
        n < 1_000_000_000L -> "${convertTerbilang(n / 1_000_000L)} Juta ${convertTerbilang(n % 1_000_000L)}"
        n < 1_000_000_000_000L -> "${convertTerbilang(n / 1_000_000_000L)} Miliar ${convertTerbilang(n % 1_000_000_000L)}"
        else -> "${convertTerbilang(n / 1_000_000_000_000L)} Triliun ${convertTerbilang(n % 1_000_000_000_000L)}"
    }

    /** Returns triple (day, month, year) parsed from dd-MM-yyyy or dd/MM/yyyy */
    fun splitDate(raw: String): Triple<String, String, String> {
        val parts = raw.trim().split(Regex("[/\\-.]")).filter { it.isNotBlank() }
        val d = parts.getOrNull(0)?.padStart(2, '0')?.take(2).orEmpty()
        val m = parts.getOrNull(1)?.padStart(2, '0')?.take(2).orEmpty()
        val y = parts.getOrNull(2)?.take(4).orEmpty()
        return Triple(d, m, y)
    }

    fun monthNameIndo(monthStr: String): String = when (monthStr.toIntOrNull()) {
        1 -> "Januari"
        2 -> "Februari"
        3 -> "Maret"
        4 -> "April"
        5 -> "Mei"
        6 -> "Juni"
        7 -> "Juli"
        8 -> "Agustus"
        9 -> "September"
        10 -> "Oktober"
        11 -> "November"
        12 -> "Desember"
        else -> monthStr
    }

    fun todayFormatted(): String =
        SimpleDateFormat("dd-MM-yyyy", Locale("id", "ID")).format(Date())

    fun estimateMonthlyInstallment(plafon: Long, tenorMonths: Int, flatRatePercentPerYear: Double = 14.0): Long {
        if (plafon <= 0L || tenorMonths <= 0) return 0L
        val principal = plafon.toDouble() / tenorMonths.toDouble()
        val monthlyInterest = plafon.toDouble() * (flatRatePercentPerYear / 100.0) / 12.0
        return Math.round(principal + monthlyInterest)
    }

    /**
     * Format tanggal panjang Indonesia: "25 Desember 2026"
     */
    fun formatDateLong(raw: String): String {
        val (d, m, y) = splitDate(raw)
        if (d.isBlank() || m.isBlank() || y.isBlank()) return raw
        return "$d ${monthNameIndo(m)} $y"
    }

    /**
     * Adds [months] to a dd-MM-yyyy / dd/MM/yyyy date string and returns dd-MM-yyyy,
     * or empty string if the input date is invalid or months <= 0.
     */
    fun addMonthsDdMmYyyy(rawDate: String, months: Int): String {
        if (months <= 0) return ""
        val (dStr, mStr, yStr) = splitDate(rawDate)
        val d = dStr.toIntOrNull() ?: return ""
        val m = mStr.toIntOrNull() ?: return ""
        val y = yStr.toIntOrNull() ?: return ""
        if (y < 1900 || m !in 1..12 || d !in 1..31) return ""
        return try {
            val cal = java.util.Calendar.getInstance().apply {
                isLenient = false
                clear()
                set(y, m - 1, d)
            }
            cal.time // validate input date
            cal.add(java.util.Calendar.MONTH, months)
            SimpleDateFormat("dd-MM-yyyy", Locale("id", "ID")).format(cal.time)
        } catch (_: Exception) {
            ""
        }
    }
}
