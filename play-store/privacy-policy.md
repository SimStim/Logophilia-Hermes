# Privacy Policy — Logophilia Hermes

**Effective date:** 18 December 2026

**App:** Logophilia Hermes (`eu.logophilia.hermes`)  
**Developer:** Eduard Pech / Logophilia  
**Contact:** `⟨eduard.pech@logophilia.eu⟩`  
**Website:** `⟨https://logophilia.eu⟩`

> Publishing note: replace the placeholder contact and website, then host
> this document at a publicly accessible HTTPS URL and enter that URL in Play
> Console. This is a draft based on the app's actual behavior, not legal
> advice.

## The short version

Logophilia Hermes does not collect personal information. There is no
account, no advertising, no analytics and no tracking. Hermes talks only to
the Logophilia API to fetch the public free-loot catalogue and its files,
and keeps downloaded content in private storage on your device.

## What Hermes does

- **No account or sign-in.** Hermes does not ask for a name, email address,
  phone number or password.
- **No advertising or analytics.** The app contains no advertising SDK, no
  analytics SDK and no crash-reporting SDK. It does not use an advertising
  identifier.
- **No access to your personal files.** Hermes downloads free content into
  its own private app storage. When you export content, Android's system
  folder picker asks where to copy it and grants access only to the folder
  you choose. When you open a file, Hermes grants a temporary read permission
  to the single external app you selected.
- **Only one server.** The app's network requests go to
  `https://api.logophilia.eu` to check server availability, retrieve the
  content manifest and download the files listed there.

## Information sent over the network

Hermes sends standard HTTPS requests to the Logophilia API. These requests
include an app access key in an HTTP header, an app client marker
(`X-Client: eu.logophilia.hermes`) and the app version, all used to
authenticate the app and identify it to the service. They do not include
your name, email, contacts, location, photos, files, advertising ID or
usage analytics.

As with any internet request, the Logophilia server and its hosting
provider may receive usual technical request information such as your IP
address, request time and HTTP headers in order to deliver the service and
maintain server security. Logophilia does not use this information to build
a personal profile of you.

## Data stored on your device

- Downloaded content is stored in Hermes's private app storage.
- App preferences (theme choice and the Automatic sync switch) are stored
  locally in private app preferences.
- The app access key and synchronization status are stored locally in
  private app storage.
- Android cloud backup is disabled for Hermes (`android:allowBackup="false"`),
  so this app data is not copied to a cloud backup by the operating system.

Uninstalling the app removes its private storage and preferences from your
device.

## Third parties and links

Hermes does not sell or share personal information. It contains no
third-party advertising or analytics integrations. If you tap an external
app suggestion or Play Store link, the relevant store or app is governed by
its own privacy policy. File opening hands a file to the external app you
choose; that app's privacy policy applies to what it does with the file.

## Children

Hermes does not knowingly collect personal information from anyone,
including children. Because the app collects no personal information and has
no accounts or social features, it does not require personal data from any
user.

## Changes

If this policy changes, the updated version will be published at the same
public URL with a new effective date.

## Contact

Questions about this policy can be sent to `⟨eduard.pech@logophilia.eu⟩`.
