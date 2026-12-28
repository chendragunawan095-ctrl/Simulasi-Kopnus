package com.example.form.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.form.ui.theme.JetBrainsMono
import com.example.form.ui.theme.KopnusNavy
import com.example.form.ui.theme.KopnusNavyContainer
import com.example.form.ui.theme.PosOrange
import com.example.form.ui.theme.PosOrangeContainer
import com.example.form.ui.theme.PosOrangeDark
import com.example.form.util.IndoFormat
import java.util.Locale

private val FORM_UPPER_LOCALE: Locale = Locale.forLanguageTag("id-ID")

@Composable
fun SectionCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentOrange: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Surface(
                        color = if (accentOrange) PosOrangeContainer else KopnusNavyContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (accentOrange) PosOrangeDark else KopnusNavy,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            content()
        }
    }
}

@Composable
fun FormTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    helperText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Characters,
    singleLine: Boolean = true,
    mono: Boolean = false,
    prefix: String? = null,
    suffix: String? = null,
    maxLength: Int = 200,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val isPassword = keyboardType == KeyboardType.Password || keyboardType == KeyboardType.NumberPassword
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = if (isPassword) value else value.uppercase(FORM_UPPER_LOCALE),
            onValueChange = { raw ->
                if (raw.length <= maxLength) {
                    onValueChange(if (isPassword) raw else raw.uppercase(FORM_UPPER_LOCALE))
                }
            },
            enabled = enabled,
            label = { Text(label.uppercase(FORM_UPPER_LOCALE)) },
            placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder) }) else null,
            prefix = if (prefix != null) ({ Text(prefix, fontFamily = JetBrainsMono) }) else null,
            suffix = if (suffix != null) ({ Text(suffix) }) else null,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 3,
            textStyle = if (mono) {
                MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono)
            } else {
                MaterialTheme.typography.bodyLarge
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization
            ),
            visualTransformation = visualTransformation,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = KopnusNavy,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedLabelColor = PosOrangeDark,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                cursorColor = PosOrange,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!helperText.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = helperText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

/**
 * Formats pure digit strings ("22000000") as Indonesian thousands-separated Rupiah
 * ("22.000.000") purely at display time so the IME cursor never jumps while typing.
 */
private object RupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        if (original.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val sb = StringBuilder(original.length + original.length / 3)
        val origToTrans = IntArray(original.length + 1)
        origToTrans[0] = 0

        for (i in original.indices) {
            sb.append(original[i])
            origToTrans[i + 1] = sb.length
            val remaining = original.length - 1 - i
            if (remaining > 0 && remaining % 3 == 0) {
                sb.append('.')
            }
        }

        val transformed = sb.toString()
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, original.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safe = offset.coerceIn(0, transformed.length)
                var digits = 0
                for (i in 0 until safe) {
                    if (transformed[i] != '.') digits++
                }
                return digits.coerceIn(0, original.length)
            }
        }
        return TransformedText(AnnotatedString(transformed), offsetMapping)
    }
}

@Composable
fun FormRupiahField(
    label: String,
    rawDigits: String,
    onDigitsChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    showTerbilang: Boolean = false,
    helperText: String? = null,
    enabled: Boolean = true
) {
    val cleanDigits = rawDigits.filter { it.isDigit() }.take(15).let {
        if (it.length > 1) it.trimStart('0').ifEmpty { "0" } else it
    }
    val parsed = IndoFormat.parseLongSafe(cleanDigits)
    val resolvedHelper = when {
        showTerbilang && parsed > 0L -> IndoFormat.terbilangRupiah(parsed)
        else -> helperText
    }
    FormTextField(
        label = label,
        value = cleanDigits,
        onValueChange = { input ->
            val digitsOnly = input.filter { ch -> ch.isDigit() }.take(15)
            val normalized = if (digitsOnly.length > 1) digitsOnly.trimStart('0').ifEmpty { "0" } else digitsOnly
            onDigitsChange(normalized)
        },
        prefix = "Rp ",
        placeholder = "0",
        helperText = resolvedHelper,
        keyboardType = KeyboardType.Number,
        mono = true,
        maxLength = 20,
        enabled = enabled,
        visualTransformation = RupiahVisualTransformation,
        modifier = modifier
    )
}

@Composable
fun FormChipSelector(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (value, display) ->
                val isSelected = selected.equals(value, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(value) },
                    label = { Text(display) },
                    shape = RoundedCornerShape(999.dp),
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KopnusNavy,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = PosOrange
                    )
                )
            }
        }
    }
}

@Composable
fun FormSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PosOrange,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}
