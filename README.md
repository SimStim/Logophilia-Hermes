# Logophilia Hermes — Android Companion

A small, native Android application that connects to the existing
[Logophilia API](https://api.logophilia.eu), downloads the currently available
free content to the device, and keeps the local content synchronized with the
server.

It is primarily a convenience tool for discovering and trying newly available
content.

## What it is — and what it is not

Hermes is deliberately simple, compact, reliable, and easy to maintain.

It is **not**:

- A permanent media library
- A general-purpose file manager
- An EPUB reader, music player, or document editor (files are handed to
  installed apps via Intents and `FileProvider`)
- A replacement for downloading and keeping content permanently through the
  [Logophilia website](https://logophilia.eu)

## Technology

- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Minimum Android version:** Android 10 (API 29)
- **Networking:** native Android HTTP networking / OkHttp
- **JSON:** Kotlin serialization
- **State:** a persisted timestamp (`lastSyncAttempt`), the last-attempt
  journal and the last-success time, the current API key, the selected
  theme (Light, Dark or System in Settings), and the Automatic sync switch
  (default on); no other user preferences
- **File sharing:** Android Intents and FileProvider

No bundled networking binaries, no Room/SQLite database, no unnecessary
libraries or services: the local filesystem and the API manifest are
sufficient for synchronization.

## Synchronization at a glance

- **Wi-Fi only** — content is never downloaded over mobile data.
- **Cooldown** between synchronization attempts, regardless of the previous
  attempt's outcome; the timestamp survives app restarts. Debug/emulator
  builds use 30 seconds, release/publication builds use five minutes
  (`BuildConfig.SYNC_COOLDOWN_SECONDS` in `app/build.gradle.kts`).
- **Automatic sync switch** — on by default; when off in Settings, nothing
  synchronizes automatically on app open/foreground or network availability —
  only manual Sync works.
- **Manifest-driven** — the remote manifest with SHA-256 checksums is
  authoritative; unchanged files are left untouched, new and changed files are
  downloaded, verified, and committed one by one (incremental per-file commit:
  a failed attempt keeps what it already committed, and the network gate is
  re-checked before every commit).
- **Safe ZIP handling** — checksums are verified before extraction, ZIP Slip
  is prevented, and extraction limits guard against resource exhaustion.
- **Transactional** — a failed or interrupted sync never leaves the user
  without either the previous working version or a verified replacement;
  existing content always remains usable offline.
- **Automatic API key renewal** — the greeting hands the current key to a
  holder of a retired key (the `usha` property); the app adopts it and
  persists it immediately, so server-side rotations need no app release.
  The existing greet-first cycle is all the self-healing there is: a refused
  request simply fails, and the next permitted attempt greets first.
- **Self-updating through the same channel (website APK flavor only)** — the
  app package itself can be published as free loot: it arrives in the Library
  like any content file, and one tap installs it through Android's package
  installer (§7, §10). Android asks once to allow installs from Hermes; no
  automatic updater, no silent installs — but no separate download trip for
  an update, either. The Play Store flavor filters `.apk` entries out of
  synchronization and removes the installer permission/query, so Google Play
  handles updates there.

## Building

Requirements: JDK 17 or later **with `javac`** (JRE-only Java installs are
not enough) and an Android SDK with the API 37 platform. Set `sdk.dir` in
`local.properties` (git-ignored), e.g.:

```
sdk.dir=/home/yourname/Android/Sdk
```

Debug APK (website flavor — the development/emulator build):

```
./gradlew assembleWebsiteDebug     # → app/build/outputs/apk/website/debug/app-website-debug.apk
```

Play debug APK (for Play distribution-policy checks):

```
./gradlew assemblePlayDebug        # → app/build/outputs/apk/play/debug/app-play-debug.apk
```

Website release APK (signed with the keystore named in
`keystore.properties`, git-ignored; see SPECIFICATION.md §10):

```
./gradlew assembleWebsiteRelease   # → app/build/outputs/apk/website/release/app-website-release.apk
```

Play Store release bundle:

```
./gradlew bundlePlayRelease        # → app/build/outputs/bundle/playRelease/app-play-release.aab
```

The API key is read from `secrets.properties` (git-ignored) and compiled into
`BuildConfig`:

```
API_KEY=…
```

Without that file the project still builds, with an empty key.

## Status

🚧 **Implementation started** (see [SPECIFICATION.md](SPECIFICATION.md),
which supersedes [design outline.md](design%20outline.md)).

- **Milestone 1 — done.** Project scaffold: Gradle build (Kotlin DSL, AGP
  9.5.3, Gradle 9.9.2), `applicationId eu.logophilia.hermes`, minSdk 29,
  targetSdk 37, Jetpack Compose shell with the four destinations (Home,
  Library, Sync, About) as placeholders, bundled logos from `art/`,
  FileProvider stub, backup/extraction rules, secret and signing wiring.
- **Milestone 2 — done.** API client (§3): OkHttp layer with the `X-Api-key`
  header and the `X-Client` client marker (the early development `Referer`
  spoof was later replaced by the honest marker — see the Milestone 6 note);
  `GET /freeloot` with strict manifest validation; `GET /download`
  with `Content-Type` sniffing; `GET /` greeting probe; INTERNET permission.
  Verified against the live API (curl and end-to-end unit tests, including a
  checksum round-trip); the manifest validator is unit-tested offline.
- **Milestone 3 — done.** Synchronization engine (§4–§6): content layout and
  classification (Books/Music/Documents/Other, sidecars, ZIP markers), guarded
  ZIP extraction (ZIP Slip containment, entry/size limits), the engine's
  phases A–E as a transactional operation, network gate (validated unmetered
  only), cooldown persisted in SharedPreferences, single-flight,
  Temp discipline, and the app wiring (coordinator, open and network
  triggers). 50+ unit tests; live end-to-end sync against the real API
  including a real OST extraction (opt-in via `HERMES_LIVE_SYNC=full`).
- **Milestone 4 — done.** UI (§8): Home (logo, Wi-Fi and sync indicators,
  counts, recently added, quick access), Library (category browse; internal
  metadata never listed), Sync (state, last attempt, error detail, cooldown
  countdown, Manual Sync honoring the cooldown), About. The Wi-Fi indicator
  probes `GET /` on the §4 trigger events (red without any request when no
  qualifying network exists); the sync indicator follows the engine phases
  (blue while waiting, green animated while transferring, green/red after).
  Verified on the emulator in light and dark; see NOTES for what needs a
  real Wi-Fi device to observe.
- Next: Milestone 5 — file opening with external applications (§7):
  FileProvider Intents, MIME mapping, missing-handler suggestions.
- **Milestone 5 — done.** File opening (§7): every Library item is an openable
  file (archive directories are browsed through their contents); extension→MIME
  mapping; `ACTION_VIEW` via FileProvider content URIs with temporary read
  permission and Android 11+ `<queries>` visibility; handlers are resolved
  at tap time, never assumed. Missing handlers get a concise dialog with a
  direct Play link where one is known — Moon+ Reader for EPUB (§7),
  foobar2000 for audio (package/link verified against the developer's own
  Play redirect, §12.2) — or a Play search, plus a retry after installation.
- **Milestone 6 — done.** Release engineering (§10): the stable signing
  identity lives in a keystore outside the repository (referenced by the
  git-ignored `keystore.properties`); the website release build produces a
  minified, V2-signed release APK (verified with `apksigner`; stable
  `applicationId eu.logophilia.hermes`, minSdk 29, targetSdk 37, ~2.8 MB).
  The release build was installed and exercised on the emulator and behaves
  like the debug build. The development `Referer` spoof that guarded early
  testing was removed on 2026-11-27, after the API implemented the client
  marker exemption (TODO.md, both repositories): every request now declares
  the app honestly with `X-Client: eu.logophilia.hermes` (§3), release
  builds carry no spoofed headers, and the distribution ban is lifted.
- All milestones complete. Remaining cross-repository work is in `TODO.md`.
- **Milestone 7 (v1.1 amendments) — done.** Spec v1.1 folded into the app:
  the network gate also accepts `TEMPORARILY_NOT_METERED` and is re-checked
  before every file commit; incremental per-file commit (a failed attempt —
  including a mid-attempt gate flip — keeps everything already committed, and
  retries never re-download committed files); indicator consolidation (the
  Wi-Fi symbol on Home at the Sync page symbol's size, color-coded sync status
  only on the Sync page, a rotating bottom-nav Sync icon while a sync runs);
  the hierarchical Library (one item per archive, browsed one level down;
  recently added lists top-level items only); image MIME types and a
  guaranteed "no application found" dialog so opening never fails silently;
  every user-facing string externalized into `res/values/strings.xml` with ICU
  plurals and documented in `docs/STRINGS.md`; and the bundled variable fonts
  (EB Garamond body, Comfortaa headings) wired into the theme, OFL licenses
  shipped in the APK.
- **Post-release polish + the About merge (spec v2.0).** Physical-device UI
  rounds: the four category chips read one label step down (`labelMedium`) with
  4 dp between them so all four stay on one line on real screens; the Home
  recents and the Library back row sit on the 48 dp minimum touch target; the
  sync state lines follow the 4 dp grid. The About tab is gone — its content
  became the info popup (full app name, version line, description with the
  copyright notice, and a hand-rewritten "What's new" block per release),
  opened by tapping the logophilia logo on Home and shown automatically once
  per new version on a cold start, first installs included (version marker in
  `hermes_about` SharedPreferences). Dialog bodies stay at the Material
  default (`bodyMedium`); every dialog in the app renders the same.
- **Export to user storage (spec §13).** An Export action in every Library
  row's `⋮` menu (folders and files, any depth) copies the item out: the
  system folder picker asks for the
  destination on every copy (nothing remembered, no permissions held), a
  folder copies with its whole nested structure so bundled playlists resolve
  in user land, bookkeeping (`.hash` sidecars, ZIP markers) never leaves the
  vault, and copies are idempotent — already-present files are skipped and
  reported. The progress popup cannot be dismissed while copying (no
  half-copied state; the app never deletes in user storage). Recently-added
  items on Home now open the vault at the item's location instead of
  launching an external application, so everything a file needs happens in
  one place. Verified on the emulator: 16-file album export to a picked
  folder with structure intact, playlist paths resolvable, re-tap reported
  "0 files copied / 16 files were already there"; Android 13+'s own picker
  blocks the Download root (system policy, not a bug).
- **Vector logo (spec v2.2).** The brand mark was regenerated as the Greek
  wordmark in the app's own EB Garamond Medium — "λογο" / "φιλία" on two
  centered lines — shipped as light/dark **VectorDrawables** instead of the
  256 px PNGs: resolution-independent on every density (the old PNG was
  already being upscaled ~1.2× on the emulator), and the launcher's
  adaptive icon picks the vector up automatically (its foreground insets
  the same resource). Palette, user-chosen "Prince revival": Purple Rain
  purple (Pantone PMS 265, `#9063cd`, 4.33:1) in light mode, Rich Gold
  (`#c8b273`, 8.22:1) in dark mode. Generator: `art/gen_logo.py` (HarfBuzz
  shaping + fontTools outlines from the full EB Garamond variable font,
  OFL); the historical rasters stay in `art/` for reference.
- **Storage control (spec §14).** A `⋮` menu on every Vault row offers
  Export; top-level rows also offer Remove; removing writes `sync=off` into the item's new
  structured `.hermes` sidecar first, then deletes the private content.
  The item remains as a greyed row with a **Retrieve** action; tapping it
  turns the row bright cobalt and the menu item into **Cancel retrieval**, so
  the pending download is visible. The next sync redownloads the content —
  no immediate transfer when the flag is flipped — and cancelling before
  then restores the greyed, off-marked tombstone. The `⋮` menu is disabled
  throughout a synchronization. Legacy `.hash` metadata is converted after a
  successful sync.
- **Home recents and landscape (spec v2.7–v2.8).** Up to five "Recently
  retrieved" rows, tunable through `HOME_RECENT_LIMIT` in `ui/UiConfig.kt`;
  tapping one always opens the Vault at its category's top level, so an OST
  no longer lands straight in its track list. Home's four category counts are
  equal-width `OutlinedButton`s (`Books`, `OSTs`, `Documents`, `Others`) that
  open the corresponding category in the Vault, and the Vault's category chips
  follow singular/plural (`Book`/`Books`, `OST`/`OSTs`, `Document`/`Documents`,
  `Other`/`Others`). The tapped recent row is scrolled into view and marked
  once — Material's `primaryContainer` background with matching ink — until
  you navigate away or change that item's state from the dot-menu, so its
  grey/cobalt text becomes visible; tap the Home recent again to bring the
  mark back. Both Home and Sync scroll when vertical space is tight and
  arrange into three columns in landscape so all five recents and all sync
  details stay visible without scrolling.
- **Release 0.0.10 polish (spec v2.9–v2.11).** The application-open trigger
  fires once per process: rotating the phone, returning from the overview
  or another app, or turning the screen off and on no longer starts a
  synchronization, so the manual Sync button is effective the moment you
  return. The one-time Vault reveal marker survives a rotation (still
  cleared by every navigation away or confirmed storage-state change), and
  while the last attempt of the current session failed, the Sync page's
  "Last attempt" line reads in the same failure red as the symbol.
  User-facing copy may no longer contain characters that need escaping —
  phrases are set off by capitalization instead (§8).
- **Release 0.1.0 (spec v2.12).** Standard Android back navigation replaces
  the Vault up-arrow: Back pops one folder level in the Vault, returns Home
  from every other page, and asks before closing the app on Home. Tapping the
  Sync symbol opens a persisted synchronization report — attempt state,
  whether the vault is complete enough to export, live file progress, the
  error and the last success — that survives a restart; while the last
  attempt failed, the bottom-navigation Sync symbol turns red. Sync
  timestamps follow the device locale and 12/24-hour setting. After an
  update, the app clears the old cooldown so the first start verifies the
  vault at once instead of reporting it as never synchronized.
- **Splash screen (spec v2.13).** The launch window now shows the Logophilia
  wordmark in Rich Gold on the launcher-black background instead of a blank
  surface: Android 10/11 use a centred 160 dp layer-list (`splash_background`)
  as the window background, Android 12+ use the system splash-screen
  background and an inset `splash_wordmark` icon; light and night match.
- **Embers light theme (spec v2.13).** Light mode now uses the fixed Embers
  brand light palette instead of dynamic wallpaper colors: Pearled Ivory
  background, warm surface ladder, purple primary and cobalt/copper accents,
  with the Vault's alternating row shade dimmed to `#F8F0E5` so it sits closer
  to ivory. Dark mode was unchanged at that point and is now defined by the
  fixed dark theme below.
- **Settings and theme choice (spec v2.14).** A fourth bottom-navigation
  destination holds the app's persisted preferences. The Appearance card
  chooses Light, Dark or System (default); the resolved theme applies
  immediately to colors, the Home logo and system bar icons, and the choice
  lives in `hermes_settings` and survives restarts.
- **Dark theme (spec v2.15).** Dark mode now uses a fixed brand palette
  instead of dynamic wallpaper colors: jet-black background (`#000000`),
  Pearled Ivory default ink (`#F0E4D2`), Pantone Anthracite alternating Vault
  rows (`#28282D`), and Rich Gold (`#C8B273`) for the Vault highlight row
  (black ink on gold) and primary actions.
- **Automatic sync switch (spec v2.16).** The Settings Behavior card adds a
  binary **Automatic sync** switch, on by default for fresh installs (the
  original behavior). When off, no automatic sync cycle or greeting probe
  runs on app open/foreground or network availability; only manual Sync
  works. The setting persists as `auto_sync_on_start` in `hermes_settings`.
- **Build-type cooldown (spec v2.17).** The sync cooldown now comes from
  `BuildConfig.SYNC_COOLDOWN_SECONDS` in `app/build.gradle.kts`: debug builds
  (emulator testing) use 30 seconds and release builds use five minutes
  (300 seconds); `COOLDOWN_MILLIS` in `sync/SyncEngine.kt` derives from it.
- **Play Store distribution flavors (spec v2.18).** The project now builds
  two variants from one codebase: `website` (self-updating release APK) and
  `play` (AAB for Google Play). The Play flavor removes
  `REQUEST_INSTALL_PACKAGES` and the package-archive query from its manifest,
  filters `.apk` entries out of the validated manifest in the sync cycle
  (case-insensitive), and relies on normal cleanup to remove pre-existing
  packages; the website flavor is unchanged. Both share
  `versionCode`/`versionName`.
- **Release 0.1.1 (spec v2.18).** The first dual-channel release (website APK
  and Play Store AAB), versionCode 12 / versionName 0.1.1. Includes the
  Settings destination (Light/Dark/System theme defaulting to System, and the
  Automatic sync switch defaulting to on), the fixed brand light and dark
  themes, the launch splash, the Play flavor without APK downloads or the
  installer permission, and the 30-second debug / 5-minute release cooldown
  wedge.
