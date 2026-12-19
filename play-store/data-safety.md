# Play Console — Data safety answers

These answers describe the **Play flavor** of Logophilia Hermes 0.1.1
(`eu.logophilia.hermes`, versionCode 12). Review them in Play Console before
submitting; the developer is responsible for the final declaration.

## Summary

- **Does your app collect or share any of the required user data types?**
  **No.**
- **Is all of the user data collected by your app encrypted in transit?**
  **Yes** — all network requests use HTTPS to `https://api.logophilia.eu`.
  (This is selected in Play Console even though no user data is collected.)
- **Do you provide a way for users to request that their data is deleted?**
  **Not applicable / No data collected.** Uninstalling the app removes all
  local app data; there is no account or server-side user profile.
- **Has your app been independently validated against a global security
  standard?** **No.**
- **Ads:** Does the app contain ads? **No.**
- **App access:** All functionality is available without special access
  (no login or account).

## Data types

Leave every "collected" and "shared" data-type checkbox **off**:

- Location: no
- Personal info (name, email, address, phone, etc.): no
- Financial info: no
- Health and fitness: no
- Messages: no
- Photos and videos: no
- Audio files: no
- Files and docs: no (the app downloads public content into its own private
  storage; it does not scan or upload the user's files, and export uses the
  system folder picker only when the user initiates a copy)
- Calendar: no
- Contacts: no
- App activity (app interactions, search history, etc.): no
- Web browsing history: no
- App info and performance (crash logs, diagnostics): no
- Device or other IDs: no (no advertising ID, no analytics ID; the app
  access key is an application credential, not a user identifier)

## Permissions and data access notes

- Play build permissions: `INTERNET`, `ACCESS_NETWORK_STATE`. The Play
  flavor removes `REQUEST_INSTALL_PACKAGES` and the package-archive query.
- No location, camera, microphone, contacts, calendar, SMS, call-log,
  storage/media, or advertising-ID permissions are declared.
- `ConnectivityManager` is used only to check whether the current network is
  validated and unmetered before synchronization.
- Export uses Android's Storage Access Framework (`ACTION_OPEN_DOCUMENT_TREE`);
  the user explicitly chooses the destination folder each time.
- File opening uses a `FileProvider` content URI with a temporary read grant
  to the user-selected external app.

## Network detail

The app sends only requests needed to retrieve the public content catalogue
and files from the Logophilia API:

- `GET /` — availability greeting (and optional app-key renewal)
- `GET /freeloot` — public content manifest
- `GET /download?fileName=...` — listed content files

Requests carry an app access key, `X-Client: eu.logophilia.hermes` and the
app version. No user account, contact data, location, advertising ID or
usage analytics are transmitted.

## Hosting/server logs

As with any HTTPS service, the Logophilia server/hosting provider may
process standard technical request data (such as IP address and request
time) to deliver the service and protect the server. If you determine that
your hosting setup treats this as "data collection" under Play's definition,
adjust the form accordingly; as an app behavior, Hermes itself collects and
shares no user data.
