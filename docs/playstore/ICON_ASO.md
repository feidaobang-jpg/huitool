# PicDoc — App Icon ASO Notes

## Competitor search terms (Google Play)


| Query             | What top results use                                                             |
| ----------------- | -------------------------------------------------------------------------------- |
| **OCR Scanner**   | Camera lens, scan beam, document/page, “ABC” or text lines, blue or teal palette |
| **PDF Converter** | PDF icon, arrow convert, document stack, red/blue accent                         |
| **ID Photo**      | Face silhouette, passport frame, solid color background (blue/red/white)         |


Common patterns across top 3 in each category:

- **High contrast** — readable at 48×48 dp on home screen  
- **Single focal metaphor** — camera + document, not cluttered  
- **Blue/navy dominant** — trust + “document/productivity” category color  
- **Rounded square** — matches Android adaptive icon mask

## Why we use `docs/playstore/out/icon.png`

- Camera + document + orange scan beam + “TEXT SCAN” — instantly reads as **OCR Scanner**  
- Navy background matches document-tool category norms  
- Already 512×512, suitable for Play Store high-res icon  
- Avoids generic green Android robot / abstract shapes that do not rank for search intent

## Assets in repo


| File                                                      | Purpose                                  |
| --------------------------------------------------------- | ---------------------------------------- |
| `docs/playstore/listing/icon_512.png`                     | Play Console upload (512×512)            |
| `picdoc/src/main/ic_launcher-playstore.png`               | Android Studio / Gradle Play icon source |
| `picdoc/src/main/res/mipmap-*/ic_launcher.png`            | Legacy launcher (48–192 px)              |
| `picdoc/src/main/res/mipmap-*/ic_launcher_foreground.png` | Adaptive icon foreground                 |
| `picdoc/src/main/res/drawable/ic_launcher_background.xml` | Solid `#152238` (matches icon navy)      |


## Adaptive icon

- [ic_launcher.xml](../picdoc/src/main/res/mipmap-anydpi-v26/ic_launcher.xml): background + `@mipmap/ic_launcher_foreground`  
- If OEM squircle crop clips corners, shrink foreground art ~10% in a future revision

## Do not

- Use unrelated brand colors (e.g. pure green grid) — hurts OCR/PDF search association  
- Change launcher **name** to keyword stuffing — Play **title** carries ASO; device label stays **PicDoc**