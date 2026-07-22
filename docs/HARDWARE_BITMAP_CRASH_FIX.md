# Fixing Android Hardware Bitmap Rendering Crashes

During development of huitool, we repeatedly hit severe low-level crashes when a `Hardware Bitmap` was passed into software-rendering components. This document records the cause and the standard fix so future image-processing work can avoid the same trap.

## 1. Crash signature

If Logcat shows something like this, it is almost certainly a hardware bitmap issue:

```
java.lang.IllegalArgumentException: Software rendering doesn't support hardware bitmaps
    at android.graphics.BaseCanvas.throwIfHwBitmapInSwMode(BaseCanvas.java:xxx)
    ...
```

The same root failure can also surface as follow-on errors in business code, for example in the PDF pipeline after canvas drawing fails.

## 2. Why it happens

From Android 8.0 (API 26), the system may decode images as `Bitmap.Config.HARDWARE`, storing pixel data in GPU memory instead of CPU RAM.

**Common sources of hardware bitmaps:**

1. **ImageDecoder**: `ImageDecoder.decodeBitmap()` often returns `HARDWARE` for large gallery images.
2. **Camera APIs / CameraX**: captured images are frequently wrapped in hardware-accelerated bitmaps.
3. **Native libraries**: some libraries force GPU-backed bitmaps to reduce OOM risk.

**Why it crashes:**

Some APIs can only render in software on the CPU and cannot read GPU-backed pixels directly. Typical examples:

- `android.graphics.pdf.PdfDocument` canvas drawing
- Manual `Canvas(blankBitmap).drawBitmap(...)` in software mode
- Custom views with `setLayerType(LAYER_TYPE_SOFTWARE, null)`
- ML Kit or other CPU inference paths that need readable pixel buffers

## 3. Standard fix

Before passing an unknown `Bitmap` into PDF generation, manual canvas work, or third-party libraries, convert hardware bitmaps to a software-readable format:

### Kotlin guard example

```kotlin
// 1. Unknown bitmap from gallery/camera/system component
var safeBitmap = bitmap

// 2. Convert hardware bitmaps on API 26+
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
    safeBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
}

// 3. Use safeBitmap in software-only rendering paths
PdfDocument().apply {
    // draw safeBitmap here
}

// 4. Recycle only the copied bitmap, never the original shared instance
if (safeBitmap !== bitmap) {
    safeBitmap.recycle()
}
```

### Notes

- `copy(Bitmap.Config.ARGB_8888, false)` duplicates GPU memory into RAM and can be expensive for very large images.
- Prefer fixing at the source when possible:

```kotlin
ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
}
```

Review bitmap configuration whenever adding new image or AI processing paths.