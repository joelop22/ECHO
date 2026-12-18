"""Prepare ECHO's separate, remote-first Android TV application."""
from pathlib import Path
import sys,base64,shutil
root=Path(sys.argv[1]);here=Path(__file__).resolve().parents[1]
def change(path,old,new):
 p=root/path;s=p.read_text()
 if old not in s:raise SystemExit(f'TV patch no longer applies: {path}: {old[:60]}')
 p.write_text(s.replace(old,new,1))
settings=root/'settings.gradle.kts';settings.write_text(settings.read_text()+'\ninclude(":tv")\n')
p='tv/build.gradle.kts'
change(p,'applicationId = "com.opentune.tv"','applicationId = "com.joel.echo.tv"')
change(p,'    signingConfigs {','''    signingConfigs {
        getByName("debug") {
            System.getenv("ECHO_DEBUG_KEYSTORE")?.let { storeFile = file(it) }
        }''')
# Branding includes launch assets, TV launcher banner and source-visible names.
for p in (root/'tv/src').rglob('*'):
 if p.is_file() and p.suffix in {'.kt','.xml'}:
  p.write_text(p.read_text().replace('NepTune','ECHO'))
change('tv/src/main/AndroidManifest.xml','android:label="ECHO"','android:label="ECHO TV"')
change('tv/src/main/AndroidManifest.xml', 'android:name="android.software.leanback" android:required="true"', 'android:name="android.software.leanback" android:required="false"')
change('tv/src/main/AndroidManifest.xml', '            <!-- "Play', '''            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
            <!-- "Play''')

for name in ['ic_launcher_foreground.xml','ic_launcher_background.xml','ic_launcher_monochrome.xml']:
 source=root/'app/src/main/res/drawable'/name
 if source.exists():shutil.copyfile(source,root/'tv/src/main/res/drawable'/name)
banner=root/'tv/src/main/res/drawable-xhdpi/tv_banner.png';banner.parent.mkdir(parents=True,exist_ok=True)
banner.write_bytes(base64.b64decode((here/'scripts/assets/echo-tv-banner.b64').read_text()))
change('tv/src/main/res/values/colors.xml','#0B0B0F','#000000')
p='tv/src/main/java/com/opentune/tv/TvTheme.kt'
for old,new in [('0xFF0F1115','0xFF000000'),('0xFF1A1D23','0xFF171D1F'),('0xFF262A32','0xFF303A3D'),('0xFF333843','0xFF465154'),('0xFF2E323B','0xFF354144'),('0xFF8AB4F8','0xFFD6E7E8'),('0xFFB0CCFA','0xFFF0F8F8'),('0xFF0A1C38','0xFF061213')]:change(p,old,new)
change(p,'RoundedCornerShape(12.dp)','RoundedCornerShape(20.dp)')
change(p,'val CardSquare = 176.dp','val CardSquare = 136.dp')
change(p,'fontWeight = FontWeight.Bold','fontWeight = FontWeight.Medium')
change(p,'fontWeight = FontWeight.SemiBold','fontWeight = FontWeight.Medium')
p='tv/src/main/java/com/opentune/tv/TvKit.kt'
change(p,'.background(if (lit) focusedContainer else container, shape)', '''.background(if (lit) focusedContainer else container, shape)
            .then(if (container == TvColors.Surface || container == TvColors.SurfaceHigh || container == TvColors.SurfaceTop) Modifier.echoTvGlass(shape) else Modifier)''')
p='tv/src/main/java/com/opentune/tv/TvRoot.kt'
change(p,'        Backdrop(nav, current)','        // ECHO keeps a plain black canvas on every TV page.')
change(p,'Box(Modifier.fillMaxSize().background(TvColors.Background)) {',
         'Box(Modifier.fillMaxSize().background(TvColors.Background).testTag("echo-tv-shell")) {')
change(p,'                        .focusGroup()\n                        .fadeTopEdge(),',
         '                        .focusGroup(),')
# Remove the unused mask as well: it hid the first 32 dp of every page,
# including the search field and player header while they were stationary.
f=root/p;s=f.read_text();a=s.index('/**\n * Rows scrolled up fade out');b=s.index('/** Keeps the TV from dimming',a)
f.write_text(s[:a]+s[b:])
change(p,'                EnterPage(memory, pageFocus)\n            }\n        }','                EnterPage(memory, pageFocus)\n            }\n            if (current != Dest.NowPlaying) EchoTvMiniPlayer(nav)\n        }')
f=root/p;s=f.read_text();a=s.index('@Composable\nprivate fun TopBar(');b=s.index('\nprivate val BAR_HEIGHT',a)
s=s[:a]+'''@Composable
private fun TopBar(nav: TvNav, current: Dest, onBarFocused: () -> Unit) {
    val root = nav.stack.first()
    val requesters = remember { (Tabs + Dest.Settings).associateWith { FocusRequester() } }
    val currentTab = requesters[root] ?: requesters.getValue(Dest.Home)
    androidx.compose.foundation.layout.BoxWithConstraints(
        Modifier.fillMaxWidth().padding(start=TvSafe.Horizontal,end=TvSafe.Horizontal,top=TvSafe.Vertical,bottom=TvSpace.M)
            .height(BAR_HEIGHT + 10.dp)
            .focusProperties { onEnter = { if(requestedFocusDirection != FocusDirection.Enter) runCatching { currentTab.requestFocus() } } }.focusGroup(),
    ) {
        EchoTvBrand(Modifier.align(Alignment.CenterStart).testTag("echo-tv-brand"), showWordmark = maxWidth >= 760.dp)
        Box(Modifier.align(Alignment.Center).testTag("echo-tv-navigation")) {
            Row(Modifier.echoTvGlass(TvShapes.Pill).padding(5.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                Tabs.forEach { tab ->
                    BarTab(tabName(tab),tab==root,requesters.getValue(tab),onBarFocused,{nav.goTab(tab)}, if(tab==Dest.Search) Icons.Rounded.Search else null)
                }
            }
        }
        Box(Modifier.align(Alignment.CenterEnd).testTag("echo-tv-profile")) {
            BarTab("Profile",root==Dest.Settings,requesters.getValue(Dest.Settings),onBarFocused,{nav.goTab(Dest.Settings)},Icons.Rounded.AccountCircle)
        }
    }
}
''' + s[b:];f.write_text(s)
change(p,'import androidx.compose.material.icons.rounded.Settings','import androidx.compose.material.icons.rounded.Settings\nimport androidx.compose.material.icons.rounded.AccountCircle')
change(p,'import androidx.compose.ui.Modifier','import androidx.compose.ui.Modifier\nimport androidx.compose.ui.platform.testTag')
change(p,'private val BAR_HEIGHT = 52.dp','private val BAR_HEIGHT = 44.dp')
p='tv/src/main/java/com/opentune/tv/TvKit.kt'
change(p,'contentPadding = PaddingValues(top = TvSpace.S, bottom = TvSafe.Vertical + TvSpace.XL)',
         'contentPadding = PaddingValues(top = TvSpace.M, bottom = TvSafe.Vertical + TvSpace.XL)')
p='tv/src/main/java/com/opentune/tv/TvSearch.kt'
change(p,'import androidx.compose.ui.Modifier','import androidx.compose.ui.Modifier\nimport androidx.compose.ui.platform.testTag')
change(p,'modifier = Modifier.safeSides().onFocusChanged',
         'modifier = Modifier.safeSides().testTag("echo-tv-search-field").onFocusChanged')
p='tv/src/main/java/com/opentune/tv/TvBrowse.kt'
change(p,'    onItem: (ShelfItem) -> Unit,\n) {','    onItem: (ShelfItem) -> Unit,\n    onWelcome: () -> Unit = retry,\n) {')
change(p,'        onSong = { nav.play(it, "Home") }, onItem = { nav.openShelfItem(it, "Home") },','        onSong = { nav.play(it, "Home") }, onItem = { nav.openShelfItem(it, "Home") },\n        onWelcome = { nav.goTab(Dest.Settings) },')
change(p,'    TvPage {\n        if (recents.isNotEmpty())','''    TvPage(spacing = 20.dp) {
        item(key = "echo:hero") {
            val feature = (feed as? Load.Done)?.value?.flatMap { it.items }?.firstOrNull { it.browseId != null }
            EchoTvHero(feature) { if (feature != null) onItem(feature) else onWelcome() }
        }
        if (recents.isNotEmpty())''')
change(p,'import androidx.compose.runtime.remember','import androidx.compose.runtime.remember\nimport androidx.compose.ui.unit.dp')
p='tv/src/main/java/com/opentune/tv/TvSettings.kt'
change(p,'SignInPanel(onClose = ::close)','EchoTvSignInPanel(onClose = ::close)')
change(p,'TvPage(title = "Settings"','TvPage(title = "Profile & settings"')
# Keep the TV's own settings, but send sign-in through the internet protocol.
# The old LAN receiver is no longer reachable from the UI.
p='tv/src/main/java/com/opentune/tv/MainActivity.kt'
change(p,'setContent { TvTheme { TvRoot(viewModel(), voice, remote) } }', '''setContent { TvTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) { TvRoot(viewModel(), voice, remote); EchoTvOpening() } } }''')
change(p,'import android.app.SearchManager','import androidx.compose.foundation.layout.fillMaxSize\nimport android.app.SearchManager')
# Update focus assertions for the new featured entry and Profile button.
p=root/'tv/src/test/java/com/opentune/tv/TvScreensTest.kt';s=p.read_text().replace('listOf("Search", "Settings")','listOf("Search", "Profile")')
a=s.index('    @Test fun homeOpensOnItsFirstCard');b=s.index('    @Test fun theStripShows',a);s=s[:a]+s[a:b].replace('onNodeWithText("Song 1")','onNodeWithText("Open featured")')+s[b:]
a=s.index('    @Test fun upFromThePage');b=s.index('    @Test fun backPuts',a);s=s[:a]+s[a:b].replace('onNodeWithText("Song 1")','onNodeWithText("Open featured")')+s[b:];p.write_text(s)
print('ECHO TV branding, black glass, capsule header, player footer and internet sign-in applied')

p=root/'tv/src/test/java/com/opentune/tv/TvScreensPhase2aTest.kt'
s=p.read_text();a=s.index('    @Test fun signInShowsACodeAndBackReturnsToTheRow()');b=s.index('    @Test fun theSignInCodeDrawn()',a)
s=s[:a]+s[a:b].replace('onNodeWithText("Sign in with your phone")','onNodeWithText("Sign in to ECHO TV")')+s[b:];p.write_text(s)

p=root/'tv/src/main/java/com/opentune/tv/TvSettings.kt';s=p.read_text();a=s.index('internal fun PhoneCodePanel(');b=s.index('private val QR_SIZE',a)
s=s[:a]+s[a:b].replace('Modifier.fillMaxSize().safeSides().padding(bottom = TvSafe.Vertical)','Modifier.fillMaxSize().background(TvColors.Background).safeSides().padding(bottom = TvSafe.Vertical)')+s[b:];p.write_text(s)

import subprocess
subprocess.run([sys.executable, str(here/'scripts/tv_design_v5.py'), str(root)], check=True)
