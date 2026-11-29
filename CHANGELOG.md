# Changelog

All notable changes to **Logophilia Hermes**. Format loosely follows
[Keep a Changelog](https://keepachangelog.com/). The pending changes below
ship together as the **0.0.5 → 0.0.6** update (see `changes.txt`); single
modifications are not released.

## Unreleased — 0.0.6

### Added

- **"What's new" popup with the About content** — the former About tab is
  now an info popup: the full app name, the version line, the static
  description with the copyright notice, and a hand-rewritten
  "latest features" block for every release. It opens by tapping the
  Logophilia logo on Home, and appears automatically once per new version
  on a cold start (first installs included; never shown again for the
  same version).
- **Export to user storage (spec §13).** A download glyph on every Vault
  row — files and folders at any depth — copies the item out of the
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

### Fixed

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
