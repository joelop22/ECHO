# ECHO

A personal Android and Windows music player

## Design and behaviour

- Phone pages use a subtle charcoal gradient; artwork remains inside covers. TV uses the Cinema layout described below.
- Phone navigation retains its floating glass capsule: Home, Search, Library, Together.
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

Rooms and paired-device control use upstream protocols; testing on physical devices and in a compatible car remains necessary. Each participant streams independently, so buffering and Bluetooth delay prevent guaranteed sample-accurate multi-speaker synchronization. Spotify imports transfer playlist metadata and match recordings on YouTube Music; these are not Spotify plays. =
## Licence

GPL-3.0-only. Original copyrights, licence and third-party notices are retained in the materialized source. This repository includes the GPL licence. ECHO is an independent personal fork and is not an official Spotify or YouTube.

## 0.1.1 fix

Removes the inherited mandatory-update screen and clears remembered upstream update offers and APKs. ECHO updates are installed manually using this repository's builds. Uses the approved three-bar E mark in launcher, splash, notification and Windows assets. Version code is 2. The original 0.1.0 runner did not retain its generated signing key, so 0.1.1 needs one reinstall; Android cannot update an APK signed by a different key. The repaired signing workflow uses an explicit key path for later updates. Cache eviction or deletion can still require a new signing identity.

## 0.2.0 · ECHO Black Glass

The native Android Home, Search, Library, player, Profile, Settings, Appearance and welcome screens now use ECHO's own layouts. Android retains its existing playback service, downloads, lyrics, queue, sleep timer, Exportify import, room and device protocols, widgets and Android Auto. Search supports loading additional results.

Windows has ECHO Home, Search, Library, playlist, Profile and settings pages, a new floating player and capsule navigation, native-bridge playback, local likes, and local playlist backup and restore. Empty and offline states show the actual library rather than sample songs or invented listening counts.

Both platforms use a black page canvas, artwork only inside covers/cards, real liquid lens, and ECHO's three-bar E opening reveal. Motion and simpler-glass preferences are available. Original source and licence notices remain intact.

Validation: Android CI compiles and signs the APK, verifies its application identity, and runs core import/update/room/device tests. Windows CI type-checks both the React app and Electron bridge, tests import/matching/library/room/device behaviour and desktop transport/storage, then packages the portable ZIP. Browser QA covers local library creation and persistence, settings and navigation. Live account streaming, multiple physical devices and a car head unit still require device testing.

Windows backups and Android backups use their respective native library formats; they are not cross-platform restore files.

## 0.4.0 · Desktop space and internet sign-in

Windows uses a two-column Home with a dedicated Now Playing and next-up panel, four-cover shelves, Windows window controls, and a reserved footer for playback and navigation. The feed scrolls within its own area and never underneath the player. Account & connections is an ECHO page with a guided sign-in dialog.

For YouTube Music on Windows, install the matching 0.4.0 Android app and sign in there first. On the PC, open Profile → Account & connections → Sign in to YouTube Music. On the phone, open Profile → Your devices → Sign in a computer. Scan the PC code, check the displayed account, and approve. The two devices can use different Wi-Fi or mobile networks; both need internet access. An expired code must be refreshed.

The two-minute QR contains a one-time public key. The approved phone session is sealed with P-256 ECDH, HKDF-SHA256 and AES-GCM, then carried by public relays; only the PC's private key can open it. The private key and decrypted session stay in Electron's main process. YouTube validates the account before the PC reports success. Rejected or cancelled attempts preserve the previous account, and acknowledgements are encrypted and retried. Older Android builds cannot send the new YouTube handoff and must be updated.

Validation includes relay-exchange tests for wrong keys, tampering, expiry, cancellation, replay and acknowledgements; account rollback tests; existing playback/import/room/device regressions; and Chromium layout checks at 1920×1080, 1280×800 and 900×650. Automated sign-in tests use fixture sessions. A real Google account and two physical devices remain necessary to confirm account-specific access and network relay reachability.

## 0.4.1 · QR sign-in timing fix

New PC sign-in QR codes carry a bounded two-minute duration instead of a PC timestamp. Android validates the code using its own elapsed clock, and the PC independently expires its one-time key using its elapsed clock. Adjusting a device's date or time cannot extend the receiver deadline. Account-transfer relay subscriptions use the unique sign-in tag without a wall-clock `since` filter that could hide the other device's reply.

Android retains older QR support with limited clock-drift tolerance. Invalid, unsupported, and expired codes now produce distinct explanations. Install 0.4.1 on both devices and generate a new code. The same Node-generated QR fixture is tested by the desktop encoder, Kotlin parser and Android deep-link route, alongside expiry, consent, cancellation, account validation and encrypted exchange tests.

## ECHO TV 0.4.1

A separate Android TV / Google TV APK is built by `Build ECHO TV`. It uses package `com.joel.echo.tv`, a TV launcher banner, landscape screens and remote-first focus navigation. Both TV and ordinary Android launcher entries are included, and Leanback is optional, so custom Android 13 TV boards can launch it too. Android 8.0 or newer is required. The universal APK includes 32-bit ARM, 64-bit ARM and x86_64.

ECHO TV has a plain black canvas, neutral glass surfaces, a capsule navigation bar, a featured home card, a persistent playback pill and an ECHO opening reveal. Search, collections, library, lyrics, queue, playback quality, media keys and paired-phone controls use the existing TV playback implementation. Settings are under Profile.

For YouTube Music, choose Profile → Sign in with your phone on TV. On a phone running ECHO 0.4.1 or newer, sign in to YouTube Music first, then use Profile → Your devices → Sign in a computer to scan the TV code and approve the account. This sign-in uses encrypted internet relays and a two-minute elapsed-time deadline, so the devices may use different networks. Device pairing and optional phone trackpad controls remain separate actions.

Build: `python3 scripts/prepare.py source --tv`, then `./gradlew :tv:assembleDebug` in `source`. TV CI checks the launcher and package identity, signs the APK with the retained personal debug key, runs TV remote/navigation/player/screen tests and encrypted TV/phone handoff tests, and uploads the APK plus checksums. TV tests run with fixture content and a simulated remote; physical-TV playback and a real Google account still need device verification. The app is for Android TV/Google TV, not Samsung Tizen or LG webOS.

## Android 0.4.2 · Native music surfaces and mixed releases

The phone publishes a standard MediaStyle notification and active MediaSession with title, artist, artwork and transport controls. The notification retains its session token, asynchronous artwork refresh, notification channel and paused dismissal; it is marked as music/transport with public lock-screen content. OEM firmware decides which apps appear in Origin Island, Now bar or another native music surface. ECHO does not draw a substitute island, use accessibility, request overlay permission or pretend unsupported phones have one.

Profile → Settings → Playback offers a native island settings shortcut only when an enabled, exported, accessible system settings activity for that surface can be found. There is no manufacturer-only assumption. If the OS does not expose such a page, the shortcut is hidden; the normal MediaSession remains available automatically. A native setup page is evidence of that settings surface, not a guarantee of per-app OEM approval or regional availability. Physical OriginOS 6 and other OEM phones still need verification.

Connection compatibility depends on the QR protocol, never matching ECHO release numbers. The updated phone accepts legacy local-network `1` offers (including 0.3-era receivers), legacy internet `w1` offers and current clock-independent `w2` offers from 0.4.x PCs/TVs. Existing 0.4.1 PC and TV apps need no update for this phone release. A LAN-only older receiver still needs the same network; it cannot gain internet handoff from a phone update alone. Unknown future protocols still fail safely, with an instruction to update only the receiving phone when necessary. Consent, authenticated encryption, one-use keys and expiration remain enforced.

## Android 0.4.3 · Vivo provider discovery

The 0.4.2 release verified standard Android media controls, not Origin Island rendering. On firmware with a music-app admission list, MediaStyle alone is insufficient. ECHO now declares `com.vivo.musicwidgetmix.support.service` with `CATEGORY_DEFAULT`, maps its bind action to Media3's real legacy media-browser binder and supplies Vivo's basic playback capability bits in metadata. No lyrics, likes or library capabilities are advertised without corresponding integration. The installed native Origin Player package also enables an explicit setup/help entry even when its island settings activity is private.

Vivo firmware still decides admission and visibility. Use the system's Audio sources / All apps setting when available. The optional Windows helper reads existing recognized music lists, backs up the values, appends only `com.joel.echo` and verifies the write. It never changes ECHO's package identity or removes Spotify. It refuses absent, malformed or unknown lists; it does not manufacture replacement firmware defaults. Device verification remains required.

## Android and TV 0.4.4 · Clear headers and safe alignment

Removes the inherited page-wide top fade on phone and TV. Phone ECHO pages reserve the status bar and display cutout before their header, retain room for playback/navigation, and share existing inset padding rather than doubling it. Landscape cutouts are respected on either physical side, including right-to-left layouts.

The TV capsule is centered on the screen independently of the brand and Profile button. Narrow TV windows use the E symbol without the wordmark to preserve room for navigation. The first page row reserves space for its focus outline; the search field and player no longer fade beneath an invisible mask. Album-card text gradients and the liquid-glass controls remain.

Regression checks cover inset sharing, landscape cutouts, large phone text, TV navigation geometry at 960×540 and 720×405 dp, and the actual top of the TV search field. These layout fixes do not implement the separate TV redesign, night-mode, Spotify account or new pairing concepts.

## 0.5.0 · ECHO TV design and phone cover gestures

TV now routes to the ECHO black-glass design: Home with a contained artwork hero and a real Now Playing panel; Home/Search/Library/Together capsule; artwork cards with captions inside the cover; a library grid with playlist creation and Exportify file import; split collection and artist pages; and a single-dock full player with Lyrics, Queue, Play on and Night actions. Profile opens Appearance, Playback, Night mode, Accounts, Devices, Downloads/local music and About. Pairing and YouTube account pages share a responsive glass QR layout. Spotify's action imports playlist metadata and matches tracks through the existing importer; it is not a new Spotify streaming login.

Night listening supports a dim player, lyrics and a black canvas after 30 seconds idle. A direction key wakes the black canvas without skipping a song. Preferences persist, and an optional 22:00–06:00 schedule uses the TV's local time. Sleep timer controls use the existing playback service's timer and fade. TV app dimming does not change the hardware panel backlight.

On phone, the fully open player removes the invisible mini-player replica that could intercept gestures. The modal player blocks background touches, and its artwork handles horizontal card swipes: left skips once to the queued next track; right returns to the previous queue entry. The next-cover preview follows the player's upcoming-order indices. End-of-queue and cancelled gestures settle without changing playback, and reduced motion removes the sliding animation.

The phone logo reveal is reduced to 340 ms, with no hold and normal elapsed-time animation instead of slow-frame stretching. The TV reveal is 180 ms, has no hold and runs once per process. These are animation budgets, not measured guarantees for OS/process cold-start time.

## 0.5.1 · Account device ecosystem

Phone, TV and desktop automatically discover devices signed into the same YouTube Music profile. No separate device-pairing step is required after sign-in. The existing private account record and Connect relay transport are retained, including compatibility with older wire formats; no cryptographic algorithms or message formats change.

Discovery follows delayed sign-in, account/profile switches, foregrounding, and periodic retries. Concurrent first sign-ins choose a consistent account record and re-read it after creation. Account changes/sign-out discard the old account's group without merging its devices into the next account. Playback controls, queue operations and handoff use the existing Connect player adapters. Phone background reachability and remote song selection are on by default after the one-time 0.5.1 migration; later explicit opt-outs are respected.

Your devices shows the active account, discovery status and Refresh devices on every platform. Manual device links remain optional. Both apps must be running/reachable and online; this is not a mechanism for waking an offline/closed TV or PC. Matching version numbers are not required, but older builds with automatic discovery disabled need that setting enabled or this update. Spotify account/library synchronization is a separate feature and is not added by this change.


## 0.6.0 · Cinema TV and scoped phone improvements

TV uses a vertical sidebar, serif display headings, restrained graphite gradient, cover captions and a slim footer player. The full player separates artwork from transport controls; Lyrics, Queue and Devices open dedicated panes. Left from the page boundary returns to the selected sidebar item; Right returns to the page. The existing real library, account discovery, imports, playback and source protocols are retained.

Night mode is a separate full-screen destination, available from the player or Settings. Lyrics shows small cover/title information at the upper left and centered timed lyrics. Artwork shows only a centered cover, title and artist. Black screen draws an empty opaque black canvas, including when a phone remote is connected. Night brightness affects Lyrics and Artwork, with a remote-adjustable slider; the black view ignores brightness. Back, a direction key or a tap leaves Night mode while playback continues. Optional scheduling enters Night mode from the player once per night between 10 PM and 6 AM in the TV's local time.

The current TV lyric line stays sharp while adjacent lines soften with animated blur in both the player and Night mode. Appearance provides a blur toggle. Blur follows reduced-effects settings and uses native Android blur on Android 12 or later; older TVs retain faded surrounding text. Untimed lyrics advance approximately with the track duration.

The phone retains its existing layout, typography, capsule navigation and player. Its only changes are the subtle gradient, Clear all with Undo for recent searches, and the existing Home hero's playlist selection: prefer an available Spotify Daily Mix; otherwise choose an available Spotify or YouTube Music playlist. The choice stays stable during browsing until refresh. No placeholder Daily Mix is invented when a service supplies none.

Android and TV are version 0.6.0 (code 13). The desktop also has a 0.6.0 release, described below. CI builds and signs both APKs, runs the app/TV interaction suites and existing core interoperability checks. Simulated remote tests and rendered screens do not replace installation and playback checks on the user's TV and phone.


## Windows 0.6.0

The Windows portable build keeps ECHO's desktop glass layout and native window controls. It adds the same subtle charcoal gradient, a stable Home playlist choice that prefers available Spotify Daily Mix playlists with Spotify/YouTube playlist fallback, and Clear all with Undo for recent searches. Spotify playlists retain the existing YouTube matching and playback behaviour.

The full player adds Night views: centered artwork/title/artist, small corner metadata with centered synced lyrics, or an empty black canvas. Appearance saves the view, brightness (5–100%) and surrounding lyric blur preference. Click or Escape returns to the player without pausing. The black canvas ignores brightness and hides the cursor. Surrounding lyric blur applies to both the normal player and Night lyrics.

Extract the entire Windows x64 ZIP before opening ECHO.exe. The product name, application ID and data location are unchanged, preserving local settings and library. Desktop-only CI runs type checks, regression tests, Chrome layout/Night/search checks and the Windows packaging step. Real account access and physical audio-device playback still require verification on a Windows PC.
