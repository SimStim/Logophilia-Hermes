# Play Store submission materials — Logophilia Hermes 0.1.1

This folder contains ready-to-use and ready-to-adapt materials for the Google
Play Store listing of **Logophilia Hermes** (`eu.logophilia.hermes`),
version **0.1.1 (versionCode 12)**.

Everything was derived from the project's existing documentation
(`README.md`, `SPECIFICATION.md`, `docs/USER_PACKAGE.md`, `CHANGELOG.md`) and
from screenshots of the 0.1.1 app running on the API 36 emulator.

## Contents

| Path | Purpose |
|---|---|
| `store-listing.md` | App name, short-description options, full-description options, release notes and category/contact fields |
| `privacy-policy.md` | Draft privacy policy to publish at a public URL (required by Play) |
| `data-safety.md` | Answers and rationale for the Play Console Data safety form |
| `content-rating.md` | Suggested IARC content-rating questionnaire answers |
| `app-access-reviewer-notes.md` | App-access declaration and reviewer notes (no login required) |
| `submission-checklist.md` | Ordered Play Console checklist, including the AAB path and release/technical checks |
| `graphics/app-icon-512.png` | 512×512 32-bit PNG app icon (black background, Rich Gold wordmark) |
| `graphics/feature-graphic-1024x500.png` | 1024×500 24-bit RGB PNG feature graphic |
| `screenshots/phone-*.png` | Eight 1080×1920 (9:16) RGB PNG phone screenshots, ready for upload |

## Before submitting

- Replace every `⟨placeholder⟩` in the text files (support email, website
  URLs, privacy-policy URL). The privacy policy in particular must be hosted
  at a publicly accessible HTTPS URL before Play Console accepts it.
- Choose one short description, one full description and one release-notes
  option from `store-listing.md` (character limits are noted there).
- Review the declarations in `data-safety.md` and `content-rating.md`; they
  reflect the app's actual behavior (no account, no ads, no analytics, no
  personal-data collection), but the developer is responsible for the final
  Play Console answers.
- Upload the **Play AAB**, not the website APK:
  `Logophilia.eu/Apps/LogophiliaHermes-0.1.1.aab`
  (`/home/Ed/Nextcloud-Logophilia/Logophilia.eu/Apps/LogophiliaHermes-0.1.1.aab`).
- The Play build removes `REQUEST_INSTALL_PACKAGES`, the package-archive
  query and `.apk` manifest entries; the listing copy below therefore
  describes Google Play updates, not the website APK's sideload self-update
  channel.
- The screenshots were captured from the 0.1.1 UI and framed at 1080×1920
  (9:16), with the app's own EB Garamond and Comfortaa typefaces and brand
  palette (Pearled Ivory, PMS 265 purple, Rich Gold, jet black, Anthracite).

## Asset specifications checked

- **App icon:** 512×512 PNG, 32-bit RGBA, 42 KB.
- **Feature graphic:** 1024×500 PNG, 24-bit RGB, no alpha, 67 KB.
- **Phone screenshots:** 1080×1920 PNG, 24-bit RGB, no alpha; 8 files
  (Play allows 2–8 per device type).
