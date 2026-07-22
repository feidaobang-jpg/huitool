package com.huitool.common.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ImageSaveUtils {

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, albumName: String = "huitool", targetSizeKb: Int = 0): Boolean {
        val resolver = context.contentResolver
        val fileName = "IMG_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/$albumName")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        return try {
            val uri = resolver.insert(collection, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                if (targetSizeKb > 0) {
                    compressBitmapToTargetSize(bitmap, targetSizeKb, out)
                } else {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Compress a bitmap toward a target size (KB) using binary search.
     */
    private fun compressBitmapToTargetSize(bitmap: Bitmap, targetSizeKb: Int, outputStream: java.io.OutputStream) {
        var minQuality = 0
        var maxQuality = 100
        var bestQuality = 50
        val targetBytes = targetSizeKb * 1024L
        
        var bytes: ByteArray
        var baos: java.io.ByteArrayOutputStream
        
        for (i in 0..6) {
            val currentQuality = (minQuality + maxQuality) / 2
            baos = java.io.ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, currentQuality, baos)
            bytes = baos.toByteArray()
            
            if (bytes.size > targetBytes) {
                maxQuality = currentQuality - 1
            } else {
                minQuality = currentQuality + 1
                bestQuality = currentQuality
            }
        }
        
        bitmap.compress(Bitmap.CompressFormat.JPEG, bestQuality, outputStream)
    }
}
