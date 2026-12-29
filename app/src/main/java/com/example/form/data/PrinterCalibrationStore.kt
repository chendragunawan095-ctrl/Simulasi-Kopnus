package com.example.form.data

import android.content.Context
import android.content.SharedPreferences
import com.example.form.model.PdfFontOption
import com.example.form.model.PdfInkColor
import org.json.JSONObject

/**
 * Saved manual adjustment for a single field/box/signature on a PDF page.
 * Offsets are normalized page fractions [0..1] so they remain resolution- and DPI-independent.
 */
data class FieldAdjustment(
    val dxN: Float = 0f,
    val dyN: Float = 0f,
    val sizeScale: Float = 1f,
    val stepScale: Float = 1f,
    val boldOverride: Int = 0,
    val italic: Boolean = false
) {
    fun isDefault(): Boolean =
        kotlin.math.abs(dxN) < 0.00005f &&
            kotlin.math.abs(dyN) < 0.00005f &&
            kotlin.math.abs(sizeScale - 1f) < 0.005f &&
            kotlin.math.abs(stepScale - 1f) < 0.005f &&
            boldOverride == 0 &&
            !italic
}

/**
 * Local per-device printer margin calibration (in millimeters), per-field visual position
 * overrides (dx, dy, font scale, boxed-digit spacing), plus preferred PDF font & ink color.
 */
class PrinterCalibrationStore(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("kopnus_printer_cal", Context.MODE_PRIVATE)

    init {
        ensureDefaultPresetSeeded()
    }

    fun getOffsetXMm(formCode: String): Float = prefs.getFloat("${formCode}_x", 0f)
    fun getOffsetYMm(formCode: String): Float = prefs.getFloat("${formCode}_y", 0f)

    fun setOffset(formCode: String, xMm: Float, yMm: Float) {
        prefs.edit()
            .putFloat("${formCode}_x", xMm.coerceIn(-12f, 12f))
            .putFloat("${formCode}_y", yMm.coerceIn(-12f, 12f))
            .apply()
    }

    fun reset(formCode: String) {
        prefs.edit().remove("${formCode}_x").remove("${formCode}_y").apply()
    }

    fun getSelectedFont(): PdfFontOption =
        PdfFontOption.fromId(prefs.getString(KEY_PDF_FONT, PdfFontOption.CAVEAT.id))

    fun setSelectedFont(option: PdfFontOption) {
        prefs.edit().putString(KEY_PDF_FONT, option.id).apply()
    }

    fun getSelectedInk(): PdfInkColor =
        PdfInkColor.fromId(prefs.getString(KEY_PDF_INK, PdfInkColor.BLACK.id))

    fun setSelectedInk(ink: PdfInkColor) {
        prefs.edit().putString(KEY_PDF_INK, ink.id).apply()
    }

    fun isStampAoSignature(): Boolean = prefs.getBoolean(KEY_STAMP_AO, true)
    fun setStampAoSignature(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STAMP_AO, enabled).apply()
    }

    fun isStampAdminSignature(): Boolean = prefs.getBoolean(KEY_STAMP_ADMIN, true)
    fun setStampAdminSignature(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STAMP_ADMIN, enabled).apply()
    }

    fun isStampKacabSignature(): Boolean = prefs.getBoolean(KEY_STAMP_KACAB, true)
    fun setStampKacabSignature(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STAMP_KACAB, enabled).apply()
    }

    fun getDefaultPageAdjustments(pageKey: String): Map<String, FieldAdjustment> =
        loadDefaultPreset().fieldAdjustments[pageKey].orEmpty()

    fun getPageAdjustments(pageKey: String): Map<String, FieldAdjustment> {
        val raw = prefs.getString("$KEY_FIELDS_PREFIX$pageKey", null)
            ?: return getDefaultPageAdjustments(pageKey)
        return parsePageAdjustmentsJson(raw)
    }

    fun savePageAdjustments(pageKey: String, adjustments: Map<String, FieldAdjustment>) {
        val filtered = adjustments.filterValues { !it.isDefault() }
        if (filtered.isEmpty()) {
            if (getDefaultPageAdjustments(pageKey).isNotEmpty()) {
                // Keep explicit empty JSON so clearing a page does not revert to bundled defaults
                prefs.edit().putString("$KEY_FIELDS_PREFIX$pageKey", "{}").apply()
            } else {
                prefs.edit().remove("$KEY_FIELDS_PREFIX$pageKey").apply()
            }
            return
        }
        val obj = JSONObject()
        filtered.forEach { (k, adj) ->
            val item = JSONObject().apply {
                put("dx", adj.dxN.toDouble())
                put("dy", adj.dyN.toDouble())
                put("sz", adj.sizeScale.toDouble())
                put("sp", adj.stepScale.toDouble())
                if (adj.boldOverride != 0) put("bd", adj.boldOverride)
                if (adj.italic) put("it", true)
            }
            obj.put(k, item)
        }
        prefs.edit().putString("$KEY_FIELDS_PREFIX$pageKey", obj.toString()).apply()
    }

    fun resetPageAdjustments(pageKey: String) {
        prefs.edit().remove("$KEY_FIELDS_PREFIX$pageKey").apply()
    }

    fun getLayoutBackupSummary(): LayoutBackupSummary {
        var pageCount = 0
        var fieldCount = 0
        val offsetForms = mutableSetOf<String>()

        prefs.all.forEach { (key, value) ->
            when {
                key.startsWith(KEY_FIELDS_PREFIX) && value is String -> {
                    try {
                        val obj = JSONObject(value)
                        val count = obj.length()
                        if (count > 0) {
                            pageCount++
                            fieldCount += count
                        }
                    } catch (_: Exception) {
                        // Ignore malformed legacy entry
                    }
                }
                key.endsWith("_x") && value is Number && kotlin.math.abs(value.toFloat()) >= 0.01f -> {
                    offsetForms.add(key.removeSuffix("_x"))
                }
                key.endsWith("_y") && value is Number && kotlin.math.abs(value.toFloat()) >= 0.01f -> {
                    offsetForms.add(key.removeSuffix("_y"))
                }
            }
        }
        return LayoutBackupSummary(
            customizedPageCount = pageCount,
            customizedFieldCount = fieldCount,
            formOffsetCount = offsetForms.size
        )
    }

    fun exportLayoutBackupJson(): String {
        val root = JSONObject()
        root.put("format", BACKUP_FORMAT_ID)
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("fontId", getSelectedFont().id)
        root.put("inkId", getSelectedInk().id)

        val offsetForms = mutableSetOf<String>()
        val fieldPagesObj = JSONObject()

        prefs.all.forEach { (key, value) ->
            when {
                key.startsWith(KEY_FIELDS_PREFIX) && value is String -> {
                    val pageKey = key.removePrefix(KEY_FIELDS_PREFIX)
                    val parsed = getPageAdjustments(pageKey)
                    if (parsed.isNotEmpty()) {
                        val pageObj = JSONObject()
                        parsed.forEach { (fieldKey, adj) ->
                            val item = JSONObject().apply {
                                put("dx", adj.dxN.toDouble())
                                put("dy", adj.dyN.toDouble())
                                put("sz", adj.sizeScale.toDouble())
                                put("sp", adj.stepScale.toDouble())
                                if (adj.boldOverride != 0) put("bd", adj.boldOverride)
                                if (adj.italic) put("it", true)
                            }
                            pageObj.put(fieldKey, item)
                        }
                        fieldPagesObj.put(pageKey, pageObj)
                    }
                }
                key.endsWith("_x") -> offsetForms.add(key.removeSuffix("_x"))
                key.endsWith("_y") -> offsetForms.add(key.removeSuffix("_y"))
            }
        }

        val offsetsObj = JSONObject()
        offsetForms.forEach { formCode ->
            val x = getOffsetXMm(formCode)
            val y = getOffsetYMm(formCode)
            if (kotlin.math.abs(x) >= 0.01f || kotlin.math.abs(y) >= 0.01f) {
                offsetsObj.put(
                    formCode,
                    JSONObject().apply {
                        put("x", x.toDouble())
                        put("y", y.toDouble())
                    }
                )
            }
        }

        root.put("formOffsets", offsetsObj)
        root.put("fieldAdjustments", fieldPagesObj)
        return root.toString(2)
    }

    fun importLayoutBackupJson(rawJson: String): Result<LayoutBackupSummary> {
        return try {
            val root = JSONObject(rawJson.trim())
            val format = root.optString("format", "")
            if (format != BACKUP_FORMAT_ID) {
                return Result.failure(
                    IllegalArgumentException("File bukan cadangan tata letak KopnusForm yang valid.")
                )
            }

            // Parse & validate offsets first before modifying existing prefs
            val parsedOffsets = mutableMapOf<String, Pair<Float, Float>>()
            val offsetsObj = root.optJSONObject("formOffsets")
            if (offsetsObj != null) {
                val formKeys = offsetsObj.keys()
                while (formKeys.hasNext()) {
                    val formCode = formKeys.next().trim()
                    if (formCode.isEmpty() || formCode.length > 64) continue
                    val item = offsetsObj.optJSONObject(formCode) ?: continue
                    val x = safeFiniteFloat(item.optDouble("x", 0.0), -12f, 12f, 0f)
                    val y = safeFiniteFloat(item.optDouble("y", 0.0), -12f, 12f, 0f)
                    if (kotlin.math.abs(x) >= 0.01f || kotlin.math.abs(y) >= 0.01f) {
                        parsedOffsets[formCode] = x to y
                    }
                }
            }

            // Parse & validate per-field adjustments
            val parsedPages = mutableMapOf<String, Map<String, FieldAdjustment>>()
            val pagesObj = root.optJSONObject("fieldAdjustments")
            var totalFields = 0
            if (pagesObj != null) {
                val pageKeys = pagesObj.keys()
                while (pageKeys.hasNext()) {
                    val pageKey = pageKeys.next().trim()
                    if (pageKey.isEmpty() || pageKey.length > 80) continue
                    val pageObj = pagesObj.optJSONObject(pageKey) ?: continue
                    val fieldMap = mutableMapOf<String, FieldAdjustment>()
                    val fKeys = pageObj.keys()
                    while (fKeys.hasNext()) {
                        val fk = fKeys.next().trim()
                        if (fk.isEmpty() || fk.length > 64) continue
                        val item = pageObj.optJSONObject(fk) ?: continue
                        val adj = FieldAdjustment(
                            dxN = safeFiniteFloat(item.optDouble("dx", 0.0), -0.35f, 0.35f, 0f),
                            dyN = safeFiniteFloat(item.optDouble("dy", 0.0), -0.35f, 0.35f, 0f),
                            sizeScale = safeFiniteFloat(item.optDouble("sz", 1.0), 0.50f, 2.20f, 1f),
                            stepScale = safeFiniteFloat(item.optDouble("sp", 1.0), 0.65f, 1.60f, 1f),
                            boldOverride = item.optInt("bd", 0).coerceIn(-1, 1),
                            italic = item.optBoolean("it", false)
                        )
                        if (!adj.isDefault()) {
                            fieldMap[fk] = adj
                        }
                    }
                    if (fieldMap.isNotEmpty()) {
                        parsedPages[pageKey] = fieldMap
                        totalFields += fieldMap.size
                    }
                }
            }

            val importedFont = root.optString("fontId", "").takeIf { it.isNotBlank() }?.let { PdfFontOption.fromId(it) }
            val importedInk = root.optString("inkId", "").takeIf { it.isNotBlank() }?.let { PdfInkColor.fromId(it) }

            // Atomically replace saved layout overrides
            val editor = prefs.edit()
            prefs.all.keys.forEach { existingKey ->
                if (existingKey.startsWith(KEY_FIELDS_PREFIX) ||
                    existingKey.endsWith("_x") ||
                    existingKey.endsWith("_y")
                ) {
                    editor.remove(existingKey)
                }
            }

            parsedOffsets.forEach { (formCode, pair) ->
                editor.putFloat("${formCode}_x", pair.first)
                editor.putFloat("${formCode}_y", pair.second)
            }

            parsedPages.forEach { (pageKey, fieldMap) ->
                val serialized = JSONObject()
                fieldMap.forEach { (fk, adj) ->
                    serialized.put(
                        fk,
                        JSONObject().apply {
                            put("dx", adj.dxN.toDouble())
                            put("dy", adj.dyN.toDouble())
                            put("sz", adj.sizeScale.toDouble())
                            put("sp", adj.stepScale.toDouble())
                            if (adj.boldOverride != 0) put("bd", adj.boldOverride)
                            if (adj.italic) put("it", true)
                        }
                    )
                }
                editor.putString("$KEY_FIELDS_PREFIX$pageKey", serialized.toString())
            }

            if (importedFont != null) editor.putString(KEY_PDF_FONT, importedFont.id)
            if (importedInk != null) editor.putString(KEY_PDF_INK, importedInk.id)
            // Keep imported partial backups faithful by marking omitted bundled-default pages as empty
            loadDefaultPreset().fieldAdjustments.keys.forEach { defaultPageKey ->
                if (defaultPageKey !in parsedPages) {
                    editor.putString("$KEY_FIELDS_PREFIX$defaultPageKey", "{}")
                }
            }
            editor.putInt(KEY_DEFAULT_PRESET_VERSION, DEFAULT_PRESET_VERSION)
            editor.apply()

            Result.success(
                LayoutBackupSummary(
                    customizedPageCount = parsedPages.size,
                    customizedFieldCount = totalFields,
                    formOffsetCount = parsedOffsets.size
                )
            )
        } catch (_: Exception) {
            Result.failure(
                IllegalArgumentException("File rusak atau format tidak dikenali. Pilih file .json hasil export dari aplikasi ini.")
            )
        }
    }

    private fun ensureDefaultPresetSeeded() {
        val currentVersion = prefs.getInt(KEY_DEFAULT_PRESET_VERSION, 0)
        if (currentVersion >= DEFAULT_PRESET_VERSION) return
        if (currentVersion in 1..2) {
            // Upgrade from v1/v2 -> v3: keep all user edits on other pages, clear only the replaced
            // PEMBUKAAN_REK_p0 offsets so the new full-page A4 logo-baru coordinates align cleanly.
            prefs.edit()
                .remove("${KEY_FIELDS_PREFIX}PEMBUKAAN_REK_p0")
                .putInt(KEY_DEFAULT_PRESET_VERSION, DEFAULT_PRESET_VERSION)
                .apply()
            return
        }
        val raw = loadDefaultPresetJson(appContext) ?: return
        val result = importLayoutBackupJson(raw)
        if (result.isFailure) {
            prefs.edit().putInt(KEY_DEFAULT_PRESET_VERSION, DEFAULT_PRESET_VERSION).apply()
        }
    }

    private fun loadDefaultPreset(): DefaultLayoutPreset {
        cachedDefaultPreset?.let { return it }
        return synchronized(defaultPresetLock) {
            cachedDefaultPreset?.let { return it }
            val raw = loadDefaultPresetJson(appContext)
            val parsed = parseDefaultPreset(raw)
            cachedDefaultPreset = parsed
            parsed
        }
    }

    private fun parsePageAdjustmentsJson(raw: String): Map<String, FieldAdjustment> {
        return try {
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, FieldAdjustment>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val item = obj.optJSONObject(k) ?: continue
                val adj = FieldAdjustment(
                    dxN = safeFiniteFloat(item.optDouble("dx", 0.0), -0.35f, 0.35f, 0f),
                    dyN = safeFiniteFloat(item.optDouble("dy", 0.0), -0.35f, 0.35f, 0f),
                    sizeScale = safeFiniteFloat(item.optDouble("sz", 1.0), 0.50f, 2.20f, 1f),
                    stepScale = safeFiniteFloat(item.optDouble("sp", 1.0), 0.65f, 1.60f, 1f),
                    boldOverride = item.optInt("bd", 0).coerceIn(-1, 1),
                    italic = item.optBoolean("it", false)
                )
                if (!adj.isDefault()) out[k] = adj
            }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun safeFiniteFloat(value: Double, min: Float, max: Float, fallback: Float): Float {
        if (!value.isFinite()) return fallback
        return value.toFloat().coerceIn(min, max)
    }

    private data class DefaultLayoutPreset(
        val fontId: String = PdfFontOption.CAVEAT.id,
        val inkId: String = PdfInkColor.BLACK.id,
        val fieldAdjustments: Map<String, Map<String, FieldAdjustment>> = emptyMap()
    )

    companion object {
        private const val KEY_PDF_FONT = "pdf_font_id"
        private const val KEY_PDF_INK = "pdf_ink_id"
        private const val KEY_STAMP_AO = "stamp_sig_ao"
        private const val KEY_STAMP_ADMIN = "stamp_sig_admin"
        private const val KEY_STAMP_KACAB = "stamp_sig_kacab"
        private const val KEY_FIELDS_PREFIX = "field_adj_"
        private const val KEY_DEFAULT_PRESET_VERSION = "default_layout_preset_version"
        private const val DEFAULT_PRESET_ASSET = "default_layout_backup.json"
        private const val DEFAULT_PRESET_VERSION = 3
        const val BACKUP_FORMAT_ID = "kopnusform_layout_backup"
        private const val BACKUP_VERSION = 1

        private val defaultPresetLock = Any()

        @Volatile
        private var cachedDefaultPreset: DefaultLayoutPreset? = null

        private fun loadDefaultPresetJson(context: Context): String? {
            return try {
                context.assets.open(DEFAULT_PRESET_ASSET).bufferedReader().use { it.readText() }
            } catch (_: Exception) {
                null
            }
        }

        private fun parseDefaultPreset(raw: String?): DefaultLayoutPreset {
            if (raw.isNullOrBlank()) return DefaultLayoutPreset()
            return try {
                val root = JSONObject(raw.trim())
                if (root.optString("format", "") != BACKUP_FORMAT_ID) return DefaultLayoutPreset()
                val fontId = root.optString("fontId", PdfFontOption.CAVEAT.id)
                    .ifBlank { PdfFontOption.CAVEAT.id }
                val inkId = root.optString("inkId", PdfInkColor.BLACK.id)
                    .ifBlank { PdfInkColor.BLACK.id }
                val pagesObj = root.optJSONObject("fieldAdjustments")
                val pagesMap = mutableMapOf<String, Map<String, FieldAdjustment>>()
                if (pagesObj != null) {
                    val pageKeys = pagesObj.keys()
                    while (pageKeys.hasNext()) {
                        val pageKey = pageKeys.next().trim()
                        if (pageKey.isEmpty() || pageKey.length > 80) continue
                        val pageObj = pagesObj.optJSONObject(pageKey) ?: continue
                        val fieldMap = mutableMapOf<String, FieldAdjustment>()
                        val fKeys = pageObj.keys()
                        while (fKeys.hasNext()) {
                            val fk = fKeys.next().trim()
                            if (fk.isEmpty() || fk.length > 64) continue
                            val item = pageObj.optJSONObject(fk) ?: continue
                            val dx = item.optDouble("dx", 0.0)
                            val dy = item.optDouble("dy", 0.0)
                            val sz = item.optDouble("sz", 1.0)
                            val sp = item.optDouble("sp", 1.0)
                            val adj = FieldAdjustment(
                                dxN = if (dx.isFinite()) dx.toFloat().coerceIn(-0.35f, 0.35f) else 0f,
                                dyN = if (dy.isFinite()) dy.toFloat().coerceIn(-0.35f, 0.35f) else 0f,
                                sizeScale = if (sz.isFinite()) sz.toFloat().coerceIn(0.50f, 2.20f) else 1f,
                                stepScale = if (sp.isFinite()) sp.toFloat().coerceIn(0.65f, 1.60f) else 1f,
                                boldOverride = item.optInt("bd", 0).coerceIn(-1, 1),
                                italic = item.optBoolean("it", false)
                            )
                            if (!adj.isDefault()) {
                                fieldMap[fk] = adj
                            }
                        }
                        if (fieldMap.isNotEmpty()) {
                            pagesMap[pageKey] = fieldMap
                        }
                    }
                }
                DefaultLayoutPreset(
                    fontId = fontId,
                    inkId = inkId,
                    fieldAdjustments = pagesMap
                )
            } catch (_: Exception) {
                DefaultLayoutPreset()
            }
        }
    }
}

data class LayoutBackupSummary(
    val customizedPageCount: Int = 0,
    val customizedFieldCount: Int = 0,
    val formOffsetCount: Int = 0
) {
    val hasAnySettings: Boolean
        get() = customizedPageCount > 0 || formOffsetCount > 0
}
