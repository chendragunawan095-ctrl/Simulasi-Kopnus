package com.example

import com.example.domain.KtpParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KtpParserTest {

    @Test
    fun parse_standardMaleKtp_extractsAndVerifiesWithNik() {
        val lines = listOf(
            "PROVINSI JAMBI",
            "KABUPATEN BUNGO",
            "NIK : 1508011504600001",
            "Nama : BUDI SANTOSO",
            "Tempat/Tgl Lahir : MUARA BUNGO, 15-04-1960",
            "Jenis Kelamin : LAKI-LAKI"
        )

        val result = KtpParser.parse(lines, currentYear = 2026)
        assertEquals("BUDI SANTOSO", result.name)
        assertEquals("1960-04-15", result.birthDateIso)
        assertEquals("1960-04-15", result.nikBirthDateIso)
        assertEquals("1960-04-15", result.textBirthDateIso)
        assertTrue(result.isDateVerifiedByNik)
        assertFalse(result.hasDateConflict)
    }

    @Test
    fun parse_femaleNik_subtracts40FromDay() {
        val lines = listOf(
            "PROVINSI JAMBI",
            "NIK: 1508015208550002", // 52 - 40 = 12 Aug 1955
            "Nama",
            "SITI AMINAH",
            "Tempat/Tgl Lahir: BUNGO, 12-08-1955",
            "Jenis Kelamin : PEREMPUAN"
        )

        val result = KtpParser.parse(lines, currentYear = 2026)
        assertEquals("SITI AMINAH", result.name)
        assertEquals("1955-08-12", result.birthDateIso)
        assertTrue(result.isDateVerifiedByNik)
    }

    @Test
    fun parse_ocrDigitNoiseInNikAndName_recoversCleanData() {
        val lines = listOf(
            "NIK : 15O8O1O51249OOO1", // O instead of 0
            "NAMA : H. 5UPARMAN",
            "TEMPAT/TGL LAHIR : JAMBI, 05-12-1949"
        )

        val result = KtpParser.parse(lines, currentYear = 2026)
        assertEquals("H. SUPARMAN", result.name)
        assertEquals("1949-12-05", result.birthDateIso)
        assertTrue(result.isDateVerifiedByNik)
    }

    @Test
    fun parse_conflictingDates_flagsConflictAndKeepsBothOptions() {
        val lines = listOf(
            "NIK : 1508011504600001", // 15-04-1960
            "Nama : AHMAD YANI",
            "Tempat/Tgl Lahir : BUNGO, 16-04-1960"
        )

        val result = KtpParser.parse(lines, currentYear = 2026)
        assertEquals("AHMAD YANI", result.name)
        assertTrue(result.hasDateConflict)
        assertFalse(result.isDateVerifiedByNik)
        assertEquals("1960-04-15", result.nikBirthDateIso)
        assertEquals("1960-04-16", result.textBirthDateIso)
    }

    @Test
    fun parse_missingTextDate_fallsBackToNikBirthDate() {
        val lines = listOf(
            "NIK : 1508014703520003", // female: 07-03-1952
            "Nama : DARMAWATI",
            "Tempat/Tgl Lahir : BUNGO, buram"
        )

        val result = KtpParser.parse(lines, currentYear = 2026)
        assertEquals("DARMAWATI", result.name)
        assertEquals("1952-03-07", result.birthDateIso)
        assertEquals("1952-03-07", result.nikBirthDateIso)
    }
}
