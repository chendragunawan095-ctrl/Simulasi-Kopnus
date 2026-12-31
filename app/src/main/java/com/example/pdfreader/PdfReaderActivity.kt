package com.example.pdfreader

import android.content.ComponentCallbacks2
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.example.data.PreferencesRepository
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.BatikMotif
import com.example.ui.theme.KopnusposTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Standalone lightweight PDF viewer Activity launched when the user opens a PDF file
 * from external apps (WhatsApp, Email, File Manager) or from KopnusForm/Scan exports.
 *
 * Intentionally does NOT initialize AppViewModel, AO Login, TTS, ringtone, camera, or databases
 * so startup is instant and RAM usage stays minimal.
 */
class PdfReaderActivity : ComponentActivity() {

    private lateinit var engine: PdfDocumentEngine

    private var uiState by mutableStateOf<PdfViewerUiState>(PdfViewerUiState.Loading)
    private var darkMode by mutableStateOf(false)
    private var themeStyle by mutableStateOf(AppThemeStyle.CURVED_DYNAMIC)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        engine = PdfDocumentEngine(applicationContext)

        // Read theme once without keeping long-lived DataStore subscriptions alive.
        lifecycleScope.launch {
            runCatching {
                val prefs = PreferencesRepository(applicationContext)
                darkMode = prefs.darkModeFlow.first()
                themeStyle = prefs.appThemeStyleFlow.first()
            }
        }

        loadPdf(extractPdfUri(intent))

        setContent {
            KopnusposTheme(
                darkTheme = darkMode,
                themeStyle = themeStyle,
                batikMotif = BatikMotif.NONE
            ) {
                PdfReaderScreen(
                    uiState = uiState,
                    engine = engine,
                    onClose = { finish() },
                    onShare = { handleShare() },
                    onPrint = { handlePrint() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        loadPdf(extractPdfUri(intent))
    }

    private fun extractPdfUri(intent: Intent?): Uri? {
        if (intent == null) return null
        return intent.data
    }

    private fun loadPdf(uri: Uri?) {
        uiState = PdfViewerUiState.Loading
        lifecycleScope.launch {
            when (val result = engine.open(uri)) {
                is PdfOpenResult.Success -> {
                    uiState = PdfViewerUiState.Ready(
                        documentName = result.documentName,
                        fileSizeBytes = result.fileSizeBytes,
                        pageCount = result.pageCount,
                        defaultAspectRatio = result.defaultAspectRatio
                    )
                }
                is PdfOpenResult.Error -> {
                    uiState = PdfViewerUiState.Error(result.kind)
                }
            }
        }
    }

    private fun handleShare() {
        runCatching {
            val chooser = engine.buildShareIntent()
            if (chooser != null) {
                startActivity(chooser)
            } else {
                Toast.makeText(this, getString(R.string.pdf_reader_share_failed), Toast.LENGTH_SHORT).show()
            }
        }.onFailure {
            Toast.makeText(this, getString(R.string.pdf_reader_share_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun handlePrint() {
        runCatching {
            if (!engine.printDocument(this)) {
                Toast.makeText(this, getString(R.string.pdf_reader_print_failed), Toast.LENGTH_SHORT).show()
            }
        }.onFailure {
            Toast.makeText(this, getString(R.string.pdf_reader_print_failed), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
        ) {
            engine.trimMemory()
        }
    }

    override fun onDestroy() {
        engine.close()
        super.onDestroy()
    }
}
