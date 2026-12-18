"""Check generated ECHO route wiring; old screen imports alone are harmless."""
from pathlib import Path
import re, sys
root = Path(sys.argv[1])
s = (root / 'app/src/main/java/com/opentune/ui/AppRoot.kt').read_text()
for name in ['SettingsScreen', 'ArtistScreen', 'CollectionScreen', 'LocalPlaylistScreen', 'LikedScreen', 'DownloadsScreen', 'LocalMusicScreen', 'ListeningProfileScreen', 'ListeningHistoryScreen', 'EqualizerScreen', 'ConnectScreen', 'TogetherScreen']:
    assert not re.search(r'(?<![A-Za-z])' + name + r'\(', s), f'Old screen still reachable: {name}'
for name in ['EchoAboutScreen', 'EchoPlaybackScreen', 'EchoAccountScreen', 'EchoBackupScreen', 'EchoArtistScreen', 'EchoCollectionScreen', 'EchoDownloadsScreen', 'EchoDevicesScreen', 'EchoRoomScreen', 'EchoLocalScreen', 'EchoListeningScreen']:
    assert name + '(' in s, f'Missing ECHO route: {name}'
chrome = (root / 'app/src/main/java/com/opentune/ui/EchoChrome.kt').read_text()
assert 'fillMaxWidth().height(CHROME_MINI_HEIGHT)' in chrome
assert not re.search(r'(?<!fun )TopEdgeFrost\(', s), 'Inherited root fade still obscures ECHO headers'
print('ECHO Android routes and mini-player sizing verified')
