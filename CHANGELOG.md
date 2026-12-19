# Changelog

All notable changes to **Logophilia Hermes**. Format loosely follows
[Keep a Changelog](https://keepachangelog.com/). The 0.1.1 release below
ships the **0.1.0 → 0.1.1** update; single modifications are not released.

## 0.1.1 — 2026-12-18

### Added

- **Settings destination and theme choice (§8).** A fourth bottom-navigation
  tab opens Settings. Its Appearance card chooses **Light**, **Dark** or
  **System** (the default), applies the choice immediately to the app colors,
  Home logo variant and system bar icon appearance, and persists it in
  `hermes_settings` across restarts.

- **Automatic sync switch (§4, §8).** The Settings Behavior card adds a
  binary **Automatic sync** switch, on by default for fresh installs
  (preserving the original behavior). When off, no synchronization cycle is
  triggered automatically on app open/foreground or network availability, and
  the greeting probe does not run either — only the manual Sync action works.
  The choice persists as `auto_sync_on_start` in `hermes_settings` and
  survives restarts.

- **Launch splash screen (§8).** The starting window now shows the Logophilia
  wordmark in Rich Gold on the launcher-black background. Android 10/11 use a
  centred 160 dp layer-list (`splash_background`), while Android 12+ use the
  system splash-screen background and an inset `splash_wordmark` icon; light
  and night themes show the same splash.

### Changed

- **Fixed brand light theme (§8).** Light mode now uses the Embers brand
  light palette instead of dynamic wallpaper-derived Material 3 colors:
  Pearled Ivory (`#F0E4D2`) background, the warm surface ladder, purple
  primary (`#6F43A8`), cobalt secondary and copper tertiary. The Vault's
  alternating row shade is dimmed to `#F8F0E5` so it sits closer to the ivory
  background while remaining easy to follow.

- **Fixed brand dark theme (§8).** Dark mode now uses a fixed palette instead
  of dynamic wallpaper colors: jet-black background (`#000000`), Pearled
  Ivory default text ink (`#F0E4D2`), Pantone Anthracite (`#28282D`)
  alternating Vault rows, and Rich Gold (`#C8B273`) for the Vault highlight
  row (with black ink) and primary actions. Selected chips and the
  bottom-navigation pill use Anthracite with Pearled Ivory ink; cards, the
  navigation bar and dialogs use neutral near-black surfaces.

- **Build-type sync cooldown.** Release/publication builds keep the
  five-minute cooldown, while debug/emulator builds now use a 30-second
  cooldown via `BuildConfig.SYNC_COOLDOWN_SECONDS` in `app/build.gradle.kts`
  (`COOLDOWN_MILLIS` derives from it), so testing no longer needs a source
  edit between debug and release.

## 0.1.0 — 2026-12-13

### Added

- **Standard Android back navigation (§8).** The Vault's up-arrow is gone.
  The system back gesture/button now does the expected thing everywhere:
  inside the Vault it pops one browsed folder level, on any other tab it
  returns to Home, and on Home it opens a Yes/No confirmation before closing
  the app. No (or dismissing the confirmation) leaves everything untouched.

- **The Sync symbol opens a detailed synchronization report (§8).** The
  popup now answers whether the vault is complete enough to export: the
  attempt state (in progress, completed at, failed at, or never), live file
  progress with the current file name, the last attempt's new/updated/retired
  counts on success, the error on failure, the last successful synchronization
  when the latest attempt failed, and the remaining cooldown. The attempt
  record and last-success time are persisted, so the report — and the Sync
  page's failure-red timestamp — survive a restart. An attempt cut off by a
  killed process reads as failed at the next start. There is no history:
  each attempt overwrites the previous record.

- **A failed attempt paints the bottom-navigation Sync symbol red** until the
  next attempt, pointing to the Sync page details. Success never turns it
  green; it keeps the existing rotation animation while an attempt runs.

### Changed

- **Sync timestamps follow the device.** The date and time use the system
  locale and the system 12/24-hour setting instead of a hard-coded pattern.

- **The Sync popup no longer repeats a connection status line.** Connectivity
  stays on Home's Wi-Fi symbol, and every main body line in the popup uses
  the same body text size.

### Fixed

- **An update no longer reports a complete vault as never synchronized
  (§4, §8).** The persisted cooldown used to survive a version change, so
  the first start of 0.1.0 could skip its manifest check and the new journal
  had nothing to show. A version change now clears the cooldown once; the
  first start verifies the vault immediately, and a manifest match that
  requires no downloads records a normal success.

## 0.0.10 — 2026-12-02

### Added

- **Calmer UX and reduced latency on return (§4).** The application-open
  trigger now fires once per process: rotating the device, returning from
  the overview or another application, or turning the screen off and on no
  longer starts a synchronization attempt. Those transitions used to flash
  the blue "Contacting server…" state and, outside the cooldown, run a real
  attempt — flipping the state heading, re-reading the Vault on every phase
  signal and swallowing an immediate manual Sync tap (single-flight). The
  app now stays quiet through those transitions and the manual Sync button
  is effective the moment you return. A process killed in the background
  relaunches armed, so a relaunch still counts as an open; the
  network-availability and manual triggers are unchanged.

### Changed

- **The one-time Vault reveal marker survives a rotation (§8).** Turning the
  phone or otherwise changing the aspect ratio used to clear the marker on
  the row revealed from a Home "Recently retrieved" tap; it now persists
  across the activity recreation and the row is scrolled back into view.
  Nothing else changes: every navigation away — another category, a folder
  level, a tab switch — and every confirmed storage-state change on the row
  still clears it at once, and tapping the Home recent again re-reveals it.

- **A failed attempt colors the timestamp (§8).** While the last attempt of
  the current session failed, the "Last attempt" line on the Sync page reads
  in the same failure red as the symbol, so the outcome is visible at a
  glance right next to the time. The red follows the session — like the
  failure card, it clears when the process restarts — while the timestamp
  itself stays persisted exactly as before.

## 0.0.9 — 2026-12-01

### Added

- **Landscape mode: three columns on Home and Sync (§8).** In landscape
  (`maxWidth > maxHeight && maxWidth >= 480.dp`), both screens arrange into
  three vertically-scrollable columns so everything fits without scrolling on
  phone screens: Home puts logo + Wi-Fi | category count buttons | five
  recently-retrieved items (single-line ellipsis, compact 8 dp row padding);
  Sync puts the sync glyph + button | state heading + new/updated/retired
  counts | two-line "Last attempt" and "Manual sync" status + any failure card.
- **The four category counts on Home are buttons.** They render as
  uniform-width `OutlinedButton`s (`1 Book`/`N Books`, `1 OST`/`N OSTs`,
  `1 Document`/`N Documents`, `1 Other`/`N Others`), each opening that
  category's top level in the Vault; `LibraryContent.counts` counts all
  top-level Vault rows in `Music` (matching `Books`, `Documents`, and
  `Other`, including marked-off tombstones).

### Changed

- **Home now shows up to five recently retrieved items.** `HOME_RECENT_LIMIT`
  in `ui/UiConfig.kt` is restored to 5.
- **Consistent category naming and singular/plural labels across Home and
  Vault.** `Music`/`albums` and `Other`/`other item` are now `OST`/`OSTs` and
  `Other`/`Others` on both screens, and the Vault's category chips adapt to
  the item count (`Book`/`Books`, `OST`/`OSTs`, `Document`/`Documents`,
  `Other`/`Others` for 1 vs 0 or ≥ 2 items).

### Fixed

- **Vertical scrolling on Home and Sync (§8).** Portrait Home and Sync (plus
  the Sync and About popups) scroll vertically so large font scales or short
  viewports never clip.

## 0.0.8 — 2026-12-01

### Fixed

- **Changing the state of a revealed Vault row now shows its new colors.**
  The one-time Home-recent marker used to survive Remove, Retrieve and Cancel
  retrieval: the menus changed as expected, but the marker's background and
  ink kept hiding the greyed or cobalt text. The mark is now dropped when
  that row's storage state actually changes — on Remove *confirmation* (not
  on a cancelled dialog), and on either retrieval flag flip.

## 0.0.7 — 2026-11-29

### Added

- **One-time reveal marker for "Recently retrieved" taps (§8).** The Vault
  animates the tapped row into view even in a long category list and paints
  that one row with Material 3's `primaryContainer` background and matching
  `onPrimaryContainer` ink for the name and ⋮ control, so the contrast holds
  in both light and dark themes. Leaving the view — another category, a folder
  level up or down, or a switch to Home/Sync — clears the mark; tap the Home
  recent again to reveal it anew.

### Fixed

- **Home's "Recently retrieved" list now shows three rows, not five (§8).**
  The count is a `HOME_RECENT_LIMIT` knob in the new `ui/UiConfig.kt`, so it
  can be tuned by hand and reinstalled without touching the listing code.
- **Every "Recently retrieved" tap now opens the Vault at the category's top
  level.** A music album no longer jumps straight into its track list; the
  album is listed at the top level like every other recent item, and a folder
  tap there still browses one level down.
- **Retrieving a marked-off item now gives immediate feedback (§14).** The
  greyed row turns bright cobalt (`#416392`) as soon as Retrieve is tapped,
  and the same ⋮ menu changes to **Cancel retrieval**. Cancelling puts the
  item back to "not present, `sync=off`, greyed" — neither action starts a
  transfer; the redownload still happens at the next sync.
- **The Vault ⋮ menu is now disabled for the whole of a synchronization.**
  The button was already gated on `status.running`, but a menu opened just
  before a background trigger could stay on screen and tappable: it is now
  closed the moment a run begins, its popup is not expanded while one runs,
  and every menu item is explicitly disabled too — so a retrieval cannot be
  cancelled mid-flight.

## 0.0.6 — 2026-11-29

### Added

- **"What's new" popup with the About content** — the former About tab is
  now an info popup: the full app name, the version line, the static
  description with the copyright notice, and a hand-rewritten
  "latest features" block for every release. It opens by tapping the
  Logophilia logo on Home, and appears automatically once per new version
  on a cold start (first installs included; never shown again for the
  same version).
- **Export to user storage (spec §13).** An Export action in every Vault
  row's `⋮` menu — files and folders at any depth — copies the item out of the
  private vault: the system folder picker asks for the destination on
  every copy, a folder copies with its whole nested structure (so bundled
  playlists finally resolve in user land), a file copies as that file.
  Bookkeeping (`.hash` sidecars, ZIP markers) never leaves the vault;
  copies are idempotent (already-present files are skipped and reported);
  the progress popup cannot be dismissed mid-copy, so no half-copied
  state is left behind.

### Changed

- **Streamlined typography** (0.0.6 housekeeping): all main text renders
  in one size (`bodyLarge`, 16 sp), headings in `titleMedium`, the label
  tier (buttons, chips, navigation labels) in Comfortaa — the app reads
  calmer and less noisy.
- **No more flicker** (0.0.6 housekeeping): Home, Vault and Sync print a
  fixed skeleton in every state — the Home counts are seeded with zeros
  before the first vault read, the Vault prints nothing while it reads
  and centers its empty message, and the Sync page keeps its
  new/updated/retired counts, the last-attempt line and the cooldown line
  on screen through running, success, failure and cooldown, so no strings
  pop in or out while a synchronization runs.
- **Bottom navigation is three tabs**: Home, Vault, Sync — the About
  content moved into the popup.
- **Recently-added items open the vault** at the item's location instead
  of launching an external application — the vault is the one place where
  everything a file needs (opening, exporting) happens.
- **Vector logo in the "Prince revival" palette.** The wordmark
  ("λογο" / "φιλία", two centered lines) is set in the app's own EB
  Garamond Medium and ships as resolution-independent VectorDrawables:
  Pantone PMS 265 purple (`#9063cd`, the Purple Rain purple) in light
  mode, Rich Gold (`#c8b273`) in dark mode. The launcher icon is
  deterministic **gold on black**, which reads best on any wallpaper.
- **Compact category chips**: labels one label step down (`labelMedium`)
  with 4 dp between chips, so all four fit on one line on real screens.

- **Storage control (spec §14).** A `⋮` menu on every Vault row offers
  **Export**; top-level rows also offer **Remove**; Remove warns that the content will be
  deleted from the vault and redownloaded on the next sync after
  re-enabling. Removed items stay in the listing as greyed rows with a
  **Sync on** action; switching on never starts an immediate download.
  Legacy `.hash` metadata is converted to structured `.hermes` sidecars
  after a successful sync; off items are never downloaded and their
  stored hash follows the manifest. Only private-vault content is removed
  — exported copies in user storage are untouched.

### Fixed

- Vault rows now inset the name 20 dp on the left and nothing on the
  right (the ⋮ button already insets its glyph), so the list block lines
  up with the chips above instead of sitting left of them.
- The What's-new popup gained a "Latest features" heading to separate the
  static description from the release notes.
- A short or failed export copy no longer leaves a truncated file that
  later counts as "already existed" — only the document created by that
  export is removed; completed files stay and a re-tap finishes the job.
- Sync timing restored for release: a five-minute cooldown and 15 s connect
  / 30 s read network timeouts (the 5 s values were development knobs).
- The Library's bulky back arrow was replaced by a smaller, centered up
  arrow (24 dp glyph in a 48 dp IconButton — same touch target, less ink).
- The Vault's `⋮` menu now opens beside its icon instead of at the far
  left, is non-modal, and can be switched to another row in one tap; mild
  alternating row surfaces make short filenames easier to associate with
  their action.
- A marked-off item awaiting redownload no longer shows its `.hermes`
  sidecar extension in the Vault listing — it keeps a clean, greyed name
  until the content returns.
- Touch targets meet the 48 dp Material minimum: recently-added rows and
  the Library back arrow were below it; the back arrow is now a control
  sized to its glyph instead of a full-width row (mis-taps no longer
  navigate back by accident).
- Every spacing in the app follows the 4 dp baseline grid.
- The cooldown timestamp is written when an attempt finishes, not when
  it begins (§4).

## 0.0.5 — initial official release

- The initial release is capable of self-healing.
- We'll take everything else from here.
