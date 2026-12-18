"""Native OEM music surfaces without overlays or model/version allowlists."""
from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/'app/src/main/java/com/opentune/OpenTuneApp.kt';s=p.read_text()
old='        com.opentune.playback.PlaybackHooks.sessionArtwork = { SessionArtwork(it) }'
assert old in s
s=s.replace(old,old+'\n        com.opentune.playback.PlaybackHooks.notificationProvider = { EchoMediaNotification(it) }')
s=s.replace('    override fun onCreate() {', '    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)\n    override fun onCreate() {')
p.write_text(s)
p=root/'app/src/main/AndroidManifest.xml';s=p.read_text();assert '<queries>' in s
s=s.replace('<queries>', '''<queries>
        <!-- Only system settings packages, for optional native music-island setup. -->
        <package android:name="com.android.settings" />
        <package android:name="com.vivo.settings" />
        <package android:name="com.oplus.notification" />
        <package android:name="com.coloros.notification" />''',1)
p.write_text(s)
for name in ['MediaItems.kt','ConnectRemotePlayer.kt']:
 p=root/'core/src/main/java/com/opentune/playback'/name;s=p.read_text()
 assert '.setTitle(' in s
 s=s.replace('MediaMetadata.Builder()', '''MediaMetadata.Builder()
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setIsPlayable(true)''')
 p.write_text(s)
print('Native MediaStyle, asynchronous artwork, music metadata and accessible system settings applied')
