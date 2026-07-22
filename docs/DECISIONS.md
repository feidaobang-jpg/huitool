# Feature and Model Selection Decisions

## Product positioning (2026)

- **Primary track**: Document toolkit for Western markets (US/EU)
- **Entry wedge**: OCR + PDF
- **Secondary modules**: ID photo maker (acquisition hook)
- **Monetization**: Free — no ads, no in-app purchases in current release

## Core capabilities

- **OCR**: ML Kit Latin text recognition, on-device (English and Latin-script languages)
- **PDF**: Images to PDF, PDF to images (iText)
- **ID Photo**: ML Kit Selfie Segmentation + Face Detection; basic edit (rotate/flip) inside ID Photo screen

## Model comparison

- **ML Kit Segmentation**: good for portraits/pets/single subjects. Small, fast, offline.
- **ML Kit OCR**: Latin bundled model only — optimized for English/Latin script; Chinese OCR not supported
- **Cloud inpainting / SAM**: future experimental — not in current release

## Explicitly not in scope (v1)

- Chinese/Japanese/Korean OCR, table OCR, generic AI chat
- PDF merge, compress, PDF to Word (removed)
- Standalone Image Edit home entry (removed; edit remains in ID Photo)

## Google Play compliance

- No billing — do not declare in-app purchases in Data Safety
- If cloud processing is added later, disclose upload/retention in privacy policy and UI
- Local processing requires accurate permission declarations (CAMERA for capture only)
