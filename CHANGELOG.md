# Changelog

All notable changes to **Logophilia Hermes**. Format loosely follows
[Keep a Changelog](https://keepachangelog.com/). The pending changes below
ship together as the **0.0.5 → 0.0.6** update; single
modifications are not released.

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
