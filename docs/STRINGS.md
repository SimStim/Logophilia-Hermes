# STRINGS — every user-facing string of Hermes

All user-facing copy lives in `app/src/main/res/values/strings.xml`
(SPECIFICATION.md §8, "User-facing copy"). This document lists every string
with where it appears, so wording can be tuned by hand without a session.

## Editing workflow

1. Open `app/src/main/res/values/strings.xml` and change the wording.
   - `%1$s`, `%2$s`, … are placeholders filled by the code; keep them.
   - `<plurals>` entries use `%d`; the count is passed both as the quantity
     selector and as the pattern argument (see `quantityString` in
     `HermesApp.kt`).
   - `…` is a real ellipsis character; keep it.
   - No characters that need escaping: apostrophes, quotes and backslashes
     are banned from every string (SPECIFICATION.md §8). A raw apostrophe
     fails the build with a confusing resource error at a neighboring line;
     set a term off by capitalization instead (the exact label the UI
     shows), or italics where a view renders rich text (none do today).
2. Build and install onto a connected device/emulator:

   ```sh
   ./gradlew installWebsiteDebug
   ```

3. Launch the app (launcher icon "Logophilia Hermes") and check the changed
   wording on screen. `adb logcat -s hermes-sync` shows sync activity if you
   need to trigger states (a real sync needs a validated unmetered network).

Note: `installWebsiteDebug` replaces an installed debug build; a release
build must be uninstalled first (`adb uninstall eu.logophilia.hermes`) because
of the different signing identity.

## Inventory

### Identity

| Name | Value | Where it appears |
|---|---|---|
| `app_name` | Logophilia Hermes | Launcher/system label (AndroidManifest), logo `contentDescription` (Home), About popup title |

### Bottom navigation tabs

| Name | Value | Where it appears |
|---|---|---|
| `tab_home` | Home | Bottom nav label, Home icon description |
| `tab_library` | Vault | Bottom nav label, Library icon description |
| `tab_sync` | Sync | Bottom nav label, Sync icon description |
| `tab_settings` | Settings | Bottom nav label, Settings icon description |

### Settings (§8)

| Name | Value | Where it appears |
|---|---|---|
| `settings_appearance` | Appearance | Settings page section label (rendered uppercase) |
| `settings_theme` | Theme | Settings page theme option heading |
| `settings_theme_light` | Light | Theme radio choice: fixed light theme |
| `settings_theme_dark` | Dark | Theme radio choice: dark theme |
| `settings_theme_system` | System | Theme radio choice: follow the device setting (default) |
| `settings_behavior` | Behavior | Settings page Behavior card section label (rendered uppercase) |
| `settings_auto_sync_title` | Automatic sync | Switch row title (binary switch, default on) |
| `settings_auto_sync_detail` | Synchronize automatically when the app opens or returns to the foreground, on an unmetered network and outside the cooldown. When off, only manual Sync runs. | Switch row explanatory text |

### Content category labels (§8)

| Name | Value | Where it appears |
|---|---|---|
| `category_books` (plurals) | Book / Books | Library filter chips (1 item vs 0 / ≥ 2) |
| `category_music` (plurals) | OST / OSTs | Library filter chips (1 item vs 0 / ≥ 2) |
| `category_documents` (plurals) | Document / Documents | Library filter chips (1 item vs 0 / ≥ 2) |
| `category_other` (plurals) | Other / Others | Library filter chips (1 item vs 0 / ≥ 2) |

### Home (§8)

| Name | Value | Where it appears |
|---|---|---|
| `home_count_books` (plurals) | 1 Book / %d Books | Home category button linking to Vault (Books) |
| `home_count_albums` (plurals) | 1 OST / %d OSTs | Home category button linking to Vault (Music/OSTs) |
| `home_count_documents` (plurals) | 1 Document / %d Documents | Home category button linking to Vault (Documents) |
| `home_count_other` (plurals) | 1 Other / %d Others | Home category button linking to Vault (Others) |
| `home_recently_added` | Recently retrieved | Home recent-items heading |

### Library (§8)

| Name | Value | Where it appears |
|---|---|---|
| `library_empty` | We gaze into that void… | Library list when a category (or browsed directory) is empty — centered horizontally and vertically so it cannot be mistaken for a list row (0.0.6) |

### Opening files with external applications (§7)

| Name | Value | Where it appears |
|---|---|---|
| `open_missing_title` | No app can open this | Missing-handler dialog title |
| `open_missing_with_suggestion` | No application for this file type is installed. %1$s can open it. | Dialog body when a concrete suggestion exists (`%1$s` = app name) |
| `open_missing_generic` | No installed application can open this file. | Generic dialog body — shown whenever no suggestion applies; opening never fails silently (§11: 26) |
| `open_install` | Install %1$s | Dialog button with a direct Play link (`%1$s` = app name) |
| `open_search` | Search the Play Store | Dialog button when no dedicated application is suggested |
| `open_retry` | Retry | Dialog button re-resolving the intent after installation |
| `open_cancel` | Cancel | Dialog dismiss button |
| `open_app_moonreader` | Moon+ Reader | The suggested EPUB reader's name (§7) |
| `open_app_foobar2000` | foobar2000 | The suggested audio player's name (§7, package verified M5) |

### Sync page (§8)

| Name | Value | Where it appears |
|---|---|---|
| `sync_state_idle` | Ready | Sync symbol text before the first attempt, when no attempt is possible |
| `sync_state_cooldown` | Chilling | Sync symbol text while the persisted cooldown gates the button (page) |
| `sync_state_contacting` | Contacting server… | While the manifest request waits (blue) |
| `sync_state_receiving` | Receiving content… | While files are downloading (green animated) |
| `sync_state_committing` | Committing… | While verified files commit / cleanup runs |
| `sync_state_success` | Done | State heading after a successful attempt; the three plurals below stay listed one per line in every state (0.0.6) |
| `sync_count_new` (plurals) | 1 new / %d new | Count line on the Sync page (visible in every state, last successful outcome, 0 before the first outcome, 0.0.6) and in the popup after a successful attempt |
| `sync_count_updated` (plurals) | 1 updated / %d updated | Count line on the Sync page (visible in every state, see `sync_count_new`) and in the popup after a successful attempt |
| `sync_count_removed` (plurals) | 1 retired / %d retired | Count line on the Sync page (visible in every state, see `sync_count_new`) and in the popup after a successful attempt |
| `sync_state_failure` | Sync failed | After a failed attempt (details in the error card below the Sync button) |
| `sync_last_attempt` | Last attempt: %1$s | Sync page (portrait), timestamp of the last attempt — reads in the failure red while the last attempt failed (§8, persisted across restarts) |
| `sync_last_attempt_label` | Last attempt | Sync page (landscape column 3), heading above the timestamp (which reads in the failure red on failure, §8, persisted across restarts) |
| `sync_never_attempted` | Never synced | Sync page before any attempt |
| `sync_cooldown` | Next attempt available in %1$s | Sync page (portrait) and popup while the cooldown runs (`%1$s` = m:ss); the line never disappears (0.0.6) |
| `sync_manual_running` | Manual synchronization running. | The cooldown line's text (portrait and popup) while an attempt is in flight (0.0.6) |
| `sync_manual_available` | Manual synchronization available. | The cooldown line's text (portrait and popup) whenever no timer runs and no attempt is in flight (0.0.6) |
| `sync_manual_label` | Manual sync | Sync page (landscape column 3), heading above the manual-sync status |
| `sync_status_available` | Available | Sync page (landscape column 3), status under `Manual sync` when ready |
| `sync_status_running` | Running | Sync page (landscape column 3), status under `Manual sync` while running |
| `sync_status_cooldown` | Available in %1$s | Sync page (landscape column 3), status under `Manual sync` while cooling down (`%1$s` = m:ss) |
| `sync_manual` | Sync | Manual Sync button |
| `sync_desc_idle` / `sync_desc_running` / `sync_desc_done` / `sync_desc_failed` | Synchronization: … | Sync symbol `contentDescription` (accessibility) |

### Popups

| Name | Value | Where it appears |
|---|---|---|
| `popup_ok` | OK | Popup confirm button |
| `popup_sync_title` | Synchronization | Sync detail popup title |
| `popup_wifi_title` | Server status | Wi-Fi detail popup title |
| `sync_detail_error` | Last error: %1$s | Sync popup error line (`%1$s` = technical detail, see below) |
| `sync_detail_completed` | Synchronization completed at %1$s | Sync popup heading after a successful attempt (`%1$s` = date/time) |
| `sync_detail_failed` | Synchronization failed at %1$s | Sync popup heading after a failed attempt (`%1$s` = date/time) |
| `sync_detail_in_progress` | Synchronization in progress | Sync popup heading while an attempt runs |
| `sync_progress_files` | %1$d of %2$d files | Sync popup live progress while files transfer |
| `sync_progress_current` | Current file: %1$s | Sync popup line under the progress count (`%1$s` = file name) |
| `sync_progress_none` | No files to transfer. | Sync popup when the planned transfer is empty |
| `sync_progress_preparing` | Preparing… | Sync popup before the manifest has been planned |
| `sync_last_success` | Last successful sync: %1$s | Sync popup when the last attempt did not succeed (`%1$s` = date/time) |
| `sync_last_success_never` | No successful synchronization yet. | Sync popup when no attempt has ever succeeded |
| `sync_vault_ready` | The vault is complete and ready to export. | Sync popup verdict after a successful attempt |
| `sync_vault_incomplete` | The vault may be incomplete. Wait for a successful synchronization before exporting. | Sync popup verdict after a failed attempt |
| `sync_vault_running` | The vault is changing. Wait for the synchronization to finish. | Sync popup verdict while an attempt runs |
| `sync_vault_never` | The vault has not been synchronized yet. | Sync popup verdict before the first attempt |
| `exit_title` | Close the app | Back-on-Home exit popup title |
| `exit_message` | Do you want to close Logophilia Hermes? | Back-on-Home exit popup body |
| `exit_yes` | Yes | Exit popup: closes the app |
| `exit_no` | No | Exit popup: dismisses the modal only |

### Wi-Fi indicator (§8)

| Name | Value | Where it appears |
|---|---|---|
| `wifi_desc_neutral` | Server status unknown | Neutral state (before the first probe) |
| `wifi_desc_red` | No unmetered network | Red state description |
| `wifi_desc_amber` | Server offline | Amber state description |
| `wifi_desc_green` | Server online | Green state description |
| `wifi_detail_red` | No unmetered network found. Hermes is frugal. | Red popup text |
| `wifi_detail_amber` | Unmetered network available, but negative server response (%1$s). | Amber popup text (`%1$s` = one of the reasons below) |
| `wifi_detail_green` | Successful server response. | Green popup text |
| `wifi_reason_unreachable` | offline | Amber reason: the greeting request never completed |
| `wifi_reason_auth` | Authentication failure | Amber reason: HTTP 401/403 |
| `wifi_reason_server` | Server error | Amber reason: any other unsuccessful greeting |

### About popup (§8)

Opened by tapping the logophilia logo on Home, and automatically once per
new version on a cold start (first install included).

| Name | Value | Where it appears |
|---|---|---|
| `about_description` | A Logophilia companion app for easy access to the free loot. … (C) 2026 by Eduard Pech. | Popup description (static, ends with the copyright notice) |
| `about_version` | [ %1$s ] | Popup version line |
| `about_latest_features` | Latest features | Popup heading separating the static description from the release notes |
| `about_release_notes` | (1) New Settings tab: choose the Light, Dark or System theme, and turn Automatic sync on or off. (2) New brand themes: a warm Pearled Ivory light theme and a jet-black dark theme with Anthracite rows and Rich Gold highlights. (3) A new launch splash shows the Logophilia wordmark. (4) First release on the Play Store. | Popup block under that heading; rewritten every release (0.1.1: Settings and themes, splash, first Play Store release) |

**Release workflow:** every release rewrites `about_release_notes` by hand
and bumps `versionName` — the popup fires on the version change, so a
forgotten bump means no popup (and the same reason makes some installers
reject an unchanged build over an installed one).

Cutting a release never touches the emulator: **no `installWebsiteDebug`, no
emulator relaunch** — the user verifies the popup and the update on their
physical device. Release verification is static only: both unit test suites
(`testWebsiteDebugUnitTest`, `testPlayDebugUnitTest`),
`assembleWebsiteRelease`, `bundlePlayRelease`, `apksigner verify` and
`aapt2 dump badging` on the website APK, a manifest check that the Play build
has neither `REQUEST_INSTALL_PACKAGES` nor the package-archive query, and
website APK + Play AAB copy + sha256. (Established at the 0.0.10 release,
2026-12-02; extended for the two flavors in 0.1.1.)

### Export to user storage (§13) and storage control (§14)

| Name | Value | Where it appears |
|---|---|---|
| `library_export` | Export | `⋮` menu item on every Library row (§13–14) |
| `library_remove` | Remove | `⋮` menu item for a live Vault item (§14) |
| `library_sync_on` | Retrieve | `⋮` menu item for a greyed marked-off item (§14) |
| `library_cancel_retrieval` | Cancel retrieval | Same `⋮` slot once Retrieve was tapped and the row turned cobalt; flips the flag back off (§14) |
| `library_more` | More options | `⋮` icon `contentDescription` (§14) |
| `library_remove_title` | Remove from the vault | Confirmation dialog title (§14) |
| `library_remove_message` | This item will be removed… download happens during the next synchronization. | Confirmation dialog body: removal + redownload warning (§14) |
| `export_title` | Export a backup | Export popup title |
| `export_running` | Exporting… | Export popup state while copying |
| `export_progress` | %1$d of %2$d files | Export popup progress line (with the current file's name below) |
| `export_done` | Export finished | Export popup state after a successful copy |
| `export_count_copied` | 1 file exported / %d files exported | ICU plural, export popup success block |
| `export_count_already` | 1 file already existed / %d files already existed | ICU plural, export popup success block (idempotent re-copy) |
| `export_error` | Export failed: %1$s | Export popup failure block |
| `export_error_destination` | Destination unavailable | Export failure detail (no folder chosen) |
| `export_error_create` | Cannot create %1$s | Export failure detail (file/folder creation) |
| `export_error_open` | Cannot open %1$s for writing | Export failure detail |
| `export_error_not_folder` | %1$s is not a folder | Export failure detail (name collision) |
| `export_error_incomplete` | Copy incomplete: %1$s | Export failure detail (short copy; the partial document is removed) |

A greyed tombstone's `⋮` reads **Retrieve**; once tapped, its name turns
bright cobalt (`#416392`, the IndicatorBlue in `IndicatorColors.kt`) and the
same slot reads **Cancel retrieval** until the content is back or the request
is cancelled (§14). The whole `⋮` menu is disabled while a synchronization
runs, so neither action can flip the flag mid-flight. The cobalt itself is a
color, not copy, so it stays in code with the other indicator colors.

A running export cannot be dismissed (§13: no half-copied state); the
counts report what the export did, including the skipped already-present
files.

File-format tokens (`sync=on` / `sync=off` in `.hermes` sidecars) and
internal `IOException` messages are not UI copy and stay in code.

## What is deliberately *not* in strings.xml

- **Engine and API diagnostics** (`SyncEngine`, `LogophiliaApi`, `ZipExtractor`
  messages): technical failure details shown as "Last error: …" on the Sync
  page. They are diagnostic output for support, not UI copy; localizing them
  would put resource lookups into the offline engine.
- **Play Store URLs and search terms** (`OpenWith`): URL construction, not
  display copy.
- **File and directory names**: content, sync metadata (`.hash`), categories
  on disk — not shown as copy anywhere.
