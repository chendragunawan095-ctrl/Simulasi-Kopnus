package com.example.scan.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.scan.scanner.DocNaming
import com.example.scan.scanner.DocumentQuad
import com.example.scan.scanner.DraftPage
import com.example.scan.scanner.PaperSize
import com.example.scan.scanner.PdfQuality
import com.example.scan.scanner.ScanFilter
import com.example.scan.scanner.SmartPdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToInt

class ScanRepository(
    private val context: Context,
    private val dao: ScannedDocumentDao,
) {
    val documents: Flow<List<ScannedDocument>> = dao.observeAll()

    fun observeDocument(id: String): Flow<ScannedDocument?> = dao.observeById(id)

    val scansDir: File
        get() = File(context.filesDir, "scans").apply { mkdirs() }

    val draftsDir: File
        get() = File(context.cacheDir, "draft_pages").apply { mkdirs() }

    fun createDraftCaptureFile(): File {
        return File(draftsDir, "page_${UUID.randomUUID()}.jpg")
    }

    suspend fun importImageUri(uri: android.net.Uri): File = withContext(Dispatchers.IO) {
        val target = createDraftCaptureFile()
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        } ?: error("Tidak dapat membuka gambar yang dipilih.")
        target
    }

    suspend fun saveDocumentFromDrafts(
        title: String,
        folderName: String,
        docType: String,
        pages: List<DraftPage>,
        paperSize: PaperSize,
        quality: PdfQuality,
        saveCopyToDownloads: Boolean = true,
    ): ScannedDocument = withContext(Dispatchers.IO) {
        val docId = UUID.randomUUID().toString()
        val cleanFolder = folderName.trim()
        val cleanType = docType.trim().lowercase()
        val safeTitle = title.trim().ifEmpty {
            DocNaming.composeDocumentTitle(cleanFolder, cleanType)
        }
        val slugTitle = DocNaming.sanitizeSlug(safeTitle).ifEmpty { docId.take(8) }
        val internalFolder = if (cleanFolder.isNotEmpty()) {
            File(scansDir, DocNaming.sanitizeFolderName(cleanFolder)).apply { mkdirs() }
        } else {
            scansDir
        }
        val pdfFile = File(internalFolder, "${slugTitle}_${docId.take(6)}.pdf")
        val thumbFile = File(scansDir, "${docId}_thumb.jpg")

        val generated = SmartPdfGenerator.generatePdf(
            pages = pages,
            paperSize = paperSize,
            quality = quality,
            outputPdfFile = pdfFile,
            thumbnailOutFile = thumbFile,
        )

        var exportedDevicePath = ""
        if (saveCopyToDownloads) {
            exportedDevicePath = exportPdfToDownloadsFolder(
                srcFile = pdfFile,
                folderName = cleanFolder,
                fileBaseName = slugTitle,
            ).getOrDefault("")
        }

        val dominantFilter = pages.firstOrNull()?.filter?.id ?: "auto"
        val doc = ScannedDocument(
            id = docId,
            title = safeTitle,
            pdfPath = pdfFile.absolutePath,
            thumbnailPath = thumbFile.absolutePath,
            pageCount = generated.pageCount,
            pdfSizeBytes = generated.pdfSizeBytes,
            rawSizeBytes = generated.rawTotalBytes,
            paperSizeId = paperSize.id,
            qualityId = quality.id,
            filterId = dominantFilter,
            createdAt = System.currentTimeMillis(),
            folderName = cleanFolder,
            docType = cleanType,
            devicePath = exportedDevicePath,
        )
        dao.upsert(doc)

        // Clean up temporary draft captures
        pages.forEach { page ->
            runCatching {
                val f = File(page.originalPath)
                if (f.exists() && f.absolutePath.startsWith(draftsDir.absolutePath)) {
                    f.delete()
                }
            }
        }
        doc
    }

    suspend fun renameDocument(id: String, newTitle: String) = withContext(Dispatchers.IO) {
        val cleaned = newTitle.trim()
        if (cleaned.isNotEmpty()) {
            dao.rename(id, cleaned)
        }
    }

    suspend fun moveDocumentToFolder(id: String, newFolder: String) = withContext(Dispatchers.IO) {
        dao.moveToFolder(id, newFolder.trim())
    }

    suspend fun deleteDocument(doc: ScannedDocument) = withContext(Dispatchers.IO) {
        dao.deleteById(doc.id)
        runCatching { File(doc.pdfPath).delete() }
        runCatching { File(doc.thumbnailPath).delete() }
        if (doc.devicePath.isNotBlank()) {
            deleteFromDownloadsByDevicePath(doc.devicePath)
        }
    }

    /**
     * Checks all saved documents against internal storage and the exported phone copy
     * (Download/KopnusScan/...). If a PDF was deleted from the phone, removes its record
     * and internal cache copies from the app so the archive stays in sync.
     */
    suspend fun syncDeletedDeviceFiles(): Int = withContext(Dispatchers.IO) {
        val docs = dao.getAllOnce()
        var removedCount = 0
        for (doc in docs) {
            val internalMissing = !File(doc.pdfPath).exists()
            val phoneCopyMissing = doc.devicePath.isNotBlank() && !doesDeviceCopyExist(doc.devicePath)
            if (internalMissing || phoneCopyMissing) {
                dao.deleteById(doc.id)
                runCatching { File(doc.pdfPath).delete() }
                runCatching { File(doc.thumbnailPath).delete() }
                removedCount++
            }
        }
        removedCount
    }

    private fun doesDeviceCopyExist(devicePath: String): Boolean {
        val normalized = devicePath.trim().replace('\\', '/')
        val lastSlash = normalized.lastIndexOf('/')
        if (lastSlash <= 0 || lastSlash >= normalized.length - 1) return true
        val dirNoSlash = normalized.substring(0, lastSlash)
        val fileName = normalized.substring(lastSlash + 1)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val resolver = context.contentResolver
                val projection = arrayOf(MediaStore.Downloads._ID)
                val selection = "(${MediaStore.Downloads.RELATIVE_PATH} = ? OR ${MediaStore.Downloads.RELATIVE_PATH} = ?) AND ${MediaStore.Downloads.DISPLAY_NAME} = ?"
                val args = arrayOf(dirNoSlash, "$dirNoSlash/", fileName)
                resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    args,
                    null,
                )?.use { cursor ->
                    cursor.moveToFirst()
                } ?: true
            }.getOrDefault(true)
        } else {
            @Suppress("DEPRECATION")
            val downloadsRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val prefix = "${Environment.DIRECTORY_DOWNLOADS}/"
            val relUnderDownloads = if (normalized.startsWith(prefix)) {
                normalized.removePrefix(prefix)
            } else {
                normalized
            }
            File(downloadsRoot, relUnderDownloads).exists()
        }
    }

    private fun deleteFromDownloadsByDevicePath(devicePath: String) {
        val normalized = devicePath.trim().replace('\\', '/')
        val lastSlash = normalized.lastIndexOf('/')
        if (lastSlash <= 0 || lastSlash >= normalized.length - 1) return
        val dirNoSlash = normalized.substring(0, lastSlash)
        val fileName = normalized.substring(lastSlash + 1)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val selection = "(${MediaStore.Downloads.RELATIVE_PATH} = ? OR ${MediaStore.Downloads.RELATIVE_PATH} = ?) AND ${MediaStore.Downloads.DISPLAY_NAME} = ?"
                val args = arrayOf(dirNoSlash, "$dirNoSlash/", fileName)
                resolver.delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI, selection, args)
            } else {
                @Suppress("DEPRECATION")
                val downloadsRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val prefix = "${Environment.DIRECTORY_DOWNLOADS}/"
                val relUnderDownloads = if (normalized.startsWith(prefix)) {
                    normalized.removePrefix(prefix)
                } else {
                    normalized
                }
                File(downloadsRoot, relUnderDownloads).delete()
            }
        }
    }

    suspend fun markDocumentsSentToWa(ids: List<String>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        dao.markSentToWa(ids, System.currentTimeMillis())
    }

    suspend fun saveMergedIdCardPdf(
        frontFile: File?,
        backFile: File?,
        folderName: String,
        cardType: String,
        filter: ScanFilter,
        quality: PdfQuality,
        saveCopyToDownloads: Boolean = true,
    ): ScannedDocument = withContext(Dispatchers.IO) {
        val docId = UUID.randomUUID().toString()
        val cleanFolder = folderName.trim()
        val cleanType = cardType.trim().lowercase().ifEmpty { "ktp" }
        val safeTitle = DocNaming.composeDocumentTitle(cleanFolder, cleanType)
        val slugTitle = DocNaming.sanitizeSlug(safeTitle).ifEmpty { docId.take(8) }
        val internalFolder = if (cleanFolder.isNotEmpty()) {
            File(scansDir, DocNaming.sanitizeFolderName(cleanFolder)).apply { mkdirs() }
        } else {
            scansDir
        }
        val pdfFile = File(internalFolder, "${slugTitle}_${docId.take(6)}.pdf")
        val thumbFile = File(scansDir, "${docId}_thumb.jpg")

        val generated = SmartPdfGenerator.generateMergedIdCardPdf(
            frontFile = frontFile,
            backFile = backFile,
            filter = filter,
            quality = quality,
            outputPdfFile = pdfFile,
            thumbnailOutFile = thumbFile,
        )

        var exportedDevicePath = ""
        if (saveCopyToDownloads) {
            exportedDevicePath = exportPdfToDownloadsFolder(
                srcFile = pdfFile,
                folderName = cleanFolder,
                fileBaseName = slugTitle,
            ).getOrDefault("")
        }

        val doc = ScannedDocument(
            id = docId,
            title = safeTitle,
            pdfPath = pdfFile.absolutePath,
            thumbnailPath = thumbFile.absolutePath,
            pageCount = generated.pageCount,
            pdfSizeBytes = generated.pdfSizeBytes,
            rawSizeBytes = generated.rawTotalBytes,
            paperSizeId = PaperSize.A4.id,
            qualityId = quality.id,
            filterId = filter.id,
            createdAt = System.currentTimeMillis(),
            folderName = cleanFolder,
            docType = cleanType,
            devicePath = exportedDevicePath,
        )
        dao.upsert(doc)

        // Clean up temporary card captures inside draftsDir
        listOfNotNull(frontFile, backFile).forEach { f ->
            runCatching {
                if (f.exists() && f.absolutePath.startsWith(draftsDir.absolutePath)) {
                    f.delete()
                }
            }
        }
        doc
    }

    /**
     * Renders every page of an existing PDF into temporary draft JPGs inside [draftsDir]
     * so the user can reorder, rotate, delete, or append new pages before regenerating the PDF.
     */
    suspend fun extractPdfPagesToDrafts(doc: ScannedDocument): List<DraftPage> = withContext(Dispatchers.IO) {
        val pdfFile = File(doc.pdfPath)
        if (!pdfFile.exists()) error("File PDF tidak ditemukan.")
        val result = mutableListOf<DraftPage>()
        val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val targetW = 1650
                        val ratio = targetW.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                        val targetH = (page.height * ratio).roundToInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val outFile = createDraftCaptureFile()
                        FileOutputStream(outFile).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                        }
                        bmp.recycle()

                        result.add(
                            DraftPage(
                                id = UUID.randomUUID().toString(),
                                originalPath = outFile.absolutePath,
                                quad = DocumentQuad.fullFrame(inset = 0f),
                                rotationDegrees = 0,
                                filter = ScanFilter.ORIGINAL,
                                brightness = 0f,
                                contrast = 1.0f,
                                rawSizeBytes = outFile.length(),
                                hasAutoDetectedQuad = false,
                            ),
                        )
                    }
                }
            }
        }
        result
    }

    /**
     * Regenerates an existing PDF from the edited draft pages, preserving its metadata
     * (id, title, folder, docType, createdAt, WA sent history).
     */
    suspend fun replaceDocumentPages(
        doc: ScannedDocument,
        pages: List<DraftPage>,
        paperSize: PaperSize,
        quality: PdfQuality,
        saveCopyToDownloads: Boolean = true,
    ): ScannedDocument = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "Minimal harus ada 1 halaman dalam PDF." }
        val targetPdf = File(doc.pdfPath)
        targetPdf.parentFile?.mkdirs()
        val tempPdf = File(targetPdf.parentFile, "${targetPdf.nameWithoutExtension}_tmp_${UUID.randomUUID().toString().take(6)}.pdf")
        val targetThumb = File(doc.thumbnailPath)
        val newThumb = File(scansDir, "${doc.id}_thumb_${System.currentTimeMillis()}.jpg")

        val generated = SmartPdfGenerator.generatePdf(
            pages = pages,
            paperSize = paperSize,
            quality = quality,
            outputPdfFile = tempPdf,
            thumbnailOutFile = newThumb,
        )

        // Atomically replace target PDF once generation succeeds
        if (targetPdf.exists()) targetPdf.delete()
        if (!tempPdf.renameTo(targetPdf)) {
            tempPdf.copyTo(targetPdf, overwrite = true)
            tempPdf.delete()
        }
        // Delete previous thumbnail so storage stays tidy and Coil refreshes from new path
        if (targetThumb.exists() && targetThumb.absolutePath != newThumb.absolutePath) {
            runCatching { targetThumb.delete() }
        }

        var updatedDevicePath = doc.devicePath
        if (saveCopyToDownloads) {
            val slugTitle = DocNaming.sanitizeSlug(doc.title).ifEmpty { "scan" }
            exportPdfToDownloadsFolder(
                srcFile = targetPdf,
                folderName = doc.folderName,
                fileBaseName = slugTitle,
            ).onSuccess { savedPath ->
                updatedDevicePath = savedPath
            }
        }

        val updatedDoc = doc.copy(
            thumbnailPath = newThumb.absolutePath,
            pageCount = generated.pageCount,
            pdfSizeBytes = generated.pdfSizeBytes,
            rawSizeBytes = generated.rawTotalBytes,
            devicePath = updatedDevicePath,
        )
        dao.upsert(updatedDoc)

        // Clean up temporary draft files
        pages.forEach { page ->
            runCatching {
                val f = File(page.originalPath)
                if (f.exists() && f.absolutePath.startsWith(draftsDir.absolutePath)) {
                    f.delete()
                }
            }
        }
        updatedDoc
    }

    fun buildShareIntent(doc: ScannedDocument): Intent? {
        val file = File(doc.pdfPath)
        if (!file.exists()) return null
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val shareName = "${DocNaming.sanitizeSlug(doc.title).ifEmpty { "scan" }}.pdf"
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, shareName)
            putExtra(Intent.EXTRA_TITLE, shareName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildMultiShareIntent(docs: List<ScannedDocument>): Intent? {
        if (docs.isEmpty()) return null
        if (docs.size == 1) return buildShareIntent(docs.first())
        val authority = "${context.packageName}.fileprovider"
        val uris = ArrayList<android.net.Uri>()
        docs.forEach { doc ->
            val f = File(doc.pdfPath)
            if (f.exists()) uris.add(FileProvider.getUriForFile(context, authority, f))
        }
        if (uris.isEmpty()) return null
        return Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "application/pdf"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_TEXT, "Hasil scan (${uris.size} PDF)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Builds a direct WhatsApp / WhatsApp Business share intent targeting the Admin's JID
     * with one or ALL PDFs pre-attached so the operator only needs to press Send once in WA.
     * Falls back cleanly to a generic chooser if WhatsApp is not installed.
     */
    fun buildWhatsAppAdminShareIntent(
        docs: List<ScannedDocument>,
        adminPhoneNormalized: String,
        folderLabel: String = "",
    ): Intent? {
        val authority = "${context.packageName}.fileprovider"
        val uris = ArrayList<android.net.Uri>()
        docs.forEach { doc ->
            val f = File(doc.pdfPath)
            if (f.exists()) {
                uris.add(FileProvider.getUriForFile(context, authority, f))
            }
        }
        if (uris.isEmpty()) return null

        val caption = when {
            folderLabel.isNotBlank() && docs.size > 1 ->
                "Berkas scan $folderLabel (${docs.size} PDF)"
            docs.size == 1 ->
                "Berkas scan ${docs.first().title}.pdf"
            else ->
                "Hasil scan (${docs.size} PDF)"
        }

        val baseIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "application/pdf"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val pm = context.packageManager
        val waPackage = listOf("com.whatsapp.w4b", "com.whatsapp").firstOrNull { pkg ->
            val installed = runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
            if (!installed) {
                false
            } else {
                baseIntent.setPackage(pkg)
                baseIntent.resolveActivity(pm) != null
            }
        }
        baseIntent.setPackage(null)

        if (waPackage != null) {
            baseIntent.setPackage(waPackage)
            if (adminPhoneNormalized.isNotBlank()) {
                baseIntent.putExtra("jid", "$adminPhoneNormalized@s.whatsapp.net")
            }
            return baseIntent
        }

        // Fallback to standard share sheet when WhatsApp is not installed
        return Intent.createChooser(baseIntent, "Kirim $caption")
    }

    /**
     * Exports the PDF into the device's public Downloads/KopnusScan/<FolderName>/<Title>.pdf
     * using MediaStore (zero storage permission needed on Android 10+).
     */
    suspend fun saveToDownloads(doc: ScannedDocument): Result<String> = withContext(Dispatchers.IO) {
        val srcFile = File(doc.pdfPath)
        if (!srcFile.exists()) return@withContext Result.failure(IllegalStateException("File PDF tidak ditemukan."))
        val slugTitle = DocNaming.sanitizeSlug(doc.title).ifEmpty { "scan" }
        val res = exportPdfToDownloadsFolder(
            srcFile = srcFile,
            folderName = doc.folderName,
            fileBaseName = slugTitle,
        )
        res.onSuccess { savedPath ->
            if (doc.devicePath != savedPath) {
                dao.upsert(doc.copy(devicePath = savedPath))
            }
        }
        res
    }

    private fun exportPdfToDownloadsFolder(
        srcFile: File,
        folderName: String,
        fileBaseName: String,
    ): Result<String> = runCatching {
        val cleanFolder = DocNaming.sanitizeFolderName(folderName)
        val relativeDir = if (cleanFolder.isNotEmpty()) {
            "${Environment.DIRECTORY_DOWNLOADS}/KopnusScan/$cleanFolder"
        } else {
            "${Environment.DIRECTORY_DOWNLOADS}/KopnusScan"
        }
        val cleanBase = fileBaseName.ifEmpty { "scan" }
        val displayName = "$cleanBase.pdf"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, relativeDir)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Gagal membuat file di folder $relativeDir.")
            resolver.openOutputStream(itemUri)?.use { out ->
                FileInputStream(srcFile).use { input -> input.copyTo(out) }
            } ?: error("Gagal menulis PDF.")

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(itemUri, values, null, null)

            // Read back actual DISPLAY_NAME in case Android added (1) for duplicates
            val actualName = resolver.query(
                itemUri,
                arrayOf(MediaStore.Downloads.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else displayName
            } ?: displayName
            "$relativeDir/$actualName"
        } else {
            @Suppress("DEPRECATION")
            val baseDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                if (cleanFolder.isNotEmpty()) "KopnusScan/$cleanFolder" else "KopnusScan",
            ).apply { mkdirs() }
            var dest = File(baseDir, displayName)
            var counter = 2
            while (dest.exists()) {
                dest = File(baseDir, "${cleanBase}-$counter.pdf")
                counter++
            }
            srcFile.copyTo(dest, overwrite = false)
            "$relativeDir/${dest.name}"
        }
    }
}
