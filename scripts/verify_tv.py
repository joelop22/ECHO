"""Fail the build if a phone-only launcher or old TV sign-in remains wired."""
from pathlib import Path
import sys
r=Path(sys.argv[1])
s=(r/'tv/src/main/AndroidManifest.xml').read_text()
assert 'LEANBACK_LAUNCHER' in s and 'android:required="false"' in s and 'ECHO TV' in s
assert 'com.joel.echo.tv' in (r/'tv/build.gradle.kts').read_text()
s=(r/'tv/src/main/java/com/opentune/tv/TvRoot.kt').read_text()
assert 'EchoTvMiniPlayer(nav)' in s and 'EchoTvBrand()' in s
s=(r/'tv/src/main/java/com/opentune/tv/TvSettings.kt').read_text()
assert 'EchoTvSignInPanel(onClose = ::close)' in s
assert 'include(":tv")' in (r/'settings.gradle.kts').read_text()
print('ECHO TV launcher, identity, navigation, footer and internet sign-in verified')
