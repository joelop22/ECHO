ECHO - Origin Island setup (Windows 10/11)

Install ECHO Android 0.4.3 first. The app includes Vivo's native discovery
entry and a real Media3 browser binder. Some firmware also requires ECHO to
be selected or added to its allowed music sources.

Try the phone's Origin Player > Audio sources / All apps > ECHO first.
If ECHO is absent, use this one-time USB helper:

1. Extract this entire folder on the Windows PC.
2. On the phone, enable Developer options and USB debugging.
   Typically: Settings > About phone > Software information; tap the build
   or software version seven times, then find Developer options in Settings.
3. Connect one phone by USB. Unlock it and approve this PC's debugging prompt.
4. Double-click START-ECHO-OriginIsland.cmd. Choose 1 to check, then run
   again and choose 2 to add ECHO. No administrator access or root is needed.
5. Reopen Origin Player. Enable/select ECHO in Audio sources / All apps.
6. Play a song in ECHO and return Home. Check the island on the actual phone.
   You can turn USB debugging off after setup.

WHAT THE HELPER DOES
- Downloads Google's Android platform tools into your LocalAppData folder
  if adb is not already available. Download source:
  https://developer.android.com/tools/releases/platform-tools
- Checks for one authorized vivo/iQOO phone and the native Origin Player.
- Reads three known music-list keys. It only uses populated JSON arrays
  with a recognized format. It never creates substitute firmware defaults.
- Backs up the original values, appends com.joel.echo and checks readback.
  Existing entries, including Spotify, remain in the lists.
- It never changes ECHO's package name or grants the app system privileges.
- Restarts Origin Player after a write. ECHO itself is not force-stopped.

BACKUPS AND RESTORE
Backups are under %LOCALAPPDATA%\ECHO\OriginIsland\backups.
Choose 3 to restore the latest backup for the connected phone and Android
user. Restore refuses to overwrite a list changed since this helper wrote it.
Failed multi-list updates roll back this helper's completed writes when the
phone still holds those exact values.

LIMITS
This is an unofficial compatibility setup, not Vivo approval. Different
OriginOS builds have different source-selection rules. If the tool reports
no supported list, do not manually replace it with a guessed list. Open
Origin Player once and check its All apps page; otherwise send the Check
result and your Origin Player version for investigation. Some firmware may
rebuild the list after an update/restart, so registration may need repeating.
The helper verifies stored values, not that the island is visibly rendering.

Protocol research:
https://github.com/MCfywb/guga-music/blob/main/docs/vivo-protocol.md
https://github.com/ininli/vivo-mobile-support-YTMusic
