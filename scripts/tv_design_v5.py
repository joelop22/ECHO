"""Wire ECHO's reviewed TV design to the existing data and playback implementations."""
from pathlib import Path
import sys
r=Path(sys.argv[1])
def patch(p,a,b):
 f=r/p;s=f.read_text()
 if a not in s: raise SystemExit(f'ECHO TV v5 patch failed: {p}: {a[:70]}')
 f.write_text(s.replace(a,b,1))
def tv(n):return 'tv/src/main/java/com/opentune/tv/'+n+'.kt'
p=tv('TvRoot')
patch(p,'    data object Explore : Dest','    data object Together : Dest\n    data object Explore : Dest')
patch(p,'private val Tabs = listOf(Dest.Search, Dest.Home, Dest.Explore, Dest.Library)','private val Tabs = listOf(Dest.Home, Dest.Search, Dest.Library, Dest.Together)')
patch(p,'        Dest.Explore -> ExploreScreen(nav)','        Dest.Explore -> ExploreScreen(nav)\n        Dest.Together -> EchoTvTogether(nav)')
patch(p,'    Dest.Explore -> "Explore"','    Dest.Explore -> "Explore"\n    Dest.Together -> "Together"')
patch(p,'CompositionLocalProvider(LocalPageMemory provides memory) { Page(nav, current) }','CompositionLocalProvider(LocalPageMemory provides memory, LocalEchoTvNav provides nav) { Page(nav, current) }')
patch(p,'if(tab==Dest.Search) Icons.Rounded.Search else null','null')
patch(p,'container = if (selected) TvColors.SurfaceHigh else Color.Transparent,','container = if (selected) TvColors.Accent else Color.Transparent,')
patch(p,'focusedContainer = TvColors.SurfaceTop,','focusedContainer = if (selected) TvColors.AccentBright else TvColors.SurfaceTop,')
patch(p,'val ink = if (lit || selected) TvColors.Text else TvColors.TextDim','val ink = if (selected) TvColors.OnAccent else if (lit) TvColors.Text else TvColors.TextDim')
patch(p,'import androidx.compose.ui.semantics.Role','import androidx.compose.ui.semantics.contentDescription\nimport androidx.compose.ui.semantics.Role')
patch(p,'.semantics { this.selected = selected },','.semantics { this.selected = selected; contentDescription = label },')
p=tv('TvKit');f=r/p;s=f.read_text();a=s.index('    val focus = rememberTvFocus(',s.index('fun TvCard('));b=s.index('\n}\n',a)
s=s[:a]+'    EchoTvCoverCard(title, subtitle, imageUrl, onClick, modifier, kind, focusKey, entryFocus, onLongClick, onFocused)'+s[b:];f.write_text(s)
p=tv('TvDetail');f=r/p;s=f.read_text();a=s.index('    val playing by ',s.index('internal fun SongListPage('));s=s[:a]+'''    EchoTvSongListPage(nav, title, subtitle, songs, source, empty, art, round, note, more, kind, covers, songsTitle)
}
''';f.write_text(s)
p=tv('TvLibrary');patch(p,'fun LibraryScreen(nav: TvNav) {','private fun LegacyLibraryScreen(nav: TvNav) {');f=r/p;f.write_text(f.read_text()+'\n@Composable\nfun LibraryScreen(nav: TvNav) = EchoTvLibrary(nav)\n')
p=tv('TvSettings');patch(p,'fun SettingsScreen(nav: TvNav) {','private fun LegacySettingsScreen(nav: TvNav) {');f=r/p;s=f.read_text();a=s.index('    BackHandler(onBack = onClose)',s.index('internal fun PhoneCodePanel('));b=s.index('\nprivate val QR_SIZE',a);s=s[:a]+'''    EchoTvPhoneCode(title, message, link, state, onNewCode, onClose)
}
''' + s[b:];f.write_text(s+'\n@Composable\nfun SettingsScreen(nav: TvNav) = EchoTvProfile(nav)\n')
p=tv('TvNowPlaying');patch(p,'else PlayerBody(nav, current)','else EchoTvPlayerBody(nav, current)')
for fun in ['LyricsPane','QueuePane','mediaKey']:
 patch(p,'private fun '+fun+'(', 'internal fun '+fun+'(')
p=tv('TvSearch');patch(p,'    TvPage(scroll = SearchScroll) {','''    TvPage(scroll = SearchScroll) {
        item(key = "echo:search-heading") {
            androidx.compose.foundation.layout.Row(Modifier.safeSides().fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Search", style = TvType.Headline)
                TvPillButton("Explore", { nav.open(Dest.Explore) }, modifier = Modifier.height(36.dp))
            }
        }''');patch(p,'import androidx.compose.foundation.layout.Column','import androidx.compose.foundation.layout.height\nimport androidx.compose.foundation.layout.Column')
p=tv('TvPlayer');patch(p,'            Connect.attach(player)','            Connect.attach(player)\n            com.opentune.data.together.Together.attach(player)')
patch(p,'        if (withConnect) Connect.detach()','        if (withConnect) { Connect.detach(); com.opentune.data.together.Together.detach() }')
for method,control in [('togglePlayPause','PlayPause'),('skipNext','Next'),('skipPrevious','Previous')]:
 patch(p,'fun '+method+'() { if (!remote','fun '+method+'() { if (com.opentune.data.together.Together.intercept(com.opentune.data.together.Together.Control.'+control+')) return; if (!remote')
patch(p,'fun seekTo(ms: Long) { if (!remote','fun seekTo(ms: Long) { if (com.opentune.data.together.Together.intercept(com.opentune.data.together.Together.Control.Seek(ms))) return; if (!remote')
p=tv('TvTheme');patch(p,'val CardSquare = 136.dp','val CardSquare = 156.dp');patch(p,'val RowCover = 52.dp','val RowCover = 40.dp')
p=tv('TvApp');patch(p,'        Core.init(this, phone = false)','        EchoTvPreferences.init(this)\n        Core.init(this, phone = false)')
print('ECHO TV complete black-glass design, immersive player, collection grid, personal space and night listening wired')
import subprocess
subprocess.run([sys.executable,str(Path(__file__).parent/'tv_design_tests.py'),str(r)],check=True)
