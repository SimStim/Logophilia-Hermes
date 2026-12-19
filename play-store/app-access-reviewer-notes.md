# App access and reviewer notes

## App access declaration in Play Console

- **All functionality in this app is available without special access** —
  select this option.
- **No login or account is required.** There are no test credentials to
  provide.

## Reviewer instructions (paste into "Instructions" if there is a notes field)

> Logophilia Hermes has no account, login or paywall. On first launch it
> opens on the Home screen. With a validated unmetered connection (normally
> Wi-Fi), it automatically fetches the public Logophilia free-loot catalogue
> and displays the contents in the Home counts, the Vault and the Sync page.
>
> To verify synchronization:
> 1. Connect the test device to Wi-Fi (unmetered/validated network).
> 2. Open the app. The first synchronization may start automatically; if a
>    cooldown is active, wait for the countdown on the Sync tab or ensure
>    "Automatic sync" is on in Settings.
> 3. Open the Vault tab to browse Books, OSTs, Documents and Others. Tap a
>    file to pass it to an installed viewer/player; if none is installed the
>    app shows a Google Play suggestion or search.
> 4. Open the Sync tab and tap the Sync symbol to see the synchronization
>    report (last attempt, vault completeness, progress and cooldown).
> 5. Open Settings to switch the Light/Dark/System theme and toggle
>    Automatic sync.
>
> Hermes never downloads over metered connections; if the test device only
> has metered cellular data, synchronization is skipped by design (the
> Wi-Fi symbol on Home shows the reason). Content is supplied by
> `https://api.logophilia.eu`. The Play build does not download APK updates
> and does not request installation of packages. The app is intended for
> Android 10 (API 29) and newer.

## Notes for store review

- The app is free, has no ads and no in-app purchases.
- No sensitive permissions are requested by the Play build (only `INTERNET`
  and `ACCESS_NETWORK_STATE`).
- The app does not collect personal data; see `privacy-policy.md` and
  `data-safety.md`.
- The app is not a reader or player; it hands files to external applications
  through Android intents and `FileProvider`.
