package com.example.form.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.form.model.PdfFontCategory
import com.example.form.model.PdfFontOption
import com.example.form.model.PdfInkColor
import com.example.form.ui.theme.KopnusNavy
import com.example.form.ui.theme.KopnusNavyContainer
import com.example.form.ui.theme.PosOrange
import com.example.form.ui.theme.PosOrangeContainer
import com.example.form.ui.theme.PosOrangeDark

@Composable
fun PdfFontPickerContent(
    selectedFont: PdfFontOption,
    selectedInk: PdfInkColor,
    onSelectFont: (PdfFontOption) -> Unit,
    onSelectInk: (PdfInkColor) -> Unit
) {
    val activeFamily = remember(selectedFont) { selectedFont.toComposeFontFamily() }
    val inkComposeColor = remember(selectedInk) { Color(selectedInk.argb) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live simulated A4 paper preview strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, KopnusNavy.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONTOH HASIL CETAK A4",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PosOrangeDark
                    )
                    Surface(
                        color = KopnusNavyContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = selectedFont.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = KopnusNavy,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "KUSYONO — 1508122112570001",
                    fontFamily = activeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (15f * selectedFont.sizeMultiplier).coerceIn(13f, 21f).sp,
                    color = inkComposeColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Muara Bungo, 26 Desember 2026 • Rp 22.000.000",
                    fontFamily = activeFamily,
                    fontSize = (13f * selectedFont.sizeMultiplier).coerceIn(11.5f, 18f).sp,
                    color = inkComposeColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Ink color selector
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Warna Tinta Cetakan",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PdfInkColor.entries.forEach { ink ->
                    val isSel = ink == selectedInk
                    FilterChip(
                        selected = isSel,
                        onClick = { onSelectInk(ink) },
                        shape = RoundedCornerShape(999.dp),
                        label = { Text(ink.label) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(ink.argb))
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KopnusNavy,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Grouped font list (Official + Neat Handwriting)
        PdfFontCategory.entries.forEach { category ->
            val fonts = remember(category) { PdfFontOption.entries.filter { it.category == category } }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = KopnusNavy
                )
                fonts.forEach { fontOpt ->
                    val isSelected = fontOpt == selectedFont
                    val optFamily = remember(fontOpt) { fontOpt.toComposeFontFamily() }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectFont(fontOpt) }
                            .testTag("pdf_font_option_${fontOpt.id}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) PosOrange else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = if (isSelected) PosOrangeContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fontOpt.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) PosOrangeDark else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = fontOpt.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Contoh: Nama Nasabah • Rp 22.000.000",
                                    fontFamily = optFamily,
                                    fontSize = (13.5f * fontOpt.sizeMultiplier).coerceIn(12f, 18.5f).sp,
                                    color = Color(selectedInk.argb),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Terpilih",
                                    tint = PosOrangeDark,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact horizontal font switcher for Step 8 (Cetak A4) and PDF Preview sheet.
 */
@Composable
fun CompactPdfFontSelector(
    selectedFont: PdfFontOption,
    onSelectFont: (PdfFontOption) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Gaya Tulisan PDF: ${selectedFont.displayName}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = KopnusNavy
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PdfFontOption.entries.forEach { fontOpt ->
                val active = fontOpt == selectedFont
                val optFamily = remember(fontOpt) { fontOpt.toComposeFontFamily() }
                FilterChip(
                    selected = active,
                    onClick = { onSelectFont(fontOpt) },
                    shape = RoundedCornerShape(999.dp),
                    label = {
                        Text(
                            text = fontOpt.displayName,
                            fontFamily = optFamily,
                            fontSize = if (fontOpt == PdfFontOption.CAVEAT) 15.sp else 13.sp,
                            maxLines = 1
                        )
                    },
                    leadingIcon = if (active) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PosOrange,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    )
                )
            }
        }
    }
}
