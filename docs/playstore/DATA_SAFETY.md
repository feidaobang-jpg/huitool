# PicDoc - Play Console Data Safety Notes

Last updated: 2026-06-22  
Applies to: current main branch (Firebase Analytics + Crashlytics only — no Play Billing, no ads)

## 1) Does the app collect or share user data?

- **Does your app collect or share any of the required user data types?**
  - Select: `Yes`

Notes: the app integrates Firebase Analytics and Firebase Crashlytics, which collect analytics and crash diagnostics data.

## 2) Data shared

- Recommended selection for this version: `No`

Notes: no ad SDK is integrated, and user images, OCR text, and PDF content are not intentionally shared with third parties as business data. Firebase acts as infrastructure for analytics/crash reporting, not as user-content sharing.

## 3) Data collected

Suggested Play Console entries:

### App interactions

- Select: `Collected`
- Shared: `Not shared`
- Purpose: `Analytics`
- Optional collection: `No`
- Ephemeral processing: `No`

### Crash logs

- Select: `Collected`
- Shared: `Not shared`
- Purpose: `Analytics`, `App functionality` (or `Diagnostics`, depending on current Console wording)
- Optional collection: `No`
- Ephemeral processing: `No`

### Device or other IDs

- Select: `Collected`
- Shared: `Not shared`
- Purpose: `Analytics`, `App functionality`
- Optional collection: `No`
- Ephemeral processing: `No`

**Do not declare Purchase history** — this version has no Google Play Billing or in-app purchases.

## 4) Security practices

- **Is all user data encrypted in transit?**
  - Select: `Yes` (Firebase uses TLS/HTTPS by default)
- **Do you provide a way for users to request data deletion?**
  - Recommended: `No` (no account system or deletion request flow yet)
  - If an account system or backend is added later, switch to `Yes` and provide a deletion process link.

## 5) Consistency check with the privacy policy

Before release, confirm all of the following match:

- Privacy policy states Firebase Analytics and Crashlytics are used.
- Privacy policy states **Google Play Billing is not used** in the current version.
- Privacy policy states AdMob is not used in the current version.
- Privacy policy states images, documents, OCR text, and PDF content are not uploaded to our own servers.
- Play Console Data safety categories and purposes match the privacy policy exactly.

## 6) When to update this file

Update this file, the privacy policy, and Play Console if any future version adds:

- AdMob (ads)
- Google Play Billing (in-app purchases)
- Login/account system
- Server APIs that upload user content (images, text, documents, etc.)