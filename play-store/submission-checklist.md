# Play Console submission checklist — Logophilia Hermes 0.1.1

## Artifact

- **Upload this file:** `Logophilia.eu/Apps/LogophiliaHermes-0.1.1.aab`
  (`/home/Ed/Nextcloud-Logophilia/Logophilia.eu/Apps/LogophiliaHermes-0.1.1.aab`)
- **Do not upload the website APK** (`LogophiliaHermes-0.1.1.apk`) to Play;
  that variant contains the sideload self-update/install permission.
- Package: `eu.logophilia.hermes`; versionName `0.1.1`; versionCode `12`.
- Signing: AAB is signed with the release/upload key from the ignored
  `keystore.properties`; Play App Signing handles the installed app signing
  key. If the Play app signing certificate differs from the website release
  certificate, switching from the website APK to Play requires an uninstall
  and reinstall (data re-downloads; settings reset).
- Technical gates checked:
  - `minSdk 29` (Android 10+), `targetSdk 37` (meets Play's API 36+ gate).
  - Play manifest has `INTERNET` and `ACCESS_NETWORK_STATE` only; neither
    `REQUEST_INSTALL_PACKAGES` nor the package-archive query.
  - All native libraries (`androidx.graphics.path`) have 16 KB-aligned ELF
    `LOAD` segments; APK passes 16 KB zipalign.
  - Play flavor filters `.apk` entries out of synchronization.

## Play Console — App content

Complete each section:

- [ ] **Privacy policy:** host `privacy-policy.md` at a public HTTPS URL;
  paste URL and replace `⟨placeholders⟩`.
- [ ] **App access:** select "All functionality available without special
  access"; use `app-access-reviewer-notes.md` if reviewer notes are offered.
- [ ] **Ads:** No ads.
- [ ] **Content rating:** complete IARC questionnaire using
  `content-rating.md`; apply resulting rating.
- [ ] **Target audience and content:** choose general/13+ audience, not
  Families programme unless intentionally targeting children; confirm app is
  not designed for children.
- [ ] **Data safety:** use `data-safety.md` (no data collected/shared; data
  encrypted in transit; no account deletion mechanism needed).
- [ ] **Government app:** No.
- [ ] **Financial features / Health / VPN / etc.:** No (see
  `content-rating.md`).
- [ ] **News app / COVID / other declarations:** not applicable.

## Play Console — Store listing

- [ ] **App name:** `Logophilia Hermes` (from `store-listing.md`).
- [ ] **Short description:** choose one of the six options (≤80 chars).
- [ ] **Full description:** choose one of the four options (≤4000 chars).
- [ ] **App icon:** upload `graphics/app-icon-512.png` (512×512, 32-bit PNG).
- [ ] **Feature graphic:** upload `graphics/feature-graphic-1024x500.png`
  (1024×500, 24-bit RGB PNG).
- [ ] **Phone screenshots:** upload all eight files in `screenshots/`
  (1080×1920, 9:16, RGB PNG; Play allows 2–8).
- [ ] **Category:** Books & Reference (or Tools).
- [ ] **Contact details:** support email and website (replace placeholders).
- [ ] **Release notes / What's new:** choose option 1 or 2 from
  `store-listing.md` (≤500 chars).
- [ ] **English (default) language:** fill all required fields above.

## Testing and rollout

- [ ] Create/choose an internal testing track; upload the AAB there first.
- [ ] Check Play Console pre-launch report / policy status.
- [ ] Install the **Play-signed** build from the internal test link on a
  device with Wi-Fi/validated unmetered network: verify first launch,
  auto-sync, Vault contents, Settings theme/Automatic sync switch, Sync
  report, export, and that no `.apk` package appears in the Vault.
- [ ] Verify an update from the previous internal build works.
- [ ] Promote to closed/open testing or production and set rollout
  percentage.
- [ ] After publishing, verify the Play Store listing renders all eight
  screenshots, icon and feature graphic correctly.

## Known notes

- A Google Play Protect warning may appear when sideloading the **website**
  APK on a physical device. That is a heuristic warning for an unknown,
  sideloaded build with self-update capability — not the Play build, which
  has no installer permission and no `.apk` sync entries. Use the AAB above
  for Play submission.
- `CHANGELOG.md` 0.1.1 and the in-app About release notes are already
  finalized for this release.
