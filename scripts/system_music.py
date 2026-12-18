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
        <package android:name="com.vivo.musicwidgetmix" />
        <package android:name="com.oplus.notification" />
        <package android:name="com.coloros.notification" />''',1)
p.write_text(s)
p=root/'app/src/main/AndroidManifest.xml';s=p.read_text()
a=s.index('android:name=".playback.PlaybackService"');b=s.index('</service>',a)
s=s[:b]+'''    <intent-filter>
                <action android:name="com.vivo.musicwidgetmix.support.service" />
                <category android:name="android.intent.category.DEFAULT" />
            </intent-filter>
        '''+s[b:];p.write_text(s)
p=root/'core/src/main/java/com/opentune/playback/PlaybackService.kt';s=p.read_text()
old='class PlaybackService : MediaLibraryService() {'
assert old in s
s=s.replace(old,old+'''
    override fun onBind(intent: Intent?): android.os.IBinder? =
        super.onBind(VivoMusic.bindingIntent(intent))
''',1);p.write_text(s)
for name in ['MediaItems.kt','ConnectRemotePlayer.kt']:
 p=root/'core/src/main/java/com/opentune/playback'/name;s=p.read_text()
 assert '.setTitle(' in s
 s=s.replace('MediaMetadata.Builder()', '''MediaMetadata.Builder()
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setIsPlayable(true)''')
 p.write_text(s)
# Media3 copies primitive metadata extras to its platform/legacy metadata.
# Preserve ECHO's existing extras and advertise only implemented controls.
p=root/'core/src/main/java/com/opentune/playback/MediaItems.kt';s=p.read_text()
s=s.replace('Bundle().apply {\n                        putString(EXTRA_DURATION_TEXT', 'VivoMusic.metadataExtras(null).apply {\n                        putString(EXTRA_DURATION_TEXT',1);p.write_text(s)
p=root/'core/src/main/java/com/opentune/playback/ConnectRemotePlayer.kt';s=p.read_text()
s=s.replace('.setAlbumTitle(t.album)', '.setAlbumTitle(t.album)\n            .setExtras(VivoMusic.metadataExtras(null))',1);p.write_text(s)
print('Native MediaStyle, asynchronous artwork, music metadata and accessible system settings applied')
