package com.huitool.picdoc.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huitool.common.feature.OcrResult
import com.huitool.common.feature.OcrUtils
import com.huitool.common.util.ImagePickerUtils
import com.huitool.picdoc.AnalyticsManager
import com.huitool.picdoc.R
import com.huitool.picdoc.model.ToolIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class OcrUiState(
    val imageBitmap: Bitmap? = null,
    val imageUri: Uri? = null,
    val isOcrProcessing: Boolean = false,
    val ocrResult: OcrResult? = null,
    val ocrErrorMessage: String? = null,
    val tempCameraUri: Uri? = null
)

class OcrViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(OcrUiState())
    val uiState: StateFlow<OcrUiState> = _uiState.asStateFlow()

    private var ocrJob: Job? = null

    fun loadImageFromUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val bitmap = ImagePickerUtils.loadBitmapFromUri(context, uri)
            launch(Dispatchers.Main) {
                if (bitmap != null) {
                    _uiState.update {
                        it.copy(
                            imageBitmap = bitmap,
                            imageUri = uri,
                            ocrResult = null,
                            ocrErrorMessage = null
                        )
                    }
                    runOcr(context.applicationContext, uri)
                } else {
                    Toast.makeText(context, context.getString(R.string.image_load_fail), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun prepareCameraUri(context: Context): Uri {
        val file = File(context.cacheDir, "temp_camera_${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        _uiState.update { it.copy(tempCameraUri = uri) }
        return uri
    }

    fun handleCameraResult(context: Context, success: Boolean) {
        val uri = _uiState.value.tempCameraUri
        if (success && uri != null) {
            loadImageFromUri(context, uri)
        }
    }

    private fun runOcr(context: Context, uri: Uri) {
        ocrJob?.cancel()
        _uiState.update { it.copy(isOcrProcessing = true, ocrResult = null, ocrErrorMessage = null) }
        ocrJob = viewModelScope.launch(Dispatchers.IO) {
            val result = OcrUtils.recognizeText(context, uri)
            val error = when {
                result.text.startsWith("Recognition failed") -> result.text
                result.text.isBlank() -> null
                else -> null
            }
            _uiState.update {
                it.copy(
                    isOcrProcessing = false,
                    ocrResult = result,
                    ocrErrorMessage = error
                )
            }
            if (error == null && result.text.isNotBlank()) {
                AnalyticsManager.logUserAction(
                    ToolIds.OCR,
                    "ocr_complete",
                    "chars_${result.charCount}"
                )
            }
        }
    }

    fun copyAll(context: Context) {
        val text = _uiState.value.ocrResult?.text
        if (text.isNullOrBlank()) {
            Toast.makeText(context, context.getString(R.string.no_exportable_text), Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("OCR Text", text))
        Toast.makeText(context, context.getString(R.string.copied_to_clipboard), Toast.LENGTH_SHORT).show()
        AnalyticsManager.logUserAction(ToolIds.OCR, "copy_all")
    }

    fun exportOcrText(context: Context, format: String) {
        val result = _uiState.value.ocrResult
        val text = result?.text
        if (text.isNullOrBlank()) {
            Toast.makeText(context, context.getString(R.string.no_exportable_text), Toast.LENGTH_SHORT).show()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val path = when (format) {
                "TXT" -> OcrUtils.saveAsTxt(context, text)
                "CSV" -> OcrUtils.saveAsCsv(context, text)
                "DOC" -> OcrUtils.saveAsWordDoc(context, text)
                "DOCX" -> com.huitool.common.feature.DocxUtils.saveTextAsDocx(context, text, "OCR")
                else -> null
            }
            launch(Dispatchers.Main) {
                if (path != null) {
                    Toast.makeText(context, context.getString(R.string.save_file_success), Toast.LENGTH_LONG).show()
                    shareFile(context, File(path), mimeForFormat(format))
                    AnalyticsManager.logExport(format)
                    AnalyticsManager.logUserAction(ToolIds.OCR, "ocr_export", format)
                } else {
                    Toast.makeText(context, context.getString(R.string.export_fail), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun mimeForFormat(format: String): String = when (format) {
        "TXT" -> "text/plain"
        "CSV" -> "text/csv"
        "DOC" -> "application/msword"
        "DOCX" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        else -> "*/*"
    }

    private fun shareFile(context: Context, file: File, mimeType: String) {
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_file)))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(R.string.share_fail), Toast.LENGTH_SHORT).show()
        }
    }
}
