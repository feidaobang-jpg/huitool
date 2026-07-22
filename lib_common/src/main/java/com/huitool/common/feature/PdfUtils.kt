package com.huitool.common.feature

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object PdfUtils {

    fun imagesToPdf(bitmaps: List<Bitmap>, outputStream: java.io.OutputStream) {
        if (bitmaps.isEmpty()) return
        
        val pdfDocument = PdfDocument()
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)

        try {
            bitmaps.forEachIndexed { index, bitmap ->
                val isLandscape = bitmap.width > bitmap.height
                val A4_WIDTH_PTS = if (isLandscape) 842f else 595f // 72 DPI sizing
                val A4_HEIGHT_PTS = if (isLandscape) 595f else 842f
                
                val scale = Math.min(A4_WIDTH_PTS / bitmap.width, A4_HEIGHT_PTS / bitmap.height)
                
                // Allow up to actual A4 size max, but don't upscale small images just yet to save space, 
                // actually it's fine to upscale them into standard document size.
                val finalWidth = (bitmap.width * scale).toInt()
                val finalHeight = (bitmap.height * scale).toInt()
                
                // create strictly positive dimensions
                val w = Math.max(1, finalWidth)
                val h = Math.max(1, finalHeight)

                val pageInfo = PdfDocument.PageInfo.Builder(w, h, index + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas
                
                canvas.drawColor(Color.WHITE)
                
                val destRect = Rect(0, 0, w, h)
                
                var safeBitmap = bitmap
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
                    safeBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
                }
                
                try {
                    canvas.drawBitmap(safeBitmap, null, destRect, paint)
                } finally {
                    pdfDocument.finishPage(page)
                    if (safeBitmap != bitmap) {
                        safeBitmap.recycle()
                    }
                }
            }

            pdfDocument.writeTo(outputStream)
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        } finally {
            try {
                outputStream.close()
            } catch (e: Exception) { e.printStackTrace() }
            pdfDocument.close()
        }
    }

    /**
     * Render PDF pages to a list of Bitmaps.
     * Uses native PdfRenderer.
     */
    fun pdfToImages(context: Context, pdfUri: Uri): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        var fileDescriptor: ParcelFileDescriptor? = null
        var pdfRenderer: PdfRenderer? = null
        
        try {
            fileDescriptor = context.contentResolver.openFileDescriptor(pdfUri, "r")
            if (fileDescriptor != null) {
                pdfRenderer = PdfRenderer(fileDescriptor)
                
                for (i in 0 until pdfRenderer.pageCount) {
                    val page = pdfRenderer.openPage(i)
                    
                    // Create bitmap with page dimensions
                    // You might want to scale this down if memory is an issue
                    val width = page.width
                    val height = page.height
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    
                    // Render page to bitmap
                    // clear background clearly
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    canvas.drawBitmap(bitmap, 0f, 0f, null)

                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmaps.add(bitmap)
                    
                    page.close()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                pdfRenderer?.close()
                fileDescriptor?.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
        
        return bitmaps
    }

    private fun createPdfFile(context: Context, fileName: String): File {
        // Saving to app-specific cache dir for temporary storage
        // In a real app, you might want to save to Documents via MediaStore or SAF
        val dir = File(context.cacheDir, "pdfs")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, if (fileName.endsWith(".pdf")) fileName else "$fileName.pdf")
    }
}
