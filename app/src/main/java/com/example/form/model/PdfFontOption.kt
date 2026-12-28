package com.example.form.model

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.example.R

enum class PdfFontCategory(val label: String) {
    RESMI("Tulisan Resmi"),
    TULISAN_TANGAN("Tulisan Tangan Rapi")
}

enum class PdfInkColor(val id: String, val label: String, val argb: Int) {
    NAVY("navy", "Biru Tua Pena", Color.rgb(12, 28, 56)),
    BLACK("black", "Hitam Resmi", Color.rgb(20, 22, 26)),
    ROYAL_BLUE("blue", "Biru Pulpen", Color.rgb(22, 62, 138));

    companion object {
        fun fromId(id: String?): PdfInkColor = entries.firstOrNull { it.id == id } ?: NAVY
    }
}

enum class PdfFontOption(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val category: PdfFontCategory,
    @FontRes val fontResId: Int,
    val sizeMultiplier: Float = 1.0f
) {
    ARIMO(
        id = "arimo",
        displayName = "Arial (Arimo)",
        subtitle = "Tegas, rapi & standar resmi",
        category = PdfFontCategory.RESMI,
        fontResId = R.font.arimo,
        sizeMultiplier = 1.0f
    ),
    TINOS(
        id = "tinos",
        displayName = "Times New Roman (Tinos)",
        subtitle = "Klasik formal surat menyurat",
        category = PdfFontCategory.RESMI,
        fontResId = R.font.tinos,
        sizeMultiplier = 1.04f
    ),
    MERRIWEATHER(
        id = "merriweather",
        displayName = "Serif Klasik",
        subtitle = "Elegan & berwibawa",
        category = PdfFontCategory.RESMI,
        fontResId = R.font.merriweather,
        sizeMultiplier = 0.90f
    ),
    INTER(
        id = "inter",
        displayName = "Inter Modern",
        subtitle = "Bersih & sangat mudah dibaca",
        category = PdfFontCategory.RESMI,
        fontResId = R.font.inter,
        sizeMultiplier = 0.98f
    ),
    JAKARTA(
        id = "jakarta",
        displayName = "Jakarta Eksekutif",
        subtitle = "Modern profesional",
        category = PdfFontCategory.RESMI,
        fontResId = R.font.plus_jakarta_sans,
        sizeMultiplier = 0.96f
    ),
    MONO(
        id = "mono",
        displayName = "Mesin Tik (Courier)",
        subtitle = "Karakter sejajar seperti ketikan",
        category = PdfFontCategory.RESMI,
        fontResId = R.font.jetbrains_mono,
        sizeMultiplier = 0.90f
    ),
    PATRICK_HAND(
        id = "patrick_hand",
        displayName = "Tangan Cetak Rapi",
        subtitle = "Seperti tulisan tangan balok petugas",
        category = PdfFontCategory.TULISAN_TANGAN,
        fontResId = R.font.patrick_hand,
        sizeMultiplier = 1.12f
    ),
    KALAM(
        id = "kalam",
        displayName = "Tangan Pena Alami",
        subtitle = "Goresan pulpen harian yang rapi",
        category = PdfFontCategory.TULISAN_TANGAN,
        fontResId = R.font.kalam,
        sizeMultiplier = 1.06f
    ),
    CAVEAT(
        id = "caveat",
        displayName = "Tangan Miring Halus",
        subtitle = "Luwes, miring ringan & bersih",
        category = PdfFontCategory.TULISAN_TANGAN,
        fontResId = R.font.caveat,
        sizeMultiplier = 1.24f
    ),
    PLAYPEN(
        id = "playpen",
        displayName = "Tangan Bulat Rapi",
        subtitle = "Ramah, jelas & tidak bertumpuk",
        category = PdfFontCategory.TULISAN_TANGAN,
        fontResId = R.font.playpen_sans,
        sizeMultiplier = 0.96f
    ),
    ARCHITECTS_DAUGHTER(
        id = "architects_daughter",
        displayName = "Tangan Balok Arsitek",
        subtitle = "Huruf cetak tegak & sangat rapi",
        category = PdfFontCategory.TULISAN_TANGAN,
        fontResId = R.font.architects_daughter,
        sizeMultiplier = 0.98f
    ),
    HANDLEE(
        id = "handlee",
        displayName = "Tangan Pena Harian",
        subtitle = "Alami, lembut & mudah dibaca",
        category = PdfFontCategory.TULISAN_TANGAN,
        fontResId = R.font.handlee,
        sizeMultiplier = 1.06f
    ),
    INDIE_FLOWER(
        id = "indie_flower",
        displayName = "Tangan Santai Bulat",
        subtitle = "Angka jelas & goresan hidup",
        category = PdfFontCategory.TULISAN_TANGAN,
        fontResId = R.font.indie_flower,
        sizeMultiplier = 1.12f
    ),
    SHADOWS_INTO_LIGHT(
        id = "shadows_into_light",
        displayName = "Tangan Ramping 0.5",
        subtitle = "Tinggi, tipis seperti pulpen gel",
        category = PdfFontCategory.TULISAN_TANGAN,
        fontResId = R.font.shadows_into_light,
        sizeMultiplier = 1.18f
    ),
    BAD_SCRIPT(
        id = "bad_script",
        displayName = "Tangan Miring Pulpen",
        subtitle = "Luwes seperti catatan tinta halus",
        category = PdfFontCategory.TULISAN_TANGAN,
        fontResId = R.font.bad_script,
        sizeMultiplier = 1.08f
    ),
    MALI(
        id = "mali",
        displayName = "Tangan Simpel Rapi",
        subtitle = "Proporsional & bersih di dalam kotak",
        category = PdfFontCategory.TULISAN_TANGAN,
        fontResId = R.font.mali,
        sizeMultiplier = 1.00f
    );

    fun toComposeFontFamily(): FontFamily = FontFamily(
        Font(fontResId, FontWeight.Normal),
        Font(fontResId, FontWeight.Medium),
        Font(fontResId, FontWeight.Bold)
    )

    fun loadTypeface(context: Context, bold: Boolean = false): Typeface {
        val base = try {
            ResourcesCompat.getFont(context, fontResId)
        } catch (_: Exception) {
            null
        } ?: when (this) {
            TINOS, MERRIWEATHER -> Typeface.SERIF
            MONO -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }
        return if (bold) Typeface.create(base, Typeface.BOLD) else Typeface.create(base, Typeface.NORMAL)
    }

    companion object {
        fun fromId(id: String?): PdfFontOption = entries.firstOrNull { it.id == id } ?: ARIMO
    }
}
