package com.huitool.common.feature

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build

object PrintLayoutUtils {
    /**
     * Build a 4x6 inch (about 10x15 cm) print layout at 300 DPI (1800 x 1200 px).
     */
    fun generate4x6Layout(singlePhoto: Bitmap): Bitmap {
        require(!singlePhoto.isRecycled) { "Source bitmap is recycled" }
        require(singlePhoto.width > 0 && singlePhoto.height > 0) { "Source bitmap has invalid dimensions" }

        val paperWidth = 1800 // 6 inch * 300 dpi
        val paperHeight = 1200 // 4 inch * 300 dpi (landscape layout)

        val resultBitmap = Bitmap.createBitmap(paperWidth, paperHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(resultBitmap)
        
        canvas.drawColor(Color.WHITE)

        val rows = 2
        val cols = 4
        
        val marginX = 40
        val marginY = 40
        
        val cellWidth = (paperWidth - marginX * (cols + 1)) / cols
        val cellHeight = (paperHeight - marginY * (rows + 1)) / rows

        val safePhoto = ensureSoftwareBitmap(singlePhoto)
        val photoRatio = safePhoto.width.toFloat() / safePhoto.height
        val cellRatio = cellWidth.toFloat() / cellHeight

        var finalPhotoWidth = cellWidth
        var finalPhotoHeight = cellHeight

        if (photoRatio > cellRatio) {
            finalPhotoHeight = (finalPhotoWidth / photoRatio).toInt()
        } else {
            finalPhotoWidth = (finalPhotoHeight * photoRatio).toInt()
        }
        finalPhotoWidth = finalPhotoWidth.coerceAtLeast(1)
        finalPhotoHeight = finalPhotoHeight.coerceAtLeast(1)

        val scaledPhoto = Bitmap.createScaledBitmap(safePhoto, finalPhotoWidth, finalPhotoHeight, true)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cellStartX = marginX + c * (cellWidth + marginX)
                val cellStartY = marginY + r * (cellHeight + marginY)
                
                val drawX = cellStartX + (cellWidth - finalPhotoWidth) / 2f
                val drawY = cellStartY + (cellHeight - finalPhotoHeight) / 2f
                
                canvas.drawBitmap(scaledPhoto, drawX, drawY, paint)
            }
        }

        return resultBitmap
    }

    private fun ensureSoftwareBitmap(bitmap: Bitmap): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        } else {
            bitmap
        }
    }
}
