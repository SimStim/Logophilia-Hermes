# AGENTS.md — session orientation

Read this first, then `README.md` and `TODO.md`. For any user-facing copy or
string work, read `docs/STRINGS.md` (it also records the release workflow).
Use the relevant sections of `SPECIFICATION.md` as reference; it is long, so
search it rather than reading it whole. `NOTES.md` is the dated session log —
search it rather than reading it whole, and add new entries at the top.
For device work, start the emulator in GUI mode unless it is already running
(see **Emulator startup** below).

## Authority order

Highest first. When two levels disagree, the higher one wins.

1. **What the user says.** The current request is the requirement. It outranks
   this file, every other document, and the current code. If it would break a
   hard safety rule (never store, log or commit the API key or secrets) or
   risk data loss, say so before acting; otherwise follow it. The user also
   knows facts about the product and the account that no file records.
2. **The code and its tests are ground truth for current behaviour.** Docs are
   not. Before changing, fixing or describing behaviour, read the relevant
   Kotlin and the tests that cover it. If prose contradicts the code, trust the
   code, and treat the prose as a stale-doc bug to correct in the same change.
3. **The documentation** (`README.md`, `SPECIFICATION.md`, `CHANGELOG.md`,
   `NOTES.md`, `TODO.md`, `docs/`) records intent, protocol and history. It is
   for orientation and rationale, never a substitute for reading the
   implementation. Dated entries in `NOTES.md` describe what was true when
   written; do not rewrite them as if the change had always existed.

In short: **whatever the user says, then the code, then the docs.** Never
implement a behaviour only because a document says it exists; verify it in the
code first. Prose drifts, code does not.

## Non-negotiables

- **Versions:** do not change `versionCode` or `versionName` unless the user
  explicitly asks to cut a release.
- **Changelog:** once a release has been cut, later changes must go into a new
  version section in `CHANGELOG.md` with a bumped release; never mix them into
  an already-cut version's section.
- **Secrets:** never store, log or commit the API key, `secrets.properties`,
  `keystore.properties`, keystores (`*.jks`, `*.keystore`) or
  `local.properties`. The release keystore lives outside the repository; never
  print key material. `LiveApiTest` and `SyncLiveTest` read `HERMES_API_KEY`
  or the git-ignored `secrets.properties` and skip when no key is present;
  `HERMES_LIVE_SYNC=full` opts into the larger live sync.
- **Battery:** no background sync, polling, workers, foreground services or
  long-lived connections. Network work happens only during a synchronization
  attempt (open, once per process; network available while running; or manual)
  and only over a validated unmetered or temporarily-unmetered connection,
  re-checked before every file commit.
- **Sync policy:** the five-minute cooldown (`COOLDOWN_MILLIS` in
  `sync/SyncEngine.kt`) and the release HTTP timeouts (`LogophiliaApi.kt`,
  15 s connect / 30 s read) are product invariants. Any temporary development
  knob used while testing must be restored before the change is finished.
- **Strings:** every user-facing string lives in `res/values/strings.xml` and
  is inventoried in `docs/STRINGS.md`. No character that needs escaping — no
  apostrophes, quotation marks or backslashes; set terms off by capitalization
  instead (SPECIFICATION.md §8).
- **Emulator:** the emulator is shared with the user and its data — the synced
  vault, sidecars and sync state — is precious. Leave it running between
  edits. Do not uninstall the app or wipe its data; `connectedDebugAndroidTest`
  uninstalls it, so back up first. A debug build cannot be installed over a
  release-signed build without uninstalling; do not uninstall to work around
  that without asking. The working AVD is `medium_phone_36` (API 36), run in
  GUI mode with `-gpu host` (see **Emulator startup** below); the API 37 Play
  Store AVD never boots.
- **Release flow:** cutting a release never touches the emulator — no
  `installWebsiteDebug`, no emulator relaunch. Release verification is static
  only: full unit test suites for both flavors, `assembleWebsiteRelease`,
  `bundlePlayRelease`, `apksigner verify` and `aapt2 dump badging` on the
  website APK, a manifest check that the Play build has neither
  `REQUEST_INSTALL_PACKAGES` nor the package-archive query, and artifact
  copy + sha256; the user verifies on the physical device (see
  `docs/STRINGS.md`).
- **Scope:** keep changes consistent with the surrounding code's structure,
  naming and style. Prefer the smallest change that satisfies the request.

## Build and test

The system Java has no compiler; point `JAVA_HOME` at Android Studio's JDK:

```sh
export PATH="/home/Ed/Android/Sdk/platform-tools:$PATH"   # adb is not on the default PATH
JAVA_HOME=/home/Ed/Android/studio/jbr bash ./gradlew :app:assembleWebsiteDebug
JAVA_HOME=/home/Ed/Android/studio/jbr bash ./gradlew :app:testWebsiteDebugUnitTest
JAVA_HOME=/home/Ed/Android/studio/jbr bash ./gradlew :app:testPlayDebugUnitTest
adb install -r app/build/outputs/apk/website/debug/app-website-debug.apk
```

`gradlew` lacks its executable bit in this checkout, so invoke it through
`bash`. `bash ./gradlew installWebsiteDebug` builds and installs in one step
(the workflow used for string edits). The project has two distribution
flavors (§10): `website` (self-updating APK — the normal development and
emulator flavor) and `play` (AAB for Google Play; no `.apk` downloads or
installer permission). Use `:app:assemblePlayDebug` when checking Play
policy behavior; releases build `:app:assembleWebsiteRelease` and
`:app:bundlePlayRelease`. The JVM unit tests are the whole test suite — there
is no instrumentation test source set — stay offline unless an API key is
available, and should be run for both flavors when touching shared or sync
code. After a behaviour change, verify on the emulator when the change is
visible, and say what was and was not checked.

### Emulator startup

The emulator is shared with the user: check first whether it is already
running and leave it alone if so.

Paths:
- emulator binary: `/home/Ed/Android/Sdk/emulator/emulator`
- adb (not on the default `PATH`): `/home/Ed/Android/Sdk/platform-tools/adb`
- working AVD: `medium_phone_36` (API 36), files in
  `/home/Ed/.android/avd/medium_phone_36.avd`

```sh
export PATH="/home/Ed/Android/Sdk/platform-tools:$PATH"
adb devices   # if emulator-5554 is listed, it is already running — do not relaunch
```

If it is not running, start it in GUI mode on the desktop session
(`DISPLAY=:0`, `WAYLAND_DISPLAY=wayland-1`) in the background — never
`-no-window` — and wait for boot:

```sh
/home/Ed/Android/Sdk/emulator/emulator -avd medium_phone_36 -gpu host &
adb wait-for-device
adb shell getprop sys.boot_completed   # prints 1 when booted
```

Use `adb -s emulator-5554 ...` when more than one device is attached. Do not
pass `-wipe-data` or relaunch a running instance; leave it running when done.

## Keeping docs honest

- If a change alters behaviour, update the document that describes it
  (`SPECIFICATION.md`, `README.md`, `docs/STRINGS.md` as applicable). Add a
  dated entry at the top of `NOTES.md` for non-trivial changes. String changes
  require updating the `docs/STRINGS.md` inventory; a release also rewrites
  `about_release_notes` and bumps the version (see `docs/STRINGS.md`).
- If you find documentation that contradicts the code, fix the documentation
  and mention it in your response. Do not "fix" working code to match stale
  prose.
- If the user states a fact that contradicts the docs, update the docs.
