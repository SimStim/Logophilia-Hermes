# Logophilia Hermes — Specification

**Version 2.18 — 2026-12-18.** Supersedes `design outline.md`,
which is kept for reference only and will be abandoned. v2.18 adds two
distribution flavors: `website` keeps the self-updating APK channel; `play`
is the Android App Bundle for Google Play and filters `.apk` entries out of
the validated manifest in the sync cycle while removing
`REQUEST_INSTALL_PACKAGES` and the package-archive query from its manifest,
so Play builds never download or install app packages. v2.17 moves the sync
cooldown into build configuration (`BuildConfig.SYNC_COOLDOWN_SECONDS` in
`app/build.gradle.kts`): debug/emulator builds use 30 seconds and
release/publication builds use five minutes. v2.16 adds the
Behavior card to Settings with a binary Automatic sync switch (on by default
for fresh installs): when off, neither the app-open trigger nor network
availability starts an automatic synchronization or greeting probe — only the
manual Sync action runs. v2.15 gives dark mode
a fixed brand palette: jet-black background, Pearled Ivory default ink,
Pantone Anthracite alternating Vault rows, and Rich Gold for the Vault
highlight row and primary actions. v2.14 adds the
Settings destination to the bottom navigation with the app's one persisted
preference, the Light/Dark/System theme choice (System by default); the
resolved choice drives the theme, logo and system bar icons immediately. v2.13
adds the launch
splash: the starting window is the launcher-black surface with the centred
Rich Gold wordmark (`splash_background` on Android 10/11,
`windowSplashScreen*` on Android 12+); light mode now uses the Embers brand
light palette (Pearled Ivory background, warm surface ladder), while dark mode
is unchanged. v2.12 adopts standard
Android back navigation — the Vault up-arrow is removed, and Back pops one
folder level in the Vault, returns to Home from every other page, and asks
for confirmation on Home — and turns the Sync popup into a persisted
synchronization report: attempt state, vault-completeness verdict, live file
progress, error, last success and cooldown, all surviving a restart; a failed
attempt also paints the bottom-navigation Sync symbol red. Sync timestamps
follow the system locale, and the popup no longer shows a connection line.
v2.11 colors the Sync
page's "Last attempt" line in the failure red while the current process's
last attempt failed — in-memory, like every sync status. v2.10 bans every
character that needs escaping (apostrophes, quotes, backslashes) from
strings.xml copy — terms are set off by capitalization instead, and italics
are only available where a view actually renders rich text. v2.9 narrows the §4
application-open trigger to once per process: returning from the overview or
another app, a screen off/on, or a rotation no longer attempts — only a
process relaunch does — and corrects §3: the API applies no rate limiting.
v2.8 turns the four
category counts on Home into buttons opening the Vault, restores
`HOME_RECENT_LIMIT` to five rows, makes
portrait Home and Sync vertically scrollable, and arranges both screens into
three scrollable columns in landscape so all five recents and all sync details
fit without scrolling. v2.7 clears the
one-time Vault reveal marker as soon as the revealed row's storage state
changes (Remove confirmed, Retrieve or Cancel retrieval), so its new grey or
cobalt text is visible at once. v2.6 adds the one-time Vault reveal: a
Home "Recently retrieved" tap scrolls the item into view in the category list
and paints that single row with the theme's Material `primaryContainer` /
`onPrimaryContainer` roles; the mark is cleared on any navigation away. v2.5 shortens Home's recently-retrieved
list to three rows (the `HOME_RECENT_LIMIT` knob in `ui/UiConfig.kt`) and makes
every recent tap land at the category's Vault top level — a music album no
longer opens straight into its track list. v2.4 makes a requested retrieval visible:
the greyed tombstone turns bright cobalt (`#416392`) and its ⋮ action becomes
"Cancel retrieval" until the content is back or the request is cancelled. The
⋮ menu is disabled for the whole of a synchronization, so the flag cannot be
flipped while the engine is in flight. v2.3 adds §14, storage control: a
`⋮` menu on Vault rows can remove an item from private storage and mark it
`sync=off` (the item stays in the vault as a greyed tombstone; re-enabling
downloads it again at the next sync), with a one-time `.hash` → `.hermes`
sidecar transition (§6). v2.2 regenerates the brand mark: the
logo is now the Greek wordmark in the app's own EB Garamond Medium as two
centered lines, shipped as VectorDrawables (light/dark ink) — resolution-
independent, launcher included (§ Visual identity). v2.1 adds §13, export to user storage:
a download glyph on every Library row copies the item — a folder with its
whole structure, or a single file — into a destination the system folder
picker asks for on every copy; bookkeeping is never copied and copies are
idempotent. It also folds in the behavior change the export implies: a tap
on a recently-added item opens the vault at the item's location instead of
launching an external application (§8). v2.0 folds in the About merge: the
About page is gone — its content became the info popup ("What's new"),
opened by tapping the logophilia logo on Home and shown automatically once
per new version on a cold start, first installs included (§8). v1.9 folds in the 0.0.6 housekeeping
round: the cooldown timestamp is written when an attempt finishes, not when
it begins (§4), and the UI typography is unified — main text in the body
role, headings in the title-medium role, the label tier in Comfortaa, with
the About name as the single title-large exception (§8).
v1.8 folds in the decision made after
v1.7: within one attempt, the required files download smallest first (§5
Phase C), so the Library populates visibly while the big archives stream.
v1.7 records how the §10 update
channel really behaves on current Android: the installer requires the
source app to declare `REQUEST_INSTALL_PACKAGES` (rejection is silent
otherwise), and the per-app "Install unknown apps" consent is asked once
(§10, §11 criterion 27). v1.6 folded in the decision made after
v1.5: Home's counts include the Other category, where the self-update
package arrives (§8). v1.5 folds in the naming decision made
after v1.4: the launcher keeps the full "Logophilia Hermes" while the About
page shows the short "Hermes" beneath the logophilia logo (§8). v1.4 folds in the API fixes that
landed after v1.3: an empty downloads folder now answers a deliberate empty
manifest with `status: "success"` (§3, §5), and a missing or invalid
`/download` name now answers a real `404` (§3) — the client's defensive
Content-Type sniffing stays in force. v1.3 folded in the decision made after
v1.2: the API delivers key updates through the greeting's `usha` property and
the app adopts and persists them (§3.5), so the app side of greeting-only key
renewal is no longer blocked. v1.2 folded in the decision made after v1.1:
the app identifies itself with the `X-Client` marker that the API exempts
from its browser CORS/Referer gate (§3), replacing the former
development-only `Referer` spoof. v1.1 folded in the decisions made after
v1.0: greeting-only key renewal (§3.5), no `Content-Length` on `/download`
(§3), incremental per-file commit with a per-commit network-gate re-check
(§4, §5), acceptance of temporarily-not-metered networks (§4), indicator
consolidation and a hierarchical Library (§8), image MIME types with a
generic no-handler dialog (§7), bundled fonts and externalized user-facing
strings (§8). Cross-repository follow-ups live in `TODO.md`. The API contract
in §3 was verified against `SimStim/Logophilia-API` at commit `08e1f91`
(the greeting `usha` renewal) plus the empty-manifest and 404 fixes in its
working tree; re-verify if the API changes.

## 1. Purpose and scope

Build a small, native Android application that connects to the existing
Logophilia API (`https://api.logophilia.eu`), downloads the currently available
free content, and keeps the local content synchronized with the server.

It is a convenience tool for discovering and trying newly available content.

It is NOT:

- A permanent media library.
- A general-purpose file manager.
- An EPUB reader, music player, or document editor.
- A replacement for keeping content permanently through the Logophilia website.

Keep the application deliberately simple, compact, reliable, and easy to
maintain. Build the smallest reliable application that accomplishes the
stated purpose; do not add features merely because Android makes them possible.

## 2. Technology and architecture

- Language: Kotlin.
- UI: Jetpack Compose.
- Minimum Android version: Android 10 (API 29). Target SDK: current stable.
- Networking: native Android HTTP networking or OkHttp.
- JSON: Kotlin serialization or equivalent.
- ZIP extraction: built-in Java ZIP utilities.
- External file access: Android Intents and FileProvider.
- Background/lifecycle integration: Android lifecycle APIs and
  ConnectivityManager.

Deliberately absent:

- No bundled networking binaries (curl etc.); Android provides everything.
- No Room/SQLite database. The local filesystem and the API manifest are
  sufficient for synchronization.
- Two user preferences, both in Settings (§8) and persisted in a private
  `SharedPreferences` file (`hermes_settings`): the Light/Dark/System theme
  choice (key `theme`, default System) and the Automatic sync switch (key
  `auto_sync_on_start`, default on — matching the original automatic
  behavior). There are no other preferences and no configurable endpoints or
  keys. The other persisted state in the app is the synchronization journal
  — the `lastSyncAttempt` timestamp (§4), the last attempt record and the
  last success time (§8) — and the greeting-renewed API key (§3.5). The
  journal keeps no history: one attempt record, overwritten by the next
  attempt.
- No Auto Backup: `android:allowBackup="false"`, with matching
  `dataExtractionRules`. A restored months-old vault is worthless when the
  manifest is authoritative; excluding content from backups also keeps
  mtime-based recency (§8) honest.

## 3. API contract

Base URL: `https://api.logophilia.eu`

### Authentication

Every request must include the header `X-Api-key` with the API key currently
in force — the compiled-in key until a greeting renews it (§3.5); a renewed
key is persisted immediately and used for all subsequent calls.

The initial key is compiled into the application (hardcoded). It is a client
credential, not a security measure — it protects against the most casual
misuse only; all content is public. Never log API keys or expose them in
diagnostic messages.

Auth failures: `401` (key missing) and `403` (key invalid), answered as
`{"status":"error","message":"..."}`. A `403` is a plain authentication
failure: report it and stop. No retry loops — a refused key self-heals
through the next greeting (§3.5), which every trigger event performs first
(§4).

### Client marker

Native clients are exempt from the browser-oriented CORS/Referer gate: the
API recognizes the reserved marker header `X-Client: eu.logophilia.hermes`
(exact value) and skips its CORS and Referer checks for such requests. The
marker is not CORS-safelisted, so a web page cannot attach it to a simple
request.

- Every request carries `X-Client: eu.logophilia.hermes` plus the
  informational `X-Client-Version` header (the application version; ignored
  by the server today), both added by a single OkHttp interceptor.
- The client declares what it is instead of impersonating the website: no
  `Origin`, `Referer`, or browser-like `User-Agent` is ever sent.
- Authentication is unchanged: `X-Api-key` is still required with every
  request (§3 Authentication). The API applies no rate limiting.
- Fail-safe: a missing or misspelled marker reverts to the old behavior —
  the API answers `403`, which the app reports as a plain authentication
  failure. No partial states.
- The API sends no CORS response headers to the native client; the app
  ignores any such response headers (native clients never needed them).

### Endpoints

`GET /freeloot` — content manifest. HTTP 200, JSON:

```json
{
  "message": "Here is your free loot!",
  "freeloot": [
    { "name": "The Pitch Science Fiction 2025 OST E55.zip",
      "size": 12345678,
      "sha256": "<64 lowercase hex characters>" }
  ],
  "status": "success"
}
```

- Flat list of files; no subdirectories, categories, or dates.
- `sha256` is computed over the complete file content (server-side `.hash`
  sidecar cache). `size` is in bytes.
- Empty content list: an empty downloads folder is a deliberate empty
  manifest — the server answers `status: "success"` with an empty `freeloot`
  array (API fix, TODO.md). See §5: after validation, obsolete content is
  removed.

`GET /download?fileName=<name>` — one file.

- Response: `application/octet-stream`. The server sends **no**
  `Content-Length` (chunked transfer — found in the M2 live check), so the
  client must not rely on it; the SHA-256 verification is the integrity
  check. No HTTP Range support: interrupted downloads cannot resume and are
  retried in full.
- A missing or invalid `fileName` returns a real `404` with a JSON error
  body (API fix, TODO.md); missing and invalid names share the code, so
  probing the download folder learns nothing. The client still sniffs the
  `Content-Type` defensively: a response whose type is not
  `application/octet-stream` is a failed download, whatever the status —
  that rule now guards against regressions and intermediaries, not against
  the server's former 200-with-error-body answer.

`GET /` — greeting. HTTP 200,
`{"message":"Welcome to Logophilia API.","status":"success"}`. Used as the
server-reachability probe for the Wi-Fi indicator (§8) and as the key-renewal
channel (§3.5): a response to a retired app key additionally carries the
current key under the `usha` property. Like all endpoints it requires the
API key. It is not a synchronization attempt and does not affect the
cooldown (§4).

### Manifest validation (Phase A)

Accept a manifest only if: HTTP 200, body parses as JSON, `status` is
`"success"`, `freeloot` is an array, and every entry has a non-empty `name`
(no path separators, not dot-prefixed), a non-negative `size`, and a 64-character
lowercase hexadecimal `sha256`. Reject malformed, incomplete, or corrupted
responses.

An API error or invalid response must NEVER be interpreted as an empty
content list, and must never delete or modify existing content. An empty
manifest (`freeloot: []`) is valid only when returned with
`status: "success"` — which is exactly what the server now answers for an
empty downloads folder (§3); any non-success status is a failed attempt
that changes nothing locally.

### API key renewal (greeting-only `usha` channel)

The API delivers key updates exclusively through the greeting endpoint. A
retired app key still authenticates on `GET /` — and only there — whose
response then carries the current key under the `usha` property (Sanskrit:
dawn), alongside the regular success fields:

```json
{ "message": "Welcome to Logophilia API.", "status": "success",
  "usha": "CURRENT_APP_KEY" }
```

Every other endpoint keeps the strict key check and answers a retired key
with a plain `403`; no other endpoint ever delivers a replacement key.
Holders of the current app key, of the website key, or of no key at all
receive no `usha`. Rationale: renewal logic lives in one controller instead
of all of them; the website never calls the greeting, so a replacement key
can never be disclosed to web clients by mistake; and the app probes the
greeting on every trigger event anyway, so a fresh key always arrives before
any sync traffic.

App behavior: the greeting probe is the first network step of every trigger
(§4). After every greeting response, if the body contains a `usha` property,
the app overwrites its stored key with that value and persists it
immediately; all subsequent calls use the new key. A blank or non-string
`usha` counts as absent, so it can never blank out the stored key. The key
in force lives in private SharedPreferences ("hermes_api"), separate from
the sync store (§4); key material is never logged (§3). No retry-once rule
exists: a key rotated mid-sync simply fails that attempt, and the next
greeting delivers the new key. Never loop renewals; the existing
greet-first + wait/restart cycle is all the self-healing there is.

## 4. Synchronization policy

### Triggers

The Settings Automatic sync switch (§8) governs every automatic trigger; it
is on by default (fresh installs and existing installations with no stored
value), preserving the original behavior. When on, synchronization is
attempted:

- When the application is opened — once per process: returning from the
  overview or another app, turning the screen off and on, or a rotation
  (which recreates the activity, not the process) does not attempt again. A
  process killed in the background relaunches armed, so a relaunch reads as
  an open. The once-per-process arm is consumed on the first open even if
  the switch is off at that time, so turning the switch on later in the same
  process does not make a later foreground return attempt automatically.
- When a qualifying network (§ Network gate) becomes available while the
  application is running.
- Manually, by the user — obeying the same cooldown (§ Cooldown).

When the switch is off, no synchronization cycle is triggered automatically —
neither on app open/foreground nor on network availability — and the
greeting probe does not run either, since it is the first network step of a
trigger. Only the manual Sync action runs (still obeying the network gate
and cooldown). No periodic background synchronization. No polling;
connectivity changes are detected through Android's native callbacks.

### Network gate

Synchronize only over networks that never bill the user: the active network
must report `NET_CAPABILITY_VALIDATED` and either `NET_CAPABILITY_NOT_METERED`
or `NET_CAPABILITY_TEMPORARILY_NOT_METERED` (API 30+). "Temporarily not
metered" never charges the user, so it qualifies; because it may flip back
to metered mid-transfer, the gate is re-checked before every file commit
(§5). Never download anything over a metered connection. Known accepted
limitation: a hotspot fed by someone else's mobile data still appears
unmetered; no finer client-side signal exists.

If no qualifying network is available, show the existing local library and
skip synchronization.

### Cooldown

The cooldown duration is a build-type wedge in `app/build.gradle.kts`
(`BuildConfig.SYNC_COOLDOWN_SECONDS`): **debug/emulator builds use 30
seconds** for a fast testing loop, and **release/publication builds use five
minutes** (300 seconds) as the shipping politeness policy. `COOLDOWN_MILLIS`
in `sync/SyncEngine.kt` derives from that field; no source edit is needed to
switch between debug and release durations.

The `lastSyncAttempt` timestamp is persisted (SharedPreferences) and
survives application restarts. It is written when an actual synchronization
attempt finishes — success or failure alike — so the cooldown counts from
the end of the attempt: on a slow connection, a new attempt cannot fire the
moment a long one completes. A process killed mid-attempt skips the write;
the next start is then gated only by the single-flight guard.

The engine also writes the attempt journal (§8): an unfinished record when
the attempt really starts, and the completed record — outcome, counts, error
text, finish time — when it ends. A record left unfinished by a killed
process is reported at the next start as a failed attempt (the vault may be
incomplete), without touching the cooldown timestamp.

A new attempt is permitted only if at least the build's cooldown duration
has elapsed since the previous attempt — regardless of the previous
attempt's outcome (success, empty manifest, invalid manifest, download
failure, checksum mismatch, extraction failure, server error, network
interruption). The reason does not matter: in release builds the API gets at
least five minutes of breathing room. The cooldown exists to protect the
server (e.g. after a restart) from request stampedes, not to police users.

One exception: when the application starts and the stored version marker
differs from the running version — an update, or a first install where
there is nothing to clear — the persisted timestamp is cleared once. The
first start of a new version therefore verifies the vault against the
server immediately, even if the previous version finished an attempt
moments earlier. An installation upgraded from a build that predates the
journal is recognized by the empty journal plus the surviving legacy
timestamp, even when the version marker already matches. The journal is
left intact; the verification itself writes
the new record and restarts the cooldown. A manifest match that requires no
downloads is a normal success: the vault is complete and exportable.

Simultaneous lifecycle and connectivity events must never start concurrent
synchronization operations (single-flight).

### Temp discipline

The Temp directory is wiped at the beginning of every synchronization
attempt, whatever the reason. With incremental committing (§5) it only ever
holds the file or extraction currently being processed. Nothing survives
across attempts; a failed attempt keeps only what it already committed.

## 5. Synchronization algorithm

The remote manifest is authoritative. The checksum applies to the complete
original file content; the filename may remain unchanged when content is
updated, so filename comparison alone is insufficient.

### Phase A — Retrieve and validate manifest

Request the content list, handle authentication (§3), parse and validate
(§3 Manifest validation). Do not touch local content before a complete,
valid manifest has been received. In the Play Store flavor, entries whose
names end in `.apk` (case-insensitive) are filtered out after validation and
before Phase B planning (§10); the website flavor keeps them.

### Phase B — Identify required work

For each manifest entry, compare against local content:

- Plain file (not `.zip`): current ⟺ the file exists and its sidecar
  `<name>.hash` (stored in the same directory, containing the known
  checksum) matches the manifest `sha256`. If the sidecar is missing while
  the file exists, hash the file once, write the sidecar, then compare
  (self-heal; in normal operation this never occurs, because sidecars are
  written from the manifest value after a successful download verification).
- ZIP file: current ⟺ the extracted directory (§6) contains a marker file
  named `<sha256>.hash` with the manifest's checksum for that ZIP. The
  marker replaces the original archive, which is never retained after
  successful extraction. A missing marker means the next sync re-downloads
  and re-extracts (self-heal after a crash mid-swap).

### Phase C — Download, verify and commit, file by file

Process the required new or modified files one at a time, smallest first
(§3 `size`; decided v1.8): small files commit within seconds, so the
Library fills visibly from the start of the attempt and small content is
openable while the big archives still stream. The manifest's own order is
irrelevant.

1. Re-check the network gate (§4). If it no longer qualifies, stop the
   attempt: keep everything already committed, delete nothing, mark the
   attempt failed.
2. Download the file completely into Temp.
3. Compute SHA-256 and compare with the manifest; on mismatch, reject the
   file and fail the attempt (no cleanup; committed work retained).
4. Commit the verified file immediately:
   - Plain file: move it from Temp into its final location (atomic rename)
     and write the `.hash` sidecar from the manifest value.
   - ZIP: perform the full ZIP handling of Phase D (extract, swap, marker,
     delete the archive).
5. Continue with the next file.

This verification is the only hashing a synchronization performs; unchanged
content is never re-hashed (§ Phase B). Never overwrite a valid existing file
with an unverified download. Because commits are immediate, a failed attempt
never re-downloads the files it already committed: they match the manifest
and are recognized as unchanged by the next attempt (§ Phase B).

### Phase D — ZIP handling (per file, as part of its commit)

For each new or modified ZIP, within its Phase C commit step:

1. Verify the original ZIP checksum (Phase C step 3).
2. Extract into a Temp directory, preserving the archive's internal
   directory structure.
3. Apply ZIP Slip protection: reject entries that attempt to write outside
   the extraction destination.
4. Apply reasonable limits to extracted size and entry count to prevent
   resource exhaustion.
5. Ensure extraction completes before touching any live directory.
6. Swap: remove the previous version of the extracted directory completely
   (never merge) and move the new directory into its place; write the
   `<sha256>.hash` marker into the new directory root; delete the ZIP. The
   ZIP itself is never retained.

Extraction always completes before any swap, so an interrupted run can only
lose content in the instant of the swap itself; that case self-heals on the
next sync (missing directory or missing marker ⇒ re-download).

### Phase E — Cleanup and completion

Once every required file has been committed (Phase C completed without
failure):

1. Compare the final local content against the authoritative manifest and
   delete obsolete files and extracted directories (including their
   markers) that no longer exist in the manifest.
2. Remove Temp and any leftovers.
3. Mark the synchronization successful.

Deletions happen only after a fully successful attempt. If any download,
verification, extraction, or commit fails — including a network-gate flip
to metered mid-attempt — no obsolete-content cleanup is performed, and the
files already committed in this attempt remain in place. An interrupted
operation must never leave the user with neither the old working version
nor the verified replacement, except for the self-healing crash windows
noted above.

An empty manifest (`status: "success"`, `freeloot: []`) is valid: after
validation, remove all previously synchronized content.

## 6. Local storage and directory structure

Everything lives in private application storage. No external storage
permissions, no user interaction required. The private directory is not
exposed to file managers; files are opened by external applications through
FileProvider (§7). All application-managed content is removed when the app
is uninstalled — intentional.

```text
app-private/
├── Books/       .epub and other book formats
├── Music/       audio files; OST archives extract to Music/<archive basename>/
├── Documents/   .txt, .md, .html, .htm, .pdf
├── Other/       everything else, including ZIPs without "OST"
└── Temp/        ephemeral; wiped at the start of every attempt
```

Classification rules (deterministic, filename/extension based):

| Content | Category |
|---|---|
| `*.zip` with `OST` in the name (pattern: `<publication title> OST<optional>.zip`) | `Music/<archive basename>/` (extracted) |
| `*.zip` without `OST` | `Other/` (until further notice) |
| `.epub` and other book formats | `Books/` |
| audio extensions (`.opus`, `.mp3`, `.flac`, …) | `Music/` |
| `.txt`, `.md`, `.html`, `.htm`, `.pdf` | `Documents/` |
| anything else | `Other/` |

`.hash` sidecars and ZIP markers are internal metadata: never listed in the
UI, never offered to external applications.

Metadata format transition (in progress, §14): sidecars become structured
`<name>.hermes` files — first line the sha256, second line `sync=on` or
`sync=off` — written atomically via a sibling temp + rename. A legacy
one-line `<name>.hash` sidecar is read as `[hash, sync=on]`, so upgrading
changes no behaviour until a `.hermes` file exists for an item. During the
transition both suffixes are hidden from the listing and honoured by the
engine, with `.hermes` taking precedence. After a **successful** sync a
one-time migration converts legacy sidecars (starting at `sync=on`) and
copies extracted archives' markers out to top-level `<basename>.hermes`
tombstones, which survive removal of the directory; it never overwrites
an existing `.hermes` (a user's flag wins). Plain files keep their
in-folder marker while they exist.

## 7. Opening files with external applications

No readers or media players are implemented. Files are handed to installed
applications via Intents, using FileProvider with temporary URI permissions;
private filesystem paths are never exposed.

| File type | Action |
|---|---|
| `.epub` | EPUB reader |
| `.opus`, `.mp3`, `.flac`, … | audio player |
| `.txt` | text viewer/editor |
| `.md` | Markdown viewer/editor |
| `.html`, `.htm` | browser |
| `.pdf` | PDF reader |
| `.jpg`, `.jpeg`, `.png`, `.webp`, `.gif` | image viewer |
| `.apk` | package installer (website flavor; the §10 update channel; absent from Play builds) |
| other | let Android choose |

Use suitable MIME types and content URIs. Do not assume an application is
installed based on its name; use actual intent resolution and handle missing
handlers gracefully: show a concise installation suggestion, provide a direct
Google Play link where an appropriate application exists, and offer to retry
after installation. Suggested suggestions: EPUB → Moon+ Reader (free),
https://play.google.com/store/apps/details?id=com.flyersoft.moonreader ;
audio → foobar2000 for Android (package verified, M5). If no handler exists
and no specific suggestion applies, still show a dialog — a generic "no
application found" message with a store search and a retry. Opening a file
must never fail silently.

## 8. User interface

Compact, clear, visually restrained. The primary purpose is to show
available content and make it easy to open.

### Home

Logophilia logo (bundled assets, § Visual identity) — tappable, it opens the
info popup (§ The info popup) — the Wi-Fi indicator as a
large symbol — the same size as the synchronization symbol on the Sync page —
the four category counts rendered as equal-width `OutlinedButton`s (`1 Book` /
`N Books`, `1 OST` / `N OSTs`, `1 Document` / `N Documents`, `1 Other` /
`N Others`) — each counting all top-level Vault items in its category and
opening that category at its top level in the Vault — and up to five recently
retrieved rows (`HOME_RECENT_LIMIT` in `ui/UiConfig.kt`). Home shows no
separate sync symbol and no colored status circle: sync status lives in the
bottom navigation's animated Sync icon and on the Sync page; each indicator has
exactly one visual home.

"Recently added" is derived from file modification times, newest first, and
lists top-level items only: a new OST album appears once, never as its inner
files (for archive items, the extracted directory's own timestamp is used).
This is sound because synchronization never rewrites files whose checksum
matches the manifest — an mtime only changes when content actually changed
or was first downloaded. Consequences, accepted: on a fresh install
everything is recent; content is excluded from backups (§2) so restores
cannot fake recency. No added dates are stored anywhere.

Tapping a recently-added item opens the Vault at its category's top level,
where the item is listed (§13 gave the vault the one-stop surface for
everything a file needs): files and OST albums alike land there — a music
album no longer drops the user straight into its track list. The Vault then
animates that row into view in a long list and marks just that one row with
the Material 3 `primaryContainer` surface and `onPrimaryContainer` name and ⋮
ink — theme roles, so the contrast is guaranteed by the color scheme in both
light and dark, without a hand-picked accent. The mark overrides the
tombstone colors and the alternating shade. It is deliberately
one-time: any navigation away — another category, a folder level up or down,
or a switch to Home/Sync — clears it, so returning shows the ordinary row;
tapping the Home recent again reveals it anew. It also clears when that row's
own storage state changes (a confirmed Remove, Retrieve or Cancel retrieval),
so the greyed or retrieval-pending text shows through immediately instead of
being masked by the marker. Inside the Vault, a folder tap
still browses one level down (§8 Library). Recently-added items never launch
an external application themselves; the vault's filename tap does.

Home's vertical layout scrolls when height is tight; in landscape
(`maxWidth > maxHeight && maxWidth >= 480.dp`), it splits into three
vertically-scrollable columns — logo and Wi-Fi indicator on the left, the four
category buttons in the middle, and the five recently-retrieved rows on the
right (single-line ellipsis and compact row spacing so all five remain visible
without scrolling).

### Library

Browse locally synchronized content by category: Books, OSTs, Documents,
Others — the chip labels follow singular/plural count (`Book`/`Books`,
`OST`/`OSTs`, `Document`/`Documents`, `Other`/`Others` for 1 vs 0 or ≥ 2
items). The listing is hierarchical: plain files appear as items; each
extracted archive appears as a single item named after the archive basename
without ".zip"; tapping it lists what it contains (`.hash` markers and
sidecars are never listed). Subdirectories inside an archive are browsed the
same way — the standard Android back gesture/button pops one level — and every
display name is the bare
file-system name, never a path: if content is nested five levels deep, the
user taps five times. Opening an item or a contained file launches the
appropriate external application (§7).

Back navigation is the standard Android back gesture/button everywhere:
inside the Vault it first pops one browsed folder level; anywhere else outside
Home it returns to Home; on Home it opens a Yes/No modal asking whether to
close the app — Yes closes it, No (or dismissing the modal) changes nothing else.

### Sync

Current synchronization state, last attempt time, error details, and a
Manual Sync button that is disabled (greyed out) while the cooldown is
running. While the cooldown gates the button, the state line reads
"Chilling" instead of "Ready" — the page and the detail
popup never claim readiness while no attempt is possible. The large
synchronization symbol on this page is the only
color-coded sync indicator in the app; tapping it opens the sync detail
popup. The popup answers the question the page leaves open — whether the
vault is complete enough to export: the attempt state (in progress,
completed at `<timestamp>`, failed at `<timestamp>`, or never synchronized),
a plain-language vault verdict (complete and ready to export / may be
incomplete / changing / not synchronized yet), live file progress while an
attempt runs (files done of total and the current file), the last attempt's
new/updated/retired counts on success, the error on failure, the last
successful synchronization time when the last attempt did not succeed, and
the remaining cooldown. The
attempt record and last-success time are persisted (§2), so the popup
survives a restart; there is no history — each attempt overwrites the
previous record, and an attempt cut off by a killed process reads as failed
at the next start. The bottom navigation's Sync icon plays the rotation
animation while a synchronization runs and stays neutral otherwise — except
that it is painted the failure red while the last attempt failed (never
green on success), pointing the user to the Sync page's detail popup. Like
Home, the vertical layout scrolls
when height is
tight, and landscape (`maxWidth > maxHeight && maxWidth >= 480.dp`) uses three
vertically-scrollable columns: the synchronization symbol and Sync button on
the left, the state heading and new/updated/retired counts in the middle, and
"Last attempt" (timestamp on line 2), "Manual sync" (status/countdown on line 2)
and any failure card on the right. While the last attempt failed, the
"Last attempt" line and its timestamp read in the failure red — the same
`colorScheme.error` the symbol turns — so the outcome is visible at a
glance; because the outcome is part of the persisted journal, the red
survives a restart until the next attempt overwrites the record.

### Settings

The fourth bottom-navigation destination holds the app's persisted user
preferences in two cards. The "Appearance" card shows a **Theme** heading
and three radio choices — **Light** (fixed Embers light palette), **Dark**
(fixed brand dark palette) and **System** (follows the device setting; the
default). Tapping a row applies the theme immediately across the app —
colors, Home logo variant and system bar icon appearance — and persists the
choice in `hermes_settings`; an unknown or absent stored value falls back to
System. The "Behavior" card holds a single binary switch, **Automatic sync**
(default on for fresh installs), which enables or disables automatic
synchronization on app open/foreground and network availability; when off,
no automatic sync cycle (or greeting probe) runs and only manual Sync works
(§4). The switch applies immediately to subsequent triggers and persists as
`auto_sync_on_start` in `hermes_settings`. The page is vertically scrollable
and follows the standard back navigation (non-Home destination: Back returns
to Home).

### The info popup (replaces About)

Application information and version. The popup opens by tapping the
logophilia logo on Home, and the same popup appears automatically once per
new version on a cold start — first installs included. Content, top to
bottom: the full app name "Logophilia Hermes" as the title (the popup does
not repeat the logophilia logo, whose wordmark would make it redundant),
the version line, the static description ending with the copyright notice,
a "Latest features" heading, and the release's latest features — rewritten
by hand for every release,
together with the versionName bump (the popup fires on the change).

Mechanics: a version marker in the app's private storage
(`SharedPreferences`, file `hermes_about`) is compared against the running
`BuildConfig.VERSION_NAME` in `Application.onCreate` — true cold starts
only, never on waking, tab switches or rotations. A mismatch (upgrade or
absent first-install marker) writes the current version immediately and
flags the popup, so it shows at most once per version. The bottom
navigation therefore has four destinations: Home, Library, Sync, Settings.

### Visual identity

The logo is the Greek wordmark "λογο" / "φιλία" on two lines, set in the
app's own **EB Garamond Medium** — upright, centered horizontally and
vertically (v2.2). It ships as two **VectorDrawables** in the user-selected
"Prince revival" palette (v2.2): `app_logo_light.xml` wears Pantone
**PMS 265 purple** (`#9063cd`, the Purple Rain purple — 4.33:1 on white)
for light mode, `app_logo_dark.xml` wears **Rich Gold** (`#c8b273`, 8.22:1
on the dark surface) for dark mode. Generated from the font itself
(HarfBuzz shaping, fontTools outlines — the generator lives in
`art/gen_logo.py`; the full EB Garamond variable font with Greek coverage,
OFL, is needed to regenerate: the bundled copy is the latin subset).
Resolution-independent on every density; the launcher's adaptive icon
insets the light variant, so the launcher picks the vector up
automatically. The historical raster logos from the website remain in
`art/` for reference. The matching variant follows the resolved theme
(selected Light/Dark, or System following the device). No logo is fetched
from the website at runtime.

Launch splash: the app starts on the launcher's black (`#000000`) with the
centred Rich Gold wordmark (`app_logo_dark`). Android 10/11 use
`windowBackground = @drawable/splash_background`, a layer-list of the black
background and the wordmark at 160 dp. Android 12+ use
`windowSplashScreenBackground = @color/ic_launcher_background` and
`windowSplashScreenAnimatedIcon = @drawable/splash_wordmark`, an inset of the
wordmark by 22% on every side so it fits inside the system's circular splash
icon mask without clipping. Both light and night themes show the same splash.

Light theme: the app uses the Embers brand light palette
(`ui/theme/Color.kt`): Pearled Ivory (`#F0E4D2`) background, the warm
`LightSurface` / surface-container ladder, purple primary (`#6F43A8`),
cobalt secondary and copper tertiary, in Material 3 contrast roles. Light
mode no longer derives colors from the system wallpaper. The
`surfaceContainerLowest` role — used for the Vault's alternating row shade —
is dimmed from Embers' `#FFFDF8` to `#F8F0E5`, halfway toward Pearled Ivory,
so the stripes stay distinct without dominating the list.

Dark theme: the app uses a fixed brand dark palette (`ui/theme/Color.kt`),
never dynamic or wallpaper-derived colors: a jet-black background
(`#000000`) with Pearled Ivory (`#F0E4D2`) default text ink; the Vault's
alternating row shade (`surfaceContainerLowest`) is Pantone Anthracite
(`#28282D`); the Vault highlight row (`primaryContainer` / `onPrimaryContainer`)
is Rich Gold (`#C8B273`) with black ink; and primary actions, selected radio
controls and section labels use Rich Gold with black ink (`primary` /
`onPrimary`). Secondary containers (selected Vault chips, the bottom-nav
selection pill) are Anthracite with Pearled Ivory ink; cards and the bottom
navigation use the neutral dark surface ladder (`#111114` / `#1C1C20`);
failure colors use a legible pink/maroon error pair on the black surfaces.

Typography: the app bundles **EB Garamond** (body) and **Comfortaa**
(headings and the label tier — buttons, chips, navigation labels) as
latin-subset variable fonts, with their OFL license files shipped in the
APK. No user-side font installation is involved. Main text renders
uniformly in the body role (`bodyLarge`), headings in the title-medium
role (0.0.6) — the About page's single title-large exception retired with
the page; the info popup's title uses the dialog's default heading role. The
four category chips read one label step down (`labelMedium`) with 4 dp
between them — the compact step that keeps the row on one line on narrow
screens (0.0.6); both are deliberate, documented deviations from the
component defaults.

### Status indicators

Compact graphical indicators instead of lengthy status text.

Wi-Fi indicator (deterministic, via greeting probe `GET /`):

- **Red** — no validated unmetered network. No request is sent at all.
- **Amber** — unmetered network present, but the greeting did not return
  `status: "success"` (unreachable, server error, or auth rejection); tap
  for detail.
- **Green** — greeting answered successfully.
- Neutral placeholder state only before the very first probe.

The probe runs on the trigger events of §4 and is independent of the sync
cooldown. Server reachability is otherwise never synthesized from
synchronization requests alone.

Synchronization indicator (two-arrow circular sync symbol):

- Idle (before the first-ever attempt).
- Blue, static: manifest requested, waiting for the server.
- Green, animated: receiving the manifest or downloading files.
- Green, static: synchronization completed successfully.
- Red: synchronization failed; tap shows the attempt state, the error
  detail, and whether the vault is complete enough to export. The persisted
  record keeps this state across restarts.

The bottom navigation reuses the sync symbol in its neutral role: it rotates
while an attempt runs and is painted the failure red when the last attempt
failed, but never green on success. The red is a pointer to the Sync page's
detail popup.

### User-facing copy

All user-facing strings live in `res/values/strings.xml` — including short
words like "New", "Updated", "Removed" and the category labels. Counts use
ICU `<plurals>` ("1 document" vs "N documents"). The string inventory and
the editing workflow are documented in `docs/STRINGS.md`.

Copy never contains a character that needs escaping — no apostrophes, no
quotation marks, no backslashes: a raw one fails the resource build (aapt2
reports "Invalid unicode escape sequence" against a neighboring line), and
an escaped one (`\'`) defeats hand editing. Terms are set off by
capitalization alone — the exact label as the UI renders it (Contacting
server…) — never by quotes; italics are only possible where a view
actually renders rich text, which none do today.

## 9. Error handling and reliability

The application must handle: no unmetered network; network without internet
access; API server unavailable; API authentication errors; API key renewal
(once implemented); malformed JSON; invalid or incomplete manifests;
interrupted downloads; SHA-256 mismatches; ZIP extraction failures;
insufficient storage; missing external applications; interrupted application
execution.

Invariants:

- Existing valid local content must remain usable offline.
- Never delete local content merely because an API request failed.
- Never overwrite valid content with an unverified file.
- Never run simultaneous synchronization operations.
- Respect the cooldown in every failure scenario.

## 10. Distribution and release

Two distribution channels are built from the same codebase with Gradle
product flavors (`flavorDimensions += "distribution"` in
`app/build.gradle.kts`), sharing `applicationId`, `versionCode` and
`versionName`:

- **website** — signed release APK (`assembleWebsiteRelease`) for the website
  download and the free-loot manifest self-update channel.
- **play** — Android App Bundle (`bundlePlayRelease`) for Google Play;
  `BuildConfig.PLAY_BUILD = true`.

Play Store policy forbids an app distributed through Google Play from
downloading or installing packages from outside the store. The flavors differ
only in distribution policy:

- The Play manifest overlay (`src/play/AndroidManifest.xml`) removes
  `REQUEST_INSTALL_PACKAGES` and the package-archive `<queries>` intent;
  Play builds never hand packages to an installer.
- In the sync cycle, the Play build filters `.apk` entries out of the
  validated manifest (case-insensitive) before Phase B planning, so no
  package is ever requested; normal Phase E cleanup removes any package
  already present in the vault after the next successful sync. The website
  build keeps `.apk` handling unchanged (`OpenWith` is not changed).

Artifact naming and signing: the two artifacts share the same version
number; one is an `.apk` and the other an `.aab`, so the release process may
stage both with the same base name and extension alone distinguishes them.
Play App Signing may re-sign the installed Play app with Google's app
signing key, while the website APK stays signed with the release keystore
named in `keystore.properties`. Android permits an in-place update only with
the same `applicationId`, versionCode rules and signing certificate; if the
Play and website certificates differ, moving between channels requires an
uninstall and reinstall (the vault re-downloads; app-private preferences
reset). Play requires an AAB for new apps and updates.

Website update channel (website APK build only, deliberate, no automatic
updater): a new release APK is published as free loot — dropped into the
API's downloads folder, it enters the manifest like any content file and is
synchronized into every installed website-build app's Library (§5).
Installing it is one tap: `.apk` maps to
`application/vnd.android.package-archive`, and ACTION_VIEW hands the
package to Android's installer (§7); the signature must match the release
keystore. The website manifest declares `REQUEST_INSTALL_PACKAGES` — modern
installers reject the handoff silently without it (found and fixed
on-device, v1.7) — and the user still confirms every install: the first tap
asks for the per-app "Install unknown apps" consent ("Allow from this
source"), later taps go straight to the confirmation dialog. The update is
never silent. The Play variant removes that permission and the
package-archive query. versionCode must increase with every published
package: Android refuses downgrades at install-commit, and the installer's
wording for that refusal is generic ("App not installed as package appears
to be invalid.") — not a sign of a broken file. The bootstrap is inherently
out-of-band: an install old enough to predate the opening cannot install
its own successor. Consequences, accepted: versioned file names keep
releases distinguishable, and removing an old package from the server
removes it from the Libraries at the next successful sync (§5).

## 11. Acceptance criteria

1. Fresh install, valid API key, unmetered network: retrieves and displays
   the content list.
2. Missing files: downloaded and verified.
3. Existing file with matching sidecar checksum: not downloaded again.
4. Existing filename with different checksum: downloaded, verified,
   replaced — plain file and extracted ZIP directory alike, marker updated.
5. Interrupted download: previously committed files remain; nothing is
   deleted; the interrupted file is discarded with Temp.
6. Invalid checksum: downloaded file rejected; attempt fails; already-
   committed files remain.
7. ZIP download: verified, safely extracted into the correct category
   directory, marker written, original ZIP deleted.
8. Interrupted ZIP extraction: previous working directory preserved.
9. File removed from the server: removed locally after a successful sync.
10. Corrupted manifest: all existing content preserved.
11. Server unavailable: content preserved; Wi-Fi indicator amber.
12. App reopened within the cooldown (five minutes in release builds, 30
    seconds in debug builds): no synchronization attempt (the greeting
    status probe is permitted; no manifest or download requests).
13. App reopened after the cooldown: synchronization is attempted.
14. No unmetered network: no synchronization; indicator red.
15. Unmetered network returns while the app is open: synchronization starts
    if the cooldown permits.
16. Expired API key: the greeting probe delivers the replacement (`usha`,
    §3.5), it is stored, and the subsequent requests succeed. *(Testable:
    the greeting-only renewal is live on the API.)*
17. Unrecognized/revoked API key: authentication failure reported, no
    endless retries.
18. EPUB without an installed reader: Moon+ Reader installation offered.
19. Audio without an installed player: suitable installation suggestion.
20. Appearance follows the selected theme (System by default) in both light
    and dark, including logo selection; the choice persists across restarts.
21. All synchronized content remains available offline.
22. No downloads over metered connections under any circumstances.
23. ZIP marker matches the manifest checksum: no re-download and no
    re-extraction of that archive.
24. `.hash` sidecars and markers are never visible in the UI; PDFs open
    from Documents; non-OST ZIPs land in Other.
25. Files committed before a mid-attempt failure (including a network-gate
    flip to metered) remain installed and are not re-downloaded by the next
    attempt.
26. An image file opens in a viewer or shows the generic "no application
    found" dialog; opening a file never fails silently.
27. The app package delivered through the manifest opens Android's package
    installer (the §10 update channel, website flavor); the first install
    asks for the per-app "Install unknown apps" consent, later installs go
    straight to the confirmation; after an install, content, the persisted
    API key, and the cooldown survive. *(Verified end-to-end on the emulator,
    including consent and install; the on-device repetition comes with the
    first real update.)*
28. Tapping the Sync symbol opens the sync detail popup: the last attempt
    (in progress / completed at / failed at / never), live file progress
    while running, the last successful synchronization, and a plain
    statement whether the vault is complete enough to export. The attempt
    record survives a restart, and an attempt cut off by a killed process
    reads as failed at the next start.
29. Automatic sync defaults on for a fresh install; with the switch off, app
    open and network-available triggers perform no synchronization or
    greeting probe, only manual Sync works, and the switch survives a
    restart.
30. The Play build filters `.apk` entries from the validated manifest
    (case-insensitive), never downloads packages, removes pre-existing
    packages after a successful sync, and its merged manifest declares
    neither `REQUEST_INSTALL_PACKAGES` nor the package-archive query; the
    website build keeps the self-update channel unchanged.

## 12. Development instructions

1. Inspect the API implementation and documentation (done; §3 records the
   verified contract).
2. Verify the foobar2000 Play Store package and link before implementing
   installation suggestions.
3. Check the target Android SDK and current recommended Android APIs.
4. Create a clean, independent Android project; copy `art/` logos into the
   resource directories.
5. Implement incrementally, but deliver a complete working application:
   complete source code, Gradle build configuration, manifest and resources,
   FileProvider configuration, build instructions, reproducible debug APK,
   release-build configuration, and a concise README (exists).

## 13. Export to user storage

Vault content is private to the app (§6) — bundled playlists cannot resolve
from inside the vault (their relative paths are meaningless to an external
player receiving only the playlist file), and a user may want an EPUB to
outlive the app. Export copies content out to where the user chooses.

The affordance is an Export action in the `⋮` menu of every Library row —
top-level items and plain files/folders inside extracted albums — so a
single track can be saved as well as a whole album. Tapping the file name
keeps its existing behavior (§7: open with handlers).

- **Destination:** the system folder picker (`ACTION_OPEN_DOCUMENT_TREE`)
  asks on every copy; nothing is remembered and no permission is held
  between copies. On Android 13+ the picker itself
  blocks whole top-level locations such as the Download root — the user
  picks a concrete folder, which the picker's own dialog confirms with a
  one-time access grant for the copy.
- **A folder item copies whole:** the destination receives a folder named
  after the item, with the nested structure exactly as the Library lists
  it — relative paths preserved, so bundled playlists resolve in user
  land.
- **A file item copies as that file** into the chosen destination.
- **Bookkeeping never leaves the vault:** the copy plan derives from the
  same rules the listing uses (§6, §11: 24) — `.hash` sidecars and ZIP
  markers are not copied; what the Library shows is what arrives.
- **Idempotent like the sync (§5):** a file that already exists at the
  destination is skipped and reported; an interrupted copy completes on
  the next tap to the same destination.
- **Progress, no cancel:** the popup shows the file count and the current
  file while copying and cannot be dismissed until it finishes — there is
  no half-copied state the user could abandon, and the app never deletes
  anything in user storage. Failures (disk full, provider errors) surface
  like the sync failure detail. Large archives (hundreds of MB) make the
  visible progress essential.
- No special case for the self-update package: a top-level `.apk` is a
  plain file like any other.

## 14. Storage control

The user can stop synchronizing an item to free private storage (the
storage controls live in the vault rows).

- **Control:** a trailing `⋮` menu on every Vault row offers Export (§13);
  top-level rows also offer Remove. Marked-off items are greyed with
  Material's 38% disabled-content alpha and offer **Retrieve**; once that is
  tapped the row turns bright cobalt (`#416392`, the IndicatorBlue used for a
  pending sync) and the same menu offers **Cancel retrieval**. Rows inside an
  extracted archive offer Export only — only manifest items can be marked off.
  The menu is disabled for the whole of a synchronization: the `⋮` button,
  the popup's expansion and every menu item are all gated on `status.running`,
  and a menu already open when a run begins is closed at once, so neither a
  retrieve nor a cancel can change the flag mid-flight.
  The right-aligned menu opens just to the LEFT of the icon column so the
  next rows' icons stay reachable: switching menus is one tap, and the
  non-focusable popup is not modal. Rows alternate mildly between the
  theme's `surface` and `surfaceContainerLowest` tones so short names stay
  visually tied to their trailing action.
- **Marking off:** an OK/Cancel dialog warns that the content will be
  removed from the vault and that switching sync back on will redownload
  it at the next synchronization. On OK the `sync=off` flag is written
  into the item's `.hermes` sidecar FIRST — the sidecar is created from
  the existing hash, legacy sidecar or marker where needed — then the
  file or extracted folder is deleted. Cancel changes nothing in the
  vault or the sidecar. Only private-vault content is removed: files
  already exported to user storage (§13) are never touched.
- **Synchronization:** Phase B checks the flag before currency — an off
  item is never downloaded, and while off its stored hash follows the
  manifest so the tombstone stays current. Archive in-folder markers are
  untouched; only the top-level tombstone advances.
- **Re-enabling:** Retrieve flips the flag to `on` only — no immediate
  download. The row turns cobalt at once so the request has visible feedback;
  the next successful sync sees the missing content and downloads the
  then-current version, so a hasty on/off/on costs nothing but one later
  sync. The re-download is reported as an **update**, not a new file (the
  item was already known from its sidecar). **Cancel retrieval** flips the
  flag back to `off` while the content is still absent: the greyed tombstone
  returns, the cobalt clears and no download is queued. Both actions only
  rewrite the existing hash plus the flag; neither touches content.
- **Tombstones:** marked-off items remain in the category listing under their
  clean item name (never the `.hermes` suffix) — grey while off, cobalt while
  a retrieval is pending — still officially in the vault, unlike content
  rotated out by Phase E. The color is recorded when the listing is read off
  the main thread, never re-read during composition. Plain files use `<name>.hermes` beside them; archives
  use a top-level `<basename>.hermes` copied from the in-folder marker so
  the state survives removal of the directory.

Do not use mock API responses in the finished application. Do not leave TODO
placeholders for essential functionality. Do not silently omit error
handling or security safeguards. Prefer simple, readable, maintainable code
over clever abstractions. Test against the real API wherever possible; if
credentials or device access are unavailable, clearly identify what remains
untested rather than claiming success.

**Guiding principle: build the smallest reliable application that
accomplishes the stated purpose.**
