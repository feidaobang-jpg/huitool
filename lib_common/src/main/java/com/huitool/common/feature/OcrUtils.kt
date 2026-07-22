package com.huitool.common.feature

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class OcrResult(
    val text: String,
    val rawText: String = text,
    val charCount: Int,
    val lineCount: Int,
    val blockCount: Int
) {
    companion object {
        fun fromRaw(rawText: String): OcrResult {
            return OcrResult(
                text = rawText,
                rawText = rawText,
                charCount = rawText.length,
                lineCount = rawText.lines().size,
                blockCount = rawText.lines().count { it.isNotBlank() }
            )
        }
    }
}

object OcrUtils {

    private fun getDownloadsDir(): File {
        return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    }

    private fun getFormattedTime(): String {
        return SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
    }

    private fun scanFile(context: Context, path: String, mimeType: String) {
        MediaScannerConnection.scanFile(context, arrayOf(path), arrayOf(mimeType), null)
    }

    suspend fun recognizeText(context: Context, uri: Uri): OcrResult {
        return try {
            val image = InputImage.fromFilePath(context, uri)
            recognizeInputImage(image)
        } catch (e: Exception) {
            e.printStackTrace()
            recognitionFailed(e)
        }
    }

    suspend fun recognizeText(bitmap: Bitmap): OcrResult {
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizeInputImage(image)
        } catch (e: Exception) {
            e.printStackTrace()
            recognitionFailed(e)
        }
    }

    private suspend fun recognizeInputImage(image: InputImage): OcrResult {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val mlResult: Text = recognizer.process(image).await()
        val rawText = mlResult.text
        return OcrResult.fromRaw(rawText).copy(
            charCount = rawText.length,
            lineCount = rawText.lines().size,
            blockCount = mlResult.textBlocks.size
        )
    }

    private fun recognitionFailed(e: Exception): OcrResult {
        return OcrResult(
            text = "Recognition failed: ${e.message}",
            rawText = "",
            charCount = 0,
            lineCount = 0,
            blockCount = 0
        )
    }

    fun saveAsTxt(context: Context, text: String): String? {
        return try {
            val file = File(getDownloadsDir(), "OCR_${getFormattedTime()}.txt")
            file.writeText(text)
            scanFile(context, file.absolutePath, "text/plain")
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun saveAsCsv(context: Context, text: String): String? {
        return try {
            val lines = if (text.contains("\t")) {
                text.lines()
            } else {
                text.split("\n")
            }
            val csvContent = StringBuilder()
            csvContent.append("\uFEFF")

            for (line in lines) {
                if (line.contains("\t")) {
                    line.split("\t").forEachIndexed { index, cell ->
                        if (index > 0) csvContent.append(",")
                        csvContent.append("\"").append(cell.replace("\"", "\"\"")).append("\"")
                    }
                    csvContent.append("\n")
                } else {
                    val escaped = line.replace("\"", "\"\"")
                    csvContent.append("\"").append(escaped).append("\"\n")
                }
            }

            val file = File(getDownloadsDir(), "OCR_${getFormattedTime()}.csv")
            file.writeText(csvContent.toString(), Charsets.UTF_8)
            scanFile(context, file.absolutePath, "text/csv")
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun saveAsWordDoc(context: Context, text: String): String? {
        return try {
            val htmlContent = """
                <html xmlns:o='urn:schemas-microsoft-com:office:office' xmlns:w='urn:schemas-microsoft-com:office:word' xmlns='http://www.w3.org/TR/REC-html40'>
                <head><meta charset="utf-8"><title>Export</title></head>
                <body>
                <p>${text.replace("\n", "<br>")}</p>
                </body>
                </html>
            """.trimIndent()

            val file = File(getDownloadsDir(), "OCR_${getFormattedTime()}.doc")
            file.writeText(htmlContent, Charsets.UTF_8)
            scanFile(context, file.absolutePath, "application/msword")
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
