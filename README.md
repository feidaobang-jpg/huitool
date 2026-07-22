# PicDoc (huitool)

A utility app built with **Kotlin, native Android, and Jetpack Compose**.

This monorepo ships a **single app package** with three in-app tools: OCR, Image, and PDF. Everything is bundled in one install for consistent development and release management.

## In-App Tools

The home screen provides three tool entry points:

### 1. Image (ID Photo / Cutout / Edit)
- **Features**:
  - AI portrait cutout and background removal.
  - ID photo presets with common sizes and red/white/blue background replacement.
  - Basic editing: rotate, flip, and compress.
- **Tech**: Google ML Kit Subject Segmentation.

### 2. PDF (Images to PDF)
- **Features**:
  - Merge multiple images into a PDF export.
  - Reserved support for PDF page extraction to images.
- **Tech**: iText7 Core.

### 3. OCR (Image to Text)
- **Features**:
  - Pick from gallery or capture a photo, then extract text.
  - Copy and export recognized text.
- **Tech**: Google ML Kit Text Recognition (Latin script).

## Module Layout

- **`lib_common` module**:
  - Shared infrastructure: reusable utilities, image I/O, permissions, and common feature logic.
- **`picdoc` module**:
  - App UI and entry logic. The home screen switches between OCR, Image, and PDF tools.

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Package name**: `com.huitool.picdoc`
- **AI**: Google ML Kit on-device SDKs
- **Analytics**: Firebase Analytics + Crashlytics

## Build and Run

Click Run in Android Studio to install on a device or emulator. Use the home tabs to switch between OCR, Image, and PDF.

## Reference Docs

Additional notes live under `docs/`:

- `docs/HARDWARE_BITMAP_CRASH_FIX.md`: Hardware bitmap crash mitigation notes.
- `docs/DECISIONS.md`: Early product and model selection decisions.

Privacy policy: https://feidaobang-jpg.github.io/huitool-privacy
