# Storage and Media Permission Compatibility

Last updated: 2026-06-04

## Scope

This project targets Android 14+ (`targetSdk = 36`) and does **not** declare broad photo/video library permissions.

## Declared Permissions

- `CAMERA` — used only for taking photos in-app.

## Removed / Blocked Permissions

The following are explicitly removed from the merged manifest via `tools:node="remove"`:

- `READ_MEDIA_IMAGES`
- `READ_MEDIA_VIDEO`
- `READ_EXTERNAL_STORAGE`
- `WRITE_EXTERNAL_STORAGE`

## How Media Access Works

- **Single image**: `ACTION_PICK` with `MediaStore` (opens the device gallery).
- **Multiple images**: `ACTION_GET_CONTENT` with multi-select.
- **PDF import**: `ACTION_GET_CONTENT` via the system chooser.
- **Saving outputs**: MediaStore APIs and public Downloads paths (no broad read permission required).
- **Camera capture**: `TakePicture` + `FileProvider`.

This matches the [Google Play Photo and Video Permissions policy](https://support.google.com/googleplay/android-developer/answer/14115180).

## QA Checklist

- Pick one image from album (Photo / OCR tools) on Android 13/14/15 devices.
- Pick multiple images for PDF on Android 13+.
- Pick a PDF file and extract pages to images.
- Capture photo by camera and process normally.
- Save edited image to gallery.
