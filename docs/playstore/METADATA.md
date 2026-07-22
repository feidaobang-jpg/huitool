# PicDoc — Google Play Store Listing (English Only)

> **Note:** Launcher name stays `PicDoc` in the app. The fields below are for **Google Play Console only** — paste them manually under Store presence → Main store listing.

Last updated: 2026-06-22 (Latin OCR, free, no billing, simplified OCR/PDF)

---

## App Name / Title (Max 30 chars)

**Recommended (29 chars):**

```
OCR Scanner - PDF Converter
```

**Alternative (26 chars):**

```
OCR PDF Scanner & ID Photo
```

---

## Short Description (Max 80 chars)

**Recommended (78 chars):**

```
Scan text from photos. Images to PDF & PDF to images. ID photo maker. Offline.
```

**Alternative (79 chars):**

```
OCR scanner & PDF converter. Photo to PDF, extract text, passport photos offline.
```

---

## Full Description (Max 4000 chars)

Paste the block below into Play Console → Full description:

```
Convert images to PDF in one tap.
Extract text from photos with on-device OCR.
Export PDF pages as images — all offline on your phone.
Also includes an ID photo maker with AI cutout.

PicDoc is a lightweight document toolkit. Your photos, PDFs, and OCR text stay on your device — no account required, no subscription.

SCAN TEXT (OCR)
• Photo to text — scan screenshots and document photos
• On-device OCR — works offline after install
• Supports English and Latin-script text
• Copy or export as TXT, CSV, DOC, or DOCX

PDF TOOLS
• Images to PDF — pick photos or use camera, generate PDF
• PDF to images — extract pages from a PDF file
• Reorder or remove pages before export
• Share results from your device

ID PHOTO MAKER
• AI portrait cutout and background color swap
• Standard size presets: passport, visa, 1-inch, 2-inch, and more
• Smart face align for crop

FREE & PRIVATE
• No ads, no in-app purchases in this version
• Firebase Analytics and Crashlytics only for usage and crash diagnostics
• Images and documents are not uploaded to our servers

Whether you need to scan text, build a PDF from photos, or make a quick ID photo, PicDoc keeps it simple and local.

Keywords: OCR, PDF, scanner, photo to PDF, PDF to images, photo to text, document scanner, ID photo, passport photo, offline OCR.
```

---

## Keyword Coverage Checklist


| Search term         | Covered in             |
| ------------------- | ---------------------- |
| OCR / photo to text | Title, short, full     |
| PDF / photo to PDF  | Title, short, full     |
| PDF to images       | Short, full            |
| Document scanner    | Full                   |
| ID photo / passport | Short, full, alt title |
| Offline             | Short, full            |


**Remove from listing** (no longer in app): merge PDF, compress PDF, PDF to Word, Pro subscription, scan modes, enhancement filters.

---

## Screenshot Upload Order

See [SCREENSHOTS.md](SCREENSHOTS.md). Files: `docs/playstore/listing/screenshot_0*.png`

1. Photo to Text — On-Device OCR
2. Photo to PDF — One Tap Convert
3. PDF to Images — Offline Converter
4. ID Photo Maker — Passport & Visa Sizes

---

## Feature Graphic (1024 × 500)

File: `docs/playstore/listing/feature_graphic.png`  
Tagline: **Scan · Convert · Create — OCR & PDF Offline**

---

## Manual Steps (Play Console)

### A. Store listing only (no new APK)

1. **Grow** → **Store presence** → **Main store listing**
2. Update **App name**, **Short description**, **Full description** (paste from above)
3. Upload **App icon** → `docs/playstore/listing/icon_512.png`
4. Upload **Phone screenshots** (order above)
5. Upload **Feature graphic**
6. Save

### B. Required with new app version (you changed code)

1. Build signed **AAB**: `./gradlew :picdoc:bundleRelease`
2. **Release** → production or internal testing → **Create new release** → upload AAB
3. **Policy** → **App content**:
  - No ads
  - **No in-app purchases** (billing removed)
4. **Policy** → **Data safety** — see [DATA_SAFETY.md](DATA_SAFETY.md) (remove Purchase history if still listed)
5. **Privacy policy URL** — must match hosted `docs/playstore/html/index.html`
6. Submit release for review

Listing-only changes can go live without a new version; **icon inside APK**, OCR library, and removed features require a **new release**.