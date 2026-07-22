package com.huitool.picdoc.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huitool.common.feature.PdfUtils
import com.huitool.common.util.ImagePickerUtils
import com.huitool.picdoc.AnalyticsManager
import com.huitool.picdoc.R
import com.huitool.picdoc.model.ToolIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PdfUiState(
    val pdfBitmaps: List<Bitmap> = emptyList(),
    val isPdfProcessing: Boolean = false,
    val isExtractingPdf: Boolean = false,
    val tempCameraUri: Uri? = null
)

class PdfViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PdfUiState())
    val uiState: StateFlow<PdfUiState> = _uiState.asStateFlow()

    fun addBitmap(bitmap: Bitmap) {
        _uiState.update { it.copy(pdfBitmaps = it.pdfBitmaps + bitmap) }
    }

    fun addBitmaps(bitmaps: List<Bitmap>) {
        _uiState.update { it.copy(pdfBitmaps = it.pdfBitmaps + bitmaps) }
    }

    fun clearBitmaps() {
        AnalyticsManager.logUserAction(ToolIds.PDF, "clear_list")
        _uiState.update { it.copy(pdfBitmaps = emptyList()) }
    }

    fun removeBitmapAt(index: Int) {
        AnalyticsManager.logUserAction(ToolIds.PDF, "remove_pdf_image", index.toString())
        _uiState.update { state ->
            if (index in state.pdfBitmaps.indices) {
                state.copy(pdfBitmaps = state.pdfBitmaps.toMutableList().apply { removeAt(index) })
            } else state
        }
    }

    fun moveBitmapUp(index: Int) {
        if (index <= 0) return
        _uiState.update { state ->
            val list = state.pdfBitmaps.toMutableList()
            val item = list.removeAt(index)
            list.add(index - 1, item)
            state.copy(pdfBitmaps = list)
        }
    }

    fun moveBitmapDown(index: Int) {
        _uiState.update { state ->
            if (index >= state.pdfBitmaps.lastIndex) return@update state
            val list = state.pdfBitmaps.toMutableList()
            val item = list.removeAt(index)
            list.add(index + 1, item)
            state.copy(pdfBitmaps = list)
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
            ImagePickerUtils.loadBitmapFromUri(context, uri)?.let { addBitmap(it) }
        }
    }

    fun generatePdf(context: Context) {
        val bitmaps = _uiState.value.pdfBitmaps
        if (bitmaps.isEmpty()) return

        _uiState.update { it.copy(isPdfProcessing = true) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val file = createOutputFile("PDF", "pdf")
                PdfUtils.imagesToPdf(bitmaps, FileOutputStream(file))
                scanPdfFile(context, file)
                launch(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.pdf_generate_success), Toast.LENGTH_LONG).show()
                    shareFile(context, file, "application/pdf")
                    AnalyticsManager.logUserAction(ToolIds.PDF, "generate_pdf_success")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.pdf_generate_fail), Toast.LENGTH_SHORT).show()
                }
            } finally {
                _uiState.update { it.copy(isPdfProcessing = false) }
            }
        }
    }

    fun extractPdfToImages(context: Context, pdfUri: Uri) {
        _uiState.update { it.copy(isExtractingPdf = true) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bitmaps = PdfUtils.pdfToImages(context, pdfUri)
                if (bitmaps.isNotEmpty()) {
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "Images_${timestamp()}"
                    )
                    if (!dir.exists()) dir.mkdirs()
                    val savedFilePaths = mutableListOf<String>()
                    bitmaps.forEachIndexed { index, bitmap ->
                        val file = File(dir, "page_${index + 1}.jpg")
                        FileOutputStream(file).use { fos ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos)
                        }
                        savedFilePaths.add(file.absolutePath)
                    }
                    if (savedFilePaths.isNotEmpty()) {
                        MediaScannerConnection.scanFile(
                            context,
                            savedFilePaths.toTypedArray(),
                            arrayOf("image/jpeg"),
                            null
                        )
                    }
                }
                launch(Dispatchers.Main) {
                    if (bitmaps.isNotEmpty()) {
                        addBitmaps(bitmaps)
                        Toast.makeText(context, context.getString(R.string.save_images_success), Toast.LENGTH_LONG).show()
                        AnalyticsManager.logUserAction(ToolIds.PDF, "pdf_to_images_success", bitmaps.size.toString())
                    } else {
                        Toast.makeText(context, context.getString(R.string.extract_fail), Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.extract_fail), Toast.LENGTH_SHORT).show()
                }
            } finally {
                _uiState.update { it.copy(isExtractingPdf = false) }
            }
        }
    }

    fun sharePdfImages(context: Context) {
        val bitmaps = _uiState.value.pdfBitmaps
        if (bitmaps.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val uris = ArrayList<Uri>()
                val cacheDir = File(context.cacheDir, "shared_images")
                if (!cacheDir.exists()) cacheDir.mkdirs()
                bitmaps.forEachIndexed { index, bitmap ->
                    val file = File(cacheDir, "share_image_${System.currentTimeMillis()}_$index.jpg")
                    FileOutputStream(file).use { fos ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos)
                    }
                    uris.add(
                        androidx.core.content.FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                    )
                }
                launch(Dispatchers.Main) {
                    val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                        type = "image/jpeg"
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_images)))
                    AnalyticsManager.logUserAction(ToolIds.PDF, "share_pdf_images")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.share_fail), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun createOutputFile(prefix: String, extension: String): File {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return File(downloadsDir, "${prefix}_${timestamp()}.$extension")
    }

    private fun timestamp(): String {
        return SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
    }

    private fun scanPdfFile(context: Context, file: File) {
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("application/pdf"), null)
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
