package com.huitool.common.feature
 
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.Build
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.tasks.await
import java.nio.ByteBuffer
 
object SegmentationUtils {
    const val SIZE_1_INCH = "size_1_inch"
    const val SIZE_2_INCH = "size_2_inch"
    const val SIZE_SMALL_1_INCH = "size_small_1_inch"
    const val SIZE_LARGE_1_INCH = "size_large_1_inch"
    const val SIZE_SMALL_2_INCH = "size_small_2_inch"
    const val SIZE_LARGE_2_INCH = "size_large_2_inch"
    const val SIZE_US_VISA_PASSPORT = "size_us_visa_passport"
    const val SIZE_JAPAN_VISA = "size_japan_visa"
    const val SIZE_SCHENGEN_VISA = "size_schengen_visa"
    const val SIZE_CHINA_ID_CARD = "size_china_id_card"
    const val SIZE_CUSTOM = "size_custom"
 
    private val client: Any? by lazy {
        try {
            val optionsBuilderClass = Class.forName("com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions\$Builder")
            val optionsClass = Class.forName("com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions")
            val segmentationClass = Class.forName("com.google.mlkit.vision.segmentation.Segmentation")
 
            val builder = optionsBuilderClass.getDeclaredConstructor().newInstance()
            val singleImageModeField = optionsClass.getField("SINGLE_IMAGE_MODE")
            val singleImageMode = singleImageModeField.get(null)
            optionsBuilderClass.getMethod("setDetectorMode", Int::class.javaPrimitiveType).invoke(builder, singleImageMode)
            val options = optionsBuilderClass.getMethod("build").invoke(builder)
 
            segmentationClass.getMethod("getClient", optionsClass).invoke(null, options)
        } catch (_: Throwable) {
            null
        }
    }
 
    suspend fun segment(bitmap: Bitmap): Bitmap? {
        android.util.Log.d("SegmentationUtils", "Starting segment, bitmap: ${bitmap.width}x${bitmap.height}")
        val localClient = client ?: return null
        val image = InputImage.fromBitmap(bitmap, 0)
        return try {
            val taskAny = localClient.javaClass.getMethod("process", InputImage::class.java).invoke(localClient, image)
            @Suppress("UNCHECKED_CAST")
            val mask = (taskAny as com.google.android.gms.tasks.Task<Any>).await()
            val maskWidth = getMaskWidth(mask)
            val maskHeight = getMaskHeight(mask)
            android.util.Log.d("SegmentationUtils", "Mask generated: ${maskWidth}x${maskHeight}")
            createTransparentBitmapFromMask(bitmap, mask)
        } catch (e: Exception) {
            android.util.Log.e("SegmentationUtils", "Error during segment", e)
            null
        }
    }
 
    private fun createTransparentBitmapFromMask(original: Bitmap, mask: Any): Bitmap {
        val maskWidth = getMaskWidth(mask)
        val maskHeight = getMaskHeight(mask)
        val buffer = getMaskBuffer(mask)
        buffer.rewind()
        val floatBuffer = buffer.asFloatBuffer()
 
        // Hardware bitmaps cannot be read with getPixels(); copy to ARGB_8888 first.
        val softwareBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && original.config == Bitmap.Config.HARDWARE) {
            original.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            original
        }
 
        // Mask and source bitmap must share the same dimensions.
        val workingOriginal = if (softwareBitmap.width != maskWidth || softwareBitmap.height != maskHeight) {
            Bitmap.createScaledBitmap(softwareBitmap, maskWidth, maskHeight, true)
        } else softwareBitmap
 
        val result = Bitmap.createBitmap(maskWidth, maskHeight, Bitmap.Config.ARGB_8888)
 
        val pixels = IntArray(maskWidth * maskHeight)
        workingOriginal.getPixels(pixels, 0, maskWidth, 0, 0, maskWidth, maskHeight)
 
        var i = 0
        while (floatBuffer.hasRemaining() && i < pixels.size) {
            val confidence = floatBuffer.get() // 0f..1f
            
            // Use confidence as alpha for smoother edges instead of a hard cutoff.
            val alpha = (confidence * 255f).toInt().coerceIn(0, 255)
            
            val rgb = pixels[i] and 0x00FFFFFF
            pixels[i] = (alpha shl 24) or rgb
            i++
        }
        result.setPixels(pixels, 0, maskWidth, 0, 0, maskWidth, maskHeight)
 
        // Scale back to the original size when mask dimensions differ.
        return if (result.width != original.width || result.height != original.height) {
            Bitmap.createScaledBitmap(result, original.width, original.height, true)
        } else result
    }
 
    private fun getMaskWidth(mask: Any): Int {
        return try {
            mask.javaClass.getMethod("getWidth").invoke(mask) as Int
        } catch (_: Throwable) {
            mask.javaClass.getField("width").get(mask) as Int
        }
    }
 
    private fun getMaskHeight(mask: Any): Int {
        return try {
            mask.javaClass.getMethod("getHeight").invoke(mask) as Int
        } catch (_: Throwable) {
            mask.javaClass.getField("height").get(mask) as Int
        }
    }
 
    private fun getMaskBuffer(mask: Any): ByteBuffer {
        return try {
            mask.javaClass.getMethod("getBuffer").invoke(mask) as ByteBuffer
        } catch (_: Throwable) {
            mask.javaClass.getField("buffer").get(mask) as ByteBuffer
        }
    }
 
    fun changeBackground(cutout: Bitmap, color: Int): Bitmap {
        val result = Bitmap.createBitmap(cutout.width, cutout.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(color)
        val softwareCutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && cutout.config == Bitmap.Config.HARDWARE) {
            cutout.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            cutout
        }
        canvas.drawBitmap(softwareCutout, 0f, 0f, null)
        return result
    }
 
 
 
    fun cropToSize(bitmap: Bitmap, width: Int, height: Int): Bitmap {
        val x = ((bitmap.width - width) / 2).coerceAtLeast(0)
        val y = ((bitmap.height - height) / 2).coerceAtLeast(0)
        val w = width.coerceAtMost(bitmap.width)
        val h = height.coerceAtMost(bitmap.height)
        return Bitmap.createBitmap(bitmap, x, y, w, h)
    }
 
    val idPhotoSizes: Map<String, Pair<Int, Int>> = mapOf(
        SIZE_1_INCH to (295 to 413),
        SIZE_2_INCH to (413 to 579),
        SIZE_SMALL_1_INCH to (260 to 378),
        SIZE_LARGE_1_INCH to (390 to 567),
        SIZE_SMALL_2_INCH to (413 to 531),
        SIZE_LARGE_2_INCH to (413 to 626),
        SIZE_US_VISA_PASSPORT to (600 to 600),
        SIZE_JAPAN_VISA to (531 to 531),
        SIZE_SCHENGEN_VISA to (413 to 531),
        SIZE_CHINA_ID_CARD to (309 to 380),
        SIZE_CUSTOM to (0 to 0)
    )
}
