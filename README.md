# ECHO

A personal Android and Windows music player, based on [NepTune / OpenTune](https://github.com/justshivv/Opentune).

## Design and behaviour

- Plain black page and player backgrounds. Album artwork stays visible in covers.
- Floating glass capsule: Home, Search, Library, Together.
- Profile contains Settings, listening history, connections, device control and imports.
- Import from Spotify through Exportify CSV files and bundles. Saved playlists have ordinary names and no import labels.
- Listen Together for friends playing the shared queue on their devices; Connect for playing on one paired device and controlling it from another.
- Android keeps native background playback, lyrics, downloads, local files, widgets and Android Auto.
- ECHO has its own application identity and does not install upstream releases.

## Build and source

The original GPL source is pinned in `upstream.json`. `scripts/prepare.py` applies the reviewed changes and the files under `overlays/` to that exact revision. No executable source is fetched from a moving branch.

```sh
python3 scripts/prepare.py
cd source
./gradlew :app:assembleDebug -PuniversalOnly=true
```

GitHub Actions builds the APK with JDK 21 and Android SDK 37. Build downloads appear in the completed run's Artifacts section. The Android artifact is an installable personal debug build, not a Play Store release. Its debug signing identity is created at the explicit `.echo-signing/debug.keystore` path used by Gradle and retained in an Actions cache for subsequent personal updates. If that cache is deleted, a later build can require reinstalling.

Windows: use the completed `Build ECHO Windows` run and download `ECHO-Windows`. Extract the complete portable ZIP and run `ECHO.exe`; keep its other files beside it.

Windows includes a device-local library, playlist creation, adding songs through search, and Exportify CSV/ZIP imports with manual match review. Its music playback uses the desktop bridge and requires no browser extension.

To build Windows locally, prepare the source, run `pnpm install --no-frozen-lockfile` under `source/web`, then `pnpm --filter @opentune/desktop dist --win zip --x64`.

Both platforms retain the upstream lyrics, room, and device-control implementations. This initial Windows build does not promise the full Android offline-download and widget feature set.

## Limits

Rooms and paired-device control use upstream protocols; testing on physical devices and in a compatible car remains necessary. Each participant streams independently, so buffering and Bluetooth delay prevent guaranteed sample-accurate multi-speaker synchronization. Spotify imports transfer playlist metadata and match recordings on YouTube Music; these are not Spotify plays. Protected first-party NepTune add-ons may refuse independently signed builds. Telegram is optional and is unavailable in this initial Android build without TDLib. No upstream service credentials are included.

## Licence

GPL-3.0-only. Original copyrights, licence and third-party notices are retained in the materialized source. This repository includes the GPL licence. ECHO is an independent personal fork and is not an official Spotify, YouTube or NepTune release.

## 0.1.1 fix

Removes the inherited mandatory-update screen and clears remembered upstream update offers and APKs. ECHO updates are installed manually using this repository's builds. Uses the approved three-bar E mark in launcher, splash, notification and Windows assets. Version code is 2. The original 0.1.0 runner did not retain its generated signing key, so 0.1.1 needs one reinstall; Android cannot update an APK signed by a different key. The repaired signing workflow uses an explicit key path for later updates. Cache eviction or deletion can still require a new signing identity.
