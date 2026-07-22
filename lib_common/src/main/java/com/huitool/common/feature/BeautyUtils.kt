package com.huitool.common.feature

import android.graphics.Bitmap

object BeautyUtils {
    private const val MAX_BLUR_EDGE = 1280
    /**
     * Basic smoothing/beauty filter using blur blended back into the original image.
     * Production apps often use OpenCV BilateralFilter or GPU pipelines instead.
     */
    fun applySmoothFilter(bitmap: Bitmap, level: Float): Bitmap {
        if (level <= 0f) return bitmap

        val clampedLevel = level.coerceIn(0f, 1f)
        // Some sources (e.g. ImageDecoder) return hardware bitmaps; convert before processing
        val source = ensureSoftwareBitmap(bitmap)
        val working = downscaleForBlur(source)
        // Cap blur radius so high levels do not over-smooth immediately
        val radius = (1 + clampedLevel * 5f).toInt().coerceAtLeast(1)
        val blurredSmall = fastBlur(working, radius, false)
        val blurred = if (blurredSmall.width != source.width || blurredSmall.height != source.height) {
            Bitmap.createScaledBitmap(blurredSmall, source.width, source.height, true)
        } else {
            blurredSmall
        }
        // Blend blurred image with the original to preserve detail
        return mixWithOriginal(source, blurred, clampedLevel * 0.65f)
    }

    private fun ensureSoftwareBitmap(bitmap: Bitmap): Bitmap {
        return if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            bitmap
        }
    }

    private fun downscaleForBlur(bitmap: Bitmap): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val maxEdge = maxOf(w, h)
        if (maxEdge <= MAX_BLUR_EDGE) return bitmap

        val scale = MAX_BLUR_EDGE.toFloat() / maxEdge.toFloat()
        val targetW = (w * scale).toInt().coerceAtLeast(1)
        val targetH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun mixWithOriginal(original: Bitmap, blurred: Bitmap, blurWeight: Float): Bitmap {
        val w = original.width
        val h = original.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val srcRow = IntArray(w)
        val blurRow = IntArray(w)
        val outRow = IntArray(w)

        val bw = blurWeight.coerceIn(0f, 1f)
        val ow = 1f - bw
        for (y in 0 until h) {
            original.getPixels(srcRow, 0, w, 0, y, w, 1)
            blurred.getPixels(blurRow, 0, w, 0, y, w, 1)

            for (x in 0 until w) {
                val s = srcRow[x]
                val b = blurRow[x]

                val a = (s ushr 24) and 0xff
                val sr = (s ushr 16) and 0xff
                val sg = (s ushr 8) and 0xff
                val sb = s and 0xff

                val br = (b ushr 16) and 0xff
                val bg = (b ushr 8) and 0xff
                val bb = b and 0xff

                val r = (sr * ow + br * bw).toInt().coerceIn(0, 255)
                val g = (sg * ow + bg * bw).toInt().coerceIn(0, 255)
                val bl = (sb * ow + bb * bw).toInt().coerceIn(0, 255)

                outRow[x] = (a shl 24) or (r shl 16) or (g shl 8) or bl
            }

            out.setPixels(outRow, 0, w, 0, y, w, 1)
        }

        return out
    }

    /**
     * Fast blur (Stack Blur variant) used as the base smoothing pass.
     */
    private fun fastBlur(sentBitmap: Bitmap, radius: Int, canReuseInBitmap: Boolean): Bitmap {
        val bitmap = if (canReuseInBitmap) sentBitmap else sentBitmap.copy(sentBitmap.config, true)

        if (radius < 1) {
            return bitmap
        }

        val w = bitmap.width
        val h = bitmap.height

        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1

        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        var rsum: Int
        var gsum: Int
        var bsum: Int
        var x: Int
        var y: Int
        var i: Int
        var p: Int
        var yp: Int
        var yi: Int
        var yw: Int
        val vmin = IntArray(Math.max(w, h))

        var divsum = div + 1 shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        for (i2 in 0 until 256 * divsum) {
            dv[i2] = i2 / divsum
        }

        yw = 0
        yi = 0

        val stack = Array(div) { IntArray(3) }
        var stackpointer: Int
        var stackstart: Int
        var sir: IntArray
        var rbs: Int
        val r1 = radius + 1
        var routsum: Int
        var goutsum: Int
        var boutsum: Int
        var rinsum: Int
        var ginsum: Int
        var binsum: Int

        for (y1 in 0 until h) {
            bsum = 0
            gsum = 0
            rsum = 0
            boutsum = 0
            goutsum = 0
            routsum = 0
            binsum = 0
            ginsum = 0
            rinsum = 0
            for (i1 in -radius..radius) {
                p = pix[yi + Math.min(wm, Math.max(i1, 0))]
                sir = stack[i1 + radius]
                sir[0] = p and 0xff0000 shr 16
                sir[1] = p and 0x00ff00 shr 8
                sir[2] = p and 0x0000ff
                rbs = r1 - Math.abs(i1)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i1 > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }
            }
            stackpointer = radius

            for (x1 in 0 until w) {

                r[yi] = dv[rsum]
                g[yi] = dv[gsum]
                b[yi] = dv[bsum]

                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum

                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]

                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]

                if (y1 == 0) {
                    vmin[x1] = Math.min(x1 + radius + 1, wm)
                }
                p = pix[yw + vmin[x1]]

                sir[0] = p and 0xff0000 shr 16
                sir[1] = p and 0x00ff00 shr 8
                sir[2] = p and 0x0000ff

                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]

                rsum += rinsum
                gsum += ginsum
                bsum += binsum

                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]

                routsum += sir[0]
                goutsum += sir[1]
                boutsum += sir[2]

                rinsum -= sir[0]
                ginsum -= sir[1]
                binsum -= sir[2]

                yi++
            }
            yw += w
        }
        for (x1 in 0 until w) {
            bsum = 0
            gsum = 0
            rsum = 0
            boutsum = 0
            goutsum = 0
            routsum = 0
            binsum = 0
            ginsum = 0
            rinsum = 0
            yp = -radius * w
            for (i1 in -radius..radius) {
                yi = Math.max(0, yp) + x1

                sir = stack[i1 + radius]

                sir[0] = r[yi]
                sir[1] = g[yi]
                sir[2] = b[yi]

                rbs = r1 - Math.abs(i1)

                rsum += r[yi] * rbs
                gsum += g[yi] * rbs
                bsum += b[yi] * rbs

                if (i1 > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }

                if (i1 < hm) {
                    yp += w
                }
            }
            yi = x1
            stackpointer = radius
            for (y1 in 0 until h) {
                // Preserve alpha channel
                pix[yi] = -0x1000000 and pix[yi] or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]

                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum

                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]

                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]

                if (x1 == 0) {
                    vmin[y1] = Math.min(y1 + r1, hm) * w
                }
                p = x1 + vmin[y1]

                sir[0] = r[p]
                sir[1] = g[p]
                sir[2] = b[p]

                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]

                rsum += rinsum
                gsum += ginsum
                bsum += binsum

                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer]

                routsum += sir[0]
                goutsum += sir[1]
                boutsum += sir[2]

                rinsum -= sir[0]
                ginsum -= sir[1]
                binsum -= sir[2]

                yi += w
            }
        }

        bitmap.setPixels(pix, 0, w, 0, 0, w, h)

        return bitmap
    }
}
