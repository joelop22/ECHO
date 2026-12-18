"""Fail the build if a phone-only launcher or old TV sign-in remains wired."""
from pathlib import Path
import sys
r=Path(sys.argv[1])
s=(r/'tv/src/main/AndroidManifest.xml').read_text()
assert 'LEANBACK_LAUNCHER' in s and 'android.intent.category.LAUNCHER' in s and 'ECHO TV' in s
import xml.etree.ElementTree as ET
manifest=ET.fromstring(s);a='{http://schemas.android.com/apk/res/android}'
leanback=next(x for x in manifest.findall('uses-feature') if x.get(a+'name')=='android.software.leanback')
assert leanback.get(a+'required')=='false', 'Custom Android TV boards must not require a certified leanback feature'
assert 'com.joel.echo.tv' in (r/'tv/build.gradle.kts').read_text()
s=(r/'tv/src/main/java/com/opentune/tv/TvRoot.kt').read_text()
assert 'EchoTvMiniPlayer(nav)' in s and 'EchoTvBrand(' in s
assert '.fadeTopEdge()' not in s, 'TV page mask must not obscure the first row or search field'
s=(r/'tv/src/main/java/com/opentune/tv/TvSettings.kt').read_text()
assert 'EchoTvSignInPanel(onClose = ::close)' in s
assert 'include(":tv")' in (r/'settings.gradle.kts').read_text()
print('ECHO TV launcher, identity, navigation, footer and internet sign-in verified')
