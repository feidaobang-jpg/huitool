# PicDoc — Firebase Analytics Funnel

How to read GA4 data and decide what to build next.

---

## Core funnel

```
screen_view (home)
    → home_tool_tap (tool_id: ocr | pdf | photo)
        → screen_view (ocr | pdf | id_photo)
            → user_action / export_completed
            → screen_back (drop-off)
```

Example interpretation:

| Metric | Meaning |
|--------|---------|
| 100 `screen_view` home | 100 home impressions |
| 80 `home_tool_tap` ocr | 80% try OCR from home |
| 5 `home_tool_tap` photo | ID Photo is secondary — expected |
| 40 `export_completed` | Conversion to saved output |
| 30 `screen_back` from ocr | Users left before export — improve OCR UX or paywall |

**Rule:** Prioritize the tool with highest `home_tool_tap` but low `export_completed` (leaky funnel).

---

## Event reference

| Event | Params | When fired |
|-------|--------|------------|
| `screen_view` | `screen_name`, `screen_class` | Nav route changes (home, ocr, pdf, id_photo) |
| `home_tool_tap` | `tool_id` | Home card tap before navigate |
| `screen_back` | `from_screen` | Back from OCR / PDF / ID Photo |
| `feedback_tap` | `feedback_type` | feedback, contact, suggestion |
| `select_tool` | `tool_id` | Tool screen entered (legacy, keep) |
| `user_action` | `tool_id`, `action`, `detail?` | Feature interactions |
| `feature_toggle` | `tool_id`, `feature`, `enabled` | Toggle chips |
| `export_completed` | `export_format` | TXT, CSV, PDF, etc. |
| `export_blocked` | — | Free limit / paywall |
| `paywall_shown` | — | Paywall dialog displayed |
| `subscription_started` | — | Purchase success |

### Screen names

| Route | `screen_name` |
|-------|---------------|
| `home` | `home` |
| `ocr` | `ocr` |
| `pdf` | `pdf` |
| `photo` | `id_photo` |

---

## Firebase Console setup

1. **DebugView** (development):  
   `adb shell setprop debug.firebase.analytics.app com.huitool.picdoc`  
   Verify: `screen_view`, `home_tool_tap`, `feedback_tap`, `screen_back`.

2. **Exploration → Funnel exploration**  
   Steps: `screen_view` (screen_name = home) → `home_tool_tap` → `export_completed`.

3. **Exploration → Free form**  
   Rows: `tool_id` from `user_action`  
   Values: Event count  
   Filter: Last 28 days

4. **Audiences** (optional): Users with `export_completed` ≥ 1 → retarget for Pro.

---

## Code locations

- [AnalyticsManager.kt](../picdoc/src/main/java/com/huitool/picdoc/AnalyticsManager.kt) — all helpers  
- [PicDocNavHost.kt](../picdoc/src/main/java/com/huitool/picdoc/navigation/PicDocNavHost.kt) — screen_view, home_tool_tap, screen_back  
- [FeedbackUtils.kt](../picdoc/src/main/java/com/huitool/picdoc/FeedbackUtils.kt) — feedback_tap  
- Tool ViewModels — `user_action`, `feature_toggle`, exports  

---

## Privacy

Analytics events contain **no** image content, OCR text, or file paths.  
Declared in [DATA_SAFETY.md](DATA_SAFETY.md).
