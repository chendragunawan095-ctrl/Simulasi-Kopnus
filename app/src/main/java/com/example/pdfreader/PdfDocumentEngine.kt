package com.example.pdfreader

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

sealed class PdfOpenResult {
    data class Success(
        val documentName: String,
        val fileSizeBytes: Long?,
        val pageCount: Int,
        val defaultAspectRatio: Float
    ) : PdfOpenResult()

    data class Error(val kind: PdfErrorKind) : PdfOpenResult()
}

enum class PdfErrorKind {
    EMPTY_URI,
    PERMISSION_DENIED,
    PASSWORD_PROTECTED,
    CORRUPT_OR_UNSUPPORTED
}

/**
 * Low-RAM PDF rendering engine backed by Android's built-in [PdfRenderer].
 * - Zero third-party PDF library bloat.
 * - Strict byte-budgeted LRU bitmap cache (8-20 MB cap) for base-resolution pages.
 * - Single-slot high-resolution bitmap override for the active zoomed page (max ~3.2M px).
 * - Streaming PrintDocumentAdapter with an 8 KB copy buffer (never loads whole PDF into RAM).
 */
class PdfDocumentEngine(private val appContext: Context) {

    private val renderMutex = Mutex()
    private val cacheLock = Any()

    @Volatile
    private var renderer: PdfRenderer? = null

    @Volatile
    private var fileDescriptor: ParcelFileDescriptor? = null

    @Volatile
    private var sourceUri: Uri? = null

    @Volatile
    private var tempCopyFile: File? = null

    @Volatile
    private var displayName: String = "Dokumen.pdf"

    @Volatile
    var pageCount: Int = 0
        private set

    private val aspectRatios = ConcurrentHashMap<Int, Float>()

    // Cap cache strictly between 8 MB and 20 MB (~10% of max app heap) so RAM stays light.
    private val maxCacheBytes: Int = minOf(
        20 * 1024 * 1024,
        (Runtime.getRuntime().maxMemory() / 10L).toInt().coerceAtLeast(8 * 1024 * 1024)
    )

    private val pageCache = object : LruCache<PageCacheKey, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: PageCacheKey, value: Bitmap): Int = value.allocationByteCount
    }

    // Single hi-res slot for the currently zoomed page; dropped as soon as user unzooms or moves away.
    private var hiResSlot: HiResPageSlot? = null

    private data class PageCacheKey(val index: Int, val widthBucket: Int)
    private data class HiResPageSlot(val index: Int, val widthPx: Int, val bitmap: Bitmap)

    suspend fun open(uri: Uri?): PdfOpenResult = withContext(Dispatchers.IO) {
        if (uri == null) return@withContext PdfOpenResult.Error(PdfErrorKind.EMPTY_URI)

        close()
        cleanupStaleTempFiles()

        sourceUri = uri
        val (resolvedName, resolvedSize) = queryDocumentMeta(uri)
        displayName = resolvedName

        // First try direct seekable file descriptor (zero disk copy, zero extra RAM).
        val directResult = tryOpenDirect(uri)
        val opened = when (directResult) {
            is DirectOpenOutcome.Opened -> directResult
            is DirectOpenOutcome.Fatal -> return@withContext PdfOpenResult.Error(directResult.kind)
            is DirectOpenOutcome.NeedsTempCopy -> {
                val copyResult = tryOpenViaTempCopy(uri)
                when (copyResult) {
                    is DirectOpenOutcome.Opened -> copyResult
                    is DirectOpenOutcome.Fatal -> return@withContext PdfOpenResult.Error(copyResult.kind)
                    is DirectOpenOutcome.NeedsTempCopy -> {
                        return@withContext PdfOpenResult.Error(PdfErrorKind.CORRUPT_OR_UNSUPPORTED)
                    }
                }
            }
        }

        renderMutex.withLock {
            fileDescriptor = opened.pfd
            renderer = opened.renderer
            tempCopyFile = opened.tempFile
            val count = opened.renderer.pageCount
            if (count <= 0) {
                closeInternal()
                return@withContext PdfOpenResult.Error(PdfErrorKind.CORRUPT_OR_UNSUPPORTED)
            }
            pageCount = count

            val firstAspect = runCatching {
                opened.renderer.openPage(0).use { p ->
                    val ratio = if (p.height > 0) p.width.toFloat() / p.height.toFloat() else A4_ASPECT_RATIO
                    ratio.coerceIn(0.35f, 3.0f)
                }
            }.getOrDefault(A4_ASPECT_RATIO)
            aspectRatios[0] = firstAspect

            PdfOpenResult.Success(
                documentName = displayName,
                fileSizeBytes = resolvedSize ?: opened.tempFile?.length()?.takeIf { it > 0L },
                pageCount = count,
                defaultAspectRatio = firstAspect
            )
        }
    }

    private sealed class DirectOpenOutcome {
        data class Opened(
            val pfd: ParcelFileDescriptor,
            val renderer: PdfRenderer,
            val tempFile: File?
        ) : DirectOpenOutcome()

        data object NeedsTempCopy : DirectOpenOutcome()
        data class Fatal(val kind: PdfErrorKind) : DirectOpenOutcome()
    }

    private fun tryOpenDirect(uri: Uri): DirectOpenOutcome {
        val pfd = try {
            appContext.contentResolver.openFileDescriptor(uri, "r")
        } catch (_: SecurityException) {
            return DirectOpenOutcome.Fatal(PdfErrorKind.PERMISSION_DENIED)
        } catch (_: IOException) {
            return DirectOpenOutcome.NeedsTempCopy
        } catch (_: IllegalArgumentException) {
            return DirectOpenOutcome.Fatal(PdfErrorKind.EMPTY_URI)
        } ?: return DirectOpenOutcome.NeedsTempCopy

        return try {
            DirectOpenOutcome.Opened(pfd, PdfRenderer(pfd), tempFile = null)
        } catch (_: SecurityException) {
            runCatching { pfd.close() }
            DirectOpenOutcome.Fatal(PdfErrorKind.PASSWORD_PROTECTED)
        } catch (_: IOException) {
            // Often thrown for non-seekable streams/pipes (e.g. certain mail/cloud providers).
            runCatching { pfd.close() }
            DirectOpenOutcome.NeedsTempCopy
        } catch (_: Throwable) {
            runCatching { pfd.close() }
            DirectOpenOutcome.Fatal(PdfErrorKind.CORRUPT_OR_UNSUPPORTED)
        }
    }

    private fun tryOpenViaTempCopy(uri: Uri): DirectOpenOutcome {
        val dir = File(appContext.cacheDir, TEMP_DIR_NAME).apply { mkdirs() }
        val file = File(dir, "active_${System.currentTimeMillis()}.pdf")
        try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: return DirectOpenOutcome.Fatal(PdfErrorKind.CORRUPT_OR_UNSUPPORTED)
            input.use { stream ->
                FileOutputStream(file).use { out ->
                    val buffer = ByteArray(IO_BUFFER_BYTES)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
            }
            if (!file.exists() || file.length() == 0L) {
                file.delete()
                return DirectOpenOutcome.Fatal(PdfErrorKind.CORRUPT_OR_UNSUPPORTED)
            }
        } catch (_: SecurityException) {
            file.delete()
            return DirectOpenOutcome.Fatal(PdfErrorKind.PERMISSION_DENIED)
        } catch (_: IOException) {
            file.delete()
            return DirectOpenOutcome.Fatal(PdfErrorKind.CORRUPT_OR_UNSUPPORTED)
        }

        val pfd = try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        } catch (_: IOException) {
            file.delete()
            return DirectOpenOutcome.Fatal(PdfErrorKind.CORRUPT_OR_UNSUPPORTED)
        }

        return try {
            DirectOpenOutcome.Opened(pfd, PdfRenderer(pfd), tempFile = file)
        } catch (_: SecurityException) {
            runCatching { pfd.close() }
            file.delete()
            DirectOpenOutcome.Fatal(PdfErrorKind.PASSWORD_PROTECTED)
        } catch (_: Throwable) {
            runCatching { pfd.close() }
            file.delete()
            DirectOpenOutcome.Fatal(PdfErrorKind.CORRUPT_OR_UNSUPPORTED)
        }
    }

    fun getAspectRatio(pageIndex: Int, fallback: Float = A4_ASPECT_RATIO): Float {
        return aspectRatios[pageIndex] ?: aspectRatios[0] ?: fallback
    }

    fun getCachedBasePage(pageIndex: Int, widthPx: Int): Bitmap? {
        val key = PageCacheKey(pageIndex, bucketWidth(widthPx))
        synchronized(cacheLock) {
            return pageCache.get(key)
        }
    }

    fun getCachedHiResPage(pageIndex: Int): Bitmap? {
        synchronized(cacheLock) {
            val slot = hiResSlot
            return if (slot != null && slot.index == pageIndex) slot.bitmap else null
        }
    }

    fun clearHiResPage() {
        synchronized(cacheLock) {
            hiResSlot = null
        }
    }

    suspend fun renderBasePage(pageIndex: Int, targetWidthPx: Int): Pair<Bitmap?, Float> =
        withContext(Dispatchers.IO) {
            val safeWidth = targetWidthPx.coerceIn(320, MAX_BASE_WIDTH_PX)
            val key = PageCacheKey(pageIndex, bucketWidth(safeWidth))

            synchronized(cacheLock) {
                pageCache.get(key)?.let { cached ->
                    return@withContext cached to getAspectRatio(pageIndex)
                }
            }

            renderMutex.withLock {
                synchronized(cacheLock) {
                    pageCache.get(key)?.let { cached ->
                        return@withContext cached to getAspectRatio(pageIndex)
                    }
                }

                val r = renderer ?: return@withContext null to getAspectRatio(pageIndex)
                if (pageIndex < 0 || pageIndex >= r.pageCount) {
                    return@withContext null to getAspectRatio(pageIndex)
                }

                val (bmp, ratio) = renderPageInternal(
                    r = r,
                    pageIndex = pageIndex,
                    desiredWidthPx = safeWidth,
                    maxPixels = MAX_BASE_PIXELS
                ) ?: return@withContext null to getAspectRatio(pageIndex)

                aspectRatios[pageIndex] = ratio
                synchronized(cacheLock) {
                    pageCache.put(key, bmp)
                }
                bmp to ratio
            }
        }

    /**
     * Renders a single sharper bitmap for the zoomed active page into [hiResSlot],
     * keeping peak memory tightly bounded by [MAX_ZOOM_PIXELS].
     */
    suspend fun renderHiResPage(pageIndex: Int, targetWidthPx: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            val clampedWidth = targetWidthPx.coerceIn(MAX_BASE_WIDTH_PX, MAX_ZOOM_WIDTH_PX)
            synchronized(cacheLock) {
                val existing = hiResSlot
                if (existing != null && existing.index == pageIndex && existing.widthPx >= clampedWidth - 120) {
                    return@withContext existing.bitmap
                }
            }

            renderMutex.withLock {
                val r = renderer ?: return@withContext null
                if (pageIndex < 0 || pageIndex >= r.pageCount) return@withContext null

                val (bmp, ratio) = renderPageInternal(
                    r = r,
                    pageIndex = pageIndex,
                    desiredWidthPx = clampedWidth,
                    maxPixels = MAX_ZOOM_PIXELS
                ) ?: return@withContext null

                aspectRatios[pageIndex] = ratio
                synchronized(cacheLock) {
                    hiResSlot = HiResPageSlot(pageIndex, bmp.width, bmp)
                }
                bmp
            }
        }

    private fun renderPageInternal(
        r: PdfRenderer,
        pageIndex: Int,
        desiredWidthPx: Int,
        maxPixels: Long
    ): Pair<Bitmap, Float>? {
        return try {
            r.openPage(pageIndex).use { page ->
                val rawW = max(1, page.width)
                val rawH = max(1, page.height)
                val ratio = (rawW.toFloat() / rawH.toFloat()).coerceIn(0.35f, 3.0f)

                var outW = desiredWidthPx
                var outH = (outW / ratio).roundToInt().coerceAtLeast(1)

                val pixelCount = outW.toLong() * outH.toLong()
                if (pixelCount > maxPixels) {
                    val scale = sqrt(maxPixels.toDouble() / pixelCount.toDouble())
                    outW = (outW * scale).roundToInt().coerceAtLeast(1)
                    outH = (outH * scale).roundToInt().coerceAtLeast(1)
                }

                // PdfRenderer strictly requires ARGB_8888.
                val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap to ratio
            }
        } catch (_: OutOfMemoryError) {
            trimMemory()
            null
        } catch (_: Throwable) {
            null
        }
    }

    fun trimMemory() {
        synchronized(cacheLock) {
            hiResSlot = null
            pageCache.evictAll()
        }
    }

    fun buildShareIntent(): Intent? {
        val localTemp = tempCopyFile
        val shareUri: Uri = when {
            localTemp != null && localTemp.exists() -> {
                FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    localTemp
                )
            }
            sourceUri != null -> sourceUri!!
            else -> return null
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            putExtra(Intent.EXTRA_TITLE, displayName)
            putExtra(Intent.EXTRA_SUBJECT, displayName)
            clipData = ClipData.newRawUri(displayName, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, displayName).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun printDocument(activityContext: Context): Boolean {
        val uri = sourceUri
        val temp = tempCopyFile
        if (uri == null && (temp == null || !temp.exists())) return false

        val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return false

        val jobName = displayName.ifBlank { "Dokumen.pdf" }
        val adapter = StreamingPdfPrintAdapter(
            context = appContext,
            sourceUri = uri,
            localTempFile = temp,
            fileName = jobName,
            totalPages = pageCount.coerceAtLeast(1)
        )
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        return true
    }

    suspend fun closeAsync() = withContext(Dispatchers.IO) {
        renderMutex.withLock { closeInternal() }
    }

    fun close() {
        // Drop cache references immediately without calling recycle() to avoid Compose draw crashes.
        trimMemory()
        runCatching { renderer?.close() }
        renderer = null
        runCatching { fileDescriptor?.close() }
        fileDescriptor = null
        tempCopyFile?.let { f -> runCatching { if (f.exists()) f.delete() } }
        tempCopyFile = null
        sourceUri = null
        pageCount = 0
        aspectRatios.clear()
    }

    private fun closeInternal() {
        close()
    }

    private fun bucketWidth(widthPx: Int): Int {
        // Round to nearest 64 px so minor inset adjustments hit the same cache slot.
        return ((widthPx + 32) / 64) * 64
    }

    private fun queryDocumentMeta(uri: Uri): Pair<String, Long?> {
        var name: String? = null
        var size: Long? = null
        if (uri.scheme == "content") {
            runCatching {
                appContext.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            name = cursor.getString(nameIdx)
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            size = cursor.getLong(sizeIdx).takeIf { it > 0L }
                        }
                    }
                }
            }
        }
        val finalName = name?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Dokumen.pdf"
        val normalized = if (finalName.endsWith(".pdf", ignoreCase = true)) finalName else "$finalName.pdf"
        return normalized to size
    }

    private fun cleanupStaleTempFiles() {
        runCatching {
            val dir = File(appContext.cacheDir, TEMP_DIR_NAME)
            if (!dir.exists()) return
            val cutoff = System.currentTimeMillis() - STALE_FILE_AGE_MS
            dir.listFiles()?.forEach { file ->
                if (file.lastModified() < cutoff) file.delete()
            }
        }
    }

    private class StreamingPdfPrintAdapter(
        private val context: Context,
        private val sourceUri: Uri?,
        private val localTempFile: File?,
        private val fileName: String,
        private val totalPages: Int
    ) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback?,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(fileName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(totalPages)
                .build()
            callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback?
        ) {
            if (destination == null) {
                callback?.onWriteFailed("Tujuan cetak tidak tersedia")
                return
            }
            try {
                val inputStream = when {
                    localTempFile != null && localTempFile.exists() -> FileInputStream(localTempFile)
                    sourceUri != null -> context.contentResolver.openInputStream(sourceUri)
                    else -> null
                } ?: run {
                    callback?.onWriteFailed("File PDF tidak dapat dibaca")
                    return
                }

                inputStream.use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        val buffer = ByteArray(IO_BUFFER_BYTES)
                        while (true) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback?.onWriteCancelled()
                                return
                            }
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (t: Throwable) {
                callback?.onWriteFailed(t.message ?: "Gagal mencetak dokumen")
            }
        }
    }

    companion object {
        private const val TEMP_DIR_NAME = "pdf_viewer"
        private const val IO_BUFFER_BYTES = 8 * 1024
        private const val STALE_FILE_AGE_MS = 15L * 60L * 1000L
        private const val A4_ASPECT_RATIO = 0.707f
        private const val MAX_BASE_WIDTH_PX = 1080
        private const val MAX_BASE_PIXELS = 2_000_000L // ~8 MB per page in ARGB_8888
        private const val MAX_ZOOM_WIDTH_PX = 1680
        private const val MAX_ZOOM_PIXELS = 3_200_000L // ~12.8 MB max single hi-res slot
    }
}
