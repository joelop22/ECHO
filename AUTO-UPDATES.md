# ECHO updates on phone, TV and Windows

A push to main builds and tests all three editions. The release workflow allocates one version (0.7.<release run number>) and a strictly increasing Android versionCode. It publishes a GitHub Release only after all packages and tests succeed. Failed or partial builds cannot become the latest update. Packages live on Releases instead of expiring Actions-only downloads.

Install one updater-enabled build over the existing app on each device. Its package ID, desktop app ID and Android signing identity stay the same. No uninstall or library reset is performed. Account protocols and cross-version device control stay shared.

Windows: checks after 15 seconds, then every six hours. Verified updates can download automatically on an unmetered network, and install silently on normal app exit (Quit ECHO in the tray menu). Settings → About ECHO has update checks, downloads, network preference and install-on-exit controls. An explicit Restart and update button is available. A downloaded installer is rehashed before execution; unsigned manifests, wrong signatures, incomplete or modified downloads cannot install.

Phone/TV: startup and six-hour WorkManager checks use ECHO's own feed and edition-specific APKs. Downloads require checksums and APK identity, version and signing-certificate compatibility. Automatic downloads default to Wi-Fi/unmetered Ethernet. Idle installation needs ECHO in the foreground, music stopped for at least 30 seconds and permission to install updates. Android may request installation confirmation. The install receiver preserves the normal Android consent flow. Phone controls are in Settings → Advanced; TV has Profile → Updates. Updates never uninstall an existing app to fix a signature mismatch.

## Signing identity operations

Android uses the retained existing ECHO keystore (`echo-explicit-debug-signing-v2`). Desktop update manifests use a distinct Ed25519 key retained in `echo-desktop-update-ed25519-v1`; only its public key is committed and embedded. Missing or changed identities fail the release instead of silently generating incompatible updates. A twice-weekly maintenance job keeps retained caches active.

For durable key storage independent of cache retention, repository owners can set `ECHO_ANDROID_KEYSTORE_BASE64` to the existing keystore and `DESKTOP_UPDATE_SIGNING_KEY` to the existing private PEM in GitHub Actions secrets. Do not replace these with newly generated keys: installed devices trust the current identities. Private keys are never release assets or repository content. If GitHub evicts a cache, restore the same key through the corresponding secret before releasing again. Keep a secure owner-controlled backup.

Validation includes desktop signature/checksum/download/staging tests, actual profile/account/settings clicks, phone/TV edition selection and parser tests, existing playback/device tests, and Windows install/uninstall checks. Physical phone/TV permission prompts and background scheduling depend on their OS and should be confirmed on those devices after the bootstrap installation.
