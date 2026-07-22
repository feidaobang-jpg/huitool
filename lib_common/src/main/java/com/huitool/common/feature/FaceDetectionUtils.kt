package com.huitool.common.feature

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.tasks.await

object FaceDetectionUtils {
    private val detector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .build()
        FaceDetection.getClient(options)
    }

    suspend fun detectFaces(bitmap: Bitmap): List<Face> {
        val image = InputImage.fromBitmap(bitmap, 0)
        return try {
            detector.process(image).await()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * Smart centered crop based on detected face position for ID photos.
     * Falls back to a plain centered crop when no face is detected.
     */
    fun smartCrop(bitmap: Bitmap, targetWidth: Int, targetHeight: Int, faces: List<Face>): Bitmap {
        if (faces.isEmpty()) {
            return SegmentationUtils.cropToSize(bitmap, targetWidth, targetHeight)
        }

        val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() } ?: return SegmentationUtils.cropToSize(bitmap, targetWidth, targetHeight)
        val bounds = face.boundingBox

        val scale = Math.max(targetWidth.toFloat() / bitmap.width, targetHeight.toFloat() / bitmap.height)
        
        val faceCenterX = bounds.centerX()
        val faceCenterY = bounds.centerY()

        val targetRatio = targetWidth.toFloat() / targetHeight
        
        var cropWidth: Int
        var cropHeight: Int
        
        // Target roughly 50% head height in the final crop
        val faceHeight = bounds.height()
        cropHeight = (faceHeight * 2.0).toInt().coerceAtMost(bitmap.height)
        cropWidth = (cropHeight * targetRatio).toInt()

        if (cropWidth > bitmap.width) {
            cropWidth = bitmap.width
            cropHeight = (cropWidth / targetRatio).toInt()
        }
        
        cropWidth = cropWidth.coerceAtLeast(1)
        cropHeight = cropHeight.coerceAtLeast(1)

        var cropX = faceCenterX - cropWidth / 2
        var cropY = faceCenterY - (cropHeight * 0.4).toInt()

        cropX = cropX.coerceIn(0, bitmap.width - cropWidth)
        cropY = cropY.coerceIn(0, bitmap.height - cropHeight)

        val croppedBitmap = Bitmap.createBitmap(bitmap, cropX, cropY, cropWidth, cropHeight)
        
        return Bitmap.createScaledBitmap(croppedBitmap, targetWidth, targetHeight, true)
    }
}
