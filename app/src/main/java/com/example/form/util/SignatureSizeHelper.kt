package com.example.form.util

import kotlin.math.roundToInt

/**
 * Shared integer scale for signature sizing across the entire app.
 * Default is 0 (100% original size). Negative levels shrink down to -10 (50%),
 * positive levels enlarge up to +15 (220%).
 */
object SignatureSizeHelper {
    const val MIN_LEVEL = -10
    const val MAX_LEVEL = 15
    const val DEFAULT_LEVEL = 0

    const val MIN_SCALE = 0.50f
    const val MAX_SCALE = 2.20f

    fun clamp(level: Int): Int = level.coerceIn(MIN_LEVEL, MAX_LEVEL)

    fun levelToScale(level: Int): Float {
        val c = clamp(level)
        return if (c >= 0) {
            1f + c * 0.08f
        } else {
            1f + c * 0.05f
        }
    }

    fun scaleToLevel(scale: Float): Int {
        val s = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        return if (s >= 1f) {
            ((s - 1f) / 0.08f).roundToInt().coerceIn(0, MAX_LEVEL)
        } else {
            ((s - 1f) / 0.05f).roundToInt().coerceIn(MIN_LEVEL, 0)
        }
    }

    fun parseLevel(raw: String?): Int = clamp(raw?.trim()?.toIntOrNull() ?: DEFAULT_LEVEL)

    fun formatLevel(level: Int): String {
        val c = clamp(level)
        return if (c > 0) "+$c" else "$c"
    }
}
