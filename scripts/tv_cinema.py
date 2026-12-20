"""ECHO Cinema: sidebar navigation, editorial type, restrained surfaces and immersive night pages."""
from pathlib import Path
import sys
r=Path(sys.argv[1])
def patch(p,a,b):
 f=r/p;s=f.read_text()
 if a not in s:raise SystemExit(f'Cinema patch missing {p}: {a[:65]}')
 f.write_text(s.replace(a,b,1))
def tv(n):return 'tv/src/main/java/com/opentune/tv/'+n+'.kt'
p=tv('TvRoot')
patch(p,'import androidx.compose.foundation.layout.fillMaxWidth','import androidx.compose.foundation.layout.fillMaxWidth\nimport androidx.compose.foundation.layout.fillMaxHeight')
patch(p,'    data object Settings : Dest','    data object Settings : Dest\n    data class Personal(val section:String) : Dest\n    data object Night : Dest')
patch(p,'    KeepAwake(player, onPlayer = current == Dest.NowPlaying)','    KeepAwake(player, onPlayer = current == Dest.NowPlaying || current == Dest.Night)\n    EchoNightSchedule(nav)')
patch(p,'    val memory = nav.memoryAt(stack.lastIndex)\n    Box(Modifier.fillMaxSize().background(TvColors.Background)', '    val memory = nav.memoryAt(stack.lastIndex)\n    val railFocus=remember {CinemaRailFocus()}\n    val immersive=current==Dest.NowPlaying || current==Dest.Night\n    Box(Modifier.fillMaxSize().cinemaBackground()')
patch(p,'            if (current != Dest.NowPlaying) TopBar(nav, current, onBarFocused = { memory.wantsFocus = false })\n            key(memory.id) {', '''            Row(Modifier.weight(1f).fillMaxWidth()) {
            if(!immersive) EchoCinemaRail(nav,current,railFocus) {memory.wantsFocus=false}
            key(memory.id) {''')
patch(p,'                    Modifier.weight(1f).fillMaxWidth()','                    Modifier.weight(1f).fillMaxHeight()\n                        .focusProperties {onEnter={if(!immersive && requestedFocusDirection!=FocusDirection.Enter) runCatching {(memory.focusKey?.let {memory.requesters[it]} ?: memory.entry)?.requestFocus()}};onExit={if(requestedFocusDirection==FocusDirection.Left && !immersive) railFocus.selectedFocus()}}')
patch(p,'            if (current != Dest.NowPlaying) EchoTvMiniPlayer(nav)', '            }\n            if (!immersive) EchoTvMiniPlayer(nav)')
patch(p,'        if (remote != null) TvCursor(remote.pointer)','        if (remote != null && current != Dest.Night) TvCursor(remote.pointer)')
patch(p,'                        .focusRestorer()\n                        .focusGroup(),','                        .focusGroup(),')
patch(p,'        Dest.Settings -> SettingsScreen(nav)','        Dest.Settings -> SettingsScreen(nav)\n        is Dest.Personal -> EchoTvProfile(nav,dest.section)\n        Dest.Night -> EchoTvNightDisplay(nav)')
# Keyboard mode can arrive after Compose has provisionally focused a lazy row.
# Keep the requested restore target until the first successful remote focus.
f=r/p;s=f.read_text();a=s.index('@Composable\nprivate fun EnterPage(');b=s.index('\nprivate const val REMEMBERED_WAIT_MS',a)
s=s[:a]+'''@Composable
private fun EnterPage(memory: PageMemory, pageFocus: FocusRequester) {
    val inputModes=LocalInputModeManager.current
    val restoreKey=remember(memory) {memory.focusKey}
    var entered by remember(memory) {mutableStateOf(false)}
    LaunchedEffect(memory) {
        withFrameNanos { }
        val since=SystemClock.uptimeMillis()
        launch {delay(REMEMBERED_WAIT_MS);memory.arrivals++}
        snapshotFlow {Triple(inputModes.inputMode,memory.arrivals,memory.wantsFocus)}.collect {(mode,_,wants)->
            if(mode!=androidx.compose.ui.input.InputMode.Keyboard || (entered && !wants)) return@collect
            withFrameNanos { }
            val key=if(!entered) restoreKey else memory.focusKey
            val remembered=key?.let {memory.requesters[it]}
            if(key!=null && remembered==null && SystemClock.uptimeMillis()-since<REMEMBERED_WAIT_MS) return@collect
            val target=remembered ?: memory.entry
            val success=runCatching {target?.requestFocus() ?: pageFocus.requestFocus(FocusDirection.Enter)}.getOrDefault(false)
            if(success) {entered=true;memory.wantsFocus=false}
        }
    }
}
'''+s[b:];f.write_text(s)
# Both body and navigation use the same quiet palette. Headers alone have serif typography.
p=tv('TvTheme')
patch(p,'import androidx.compose.ui.text.font.FontWeight','import androidx.compose.ui.text.font.FontWeight\nimport androidx.compose.ui.text.font.FontFamily')
for a,b in [('Color(0xFF000000)','Color(0xFF080A0C)'),('Color(0xFF171D1F)','Color(0xFF14181B)'),('Color(0xFF303A3D)','Color(0xFF20262A)'),('Color(0xFF465154)','Color(0xFF30373C)'),('RoundedCornerShape(20.dp)','RoundedCornerShape(12.dp)'),('val Pill: Shape = CircleShape','val Pill: Shape = RoundedCornerShape(9.dp)'),('val CardSquare = 156.dp','val CardSquare = 136.dp')]:patch(p,a,b)
for a in ['val Display = TextStyle(','val Headline = TextStyle(','val Title = TextStyle(']:patch(p,a,a+'fontFamily = FontFamily.Serif, ')
# Smaller editorial controls in the content area; navigation keeps a readable fixed target.
p=tv('TvKit')
patch(p,'if (memory.wantsFocus) memory.arrivals++','memory.arrivals++')
patch(p,'modifier = modifier.height(TvSizes.Button),','modifier = modifier.height(42.dp),')
patch(p,'start = if (icon != null) 22.dp else 28.dp, end = 28.dp','start = if (icon != null) 14.dp else 18.dp, end = 18.dp')
patch(p,'Text(label, style = TvType.Label, color = ink, maxLines = 1)','Text(label, style = TvType.Label.copy(fontSize=16.sp), color = ink, maxLines = 1)')
patch(p,'import androidx.compose.ui.unit.dp','import androidx.compose.ui.unit.dp\nimport androidx.compose.ui.unit.sp')
# Root gradient now supplies page colour; keep the night black canvas untouched.
p=tv('EchoTvProfile')
patch(p,'internal fun EchoTvProfile(nav:TvNav) {','internal fun EchoTvProfile(nav:TvNav,initialPage:String="Profile") {')
patch(p,'var page by rememberSaveable {mutableStateOf("Profile")}','''var page by rememberSaveable(initialPage) {mutableStateOf(initialPage)}
    val back:()->Unit={if(page!=initialPage) page=initialPage else if(!nav.back()) nav.goTab(Dest.Home)}''')
patch(p,'    BackHandler(enabled=page!="Profile") {page="Profile"}','    BackHandler(enabled=page!=initialPage) {back()}')
f=r/p;s=f.read_text().replace('{page="Profile"}', '{back()}').replace('"Night mode" -> {EchoTvNightSettings {back()};return}','"Night mode" -> {EchoTvNightSettings(nav) {back()};return}')
s=s.replace('    when(page) {','    when(page) {\n        "Settings" -> {EchoCinemaSettings(nav,back) {page=it};return}',1)
s=s.replace('EchoTvPanel(Modifier.width(250.dp).fillMaxHeight()) {','Column(Modifier.width(220.dp).fillMaxHeight().padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {')
s=s.replace('BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)', 'BoxWithConstraints(Modifier.fillMaxSize().cinemaBackground()')
s=s.replace('Pure black background · Artwork stays inside covers','Subtle graphite gradient · Artwork stays inside covers')
f.write_text(s)
# Night settings' implementation is supplied by the dedicated night component.
s=f.read_text();a=s.index('@Composable\ninternal fun EchoTvNightSettings(');b=s.index('\n@Composable\ninternal fun EchoTvPlaybackScreen',a);s=s[:a]+s[b:];f.write_text(s)
# This title is a display headline; preserve song-row and navigation sans serif text.
p=tv('TvBrowse');patch(p,'    TvPage {\n        when (canvas)', '    TvPage(title="Explore",subtitle="Find your next favourite.",scroll=TvScroll.List) {\n        when (canvas)')
patch(p,'TvPage(spacing = 20.dp)','TvPage(spacing = 20.dp,scroll=TvScroll.List)')
patch(p,'focusKey = "artists/${a.browseId}")','focusKey = "artists/${a.browseId}",entryFocus=a==c.artists.firstOrNull())')
p=tv('TvSearch')
patch(p,'Text("Search", style = TvType.Headline)','Text("What sounds good?", style = TvType.Headline)')
patch(p,'TvPillButton("Explore",','TvPillButton("Browse genres",')
print('ECHO Cinema sidebar, serif display type and graphite canvas applied')
p=tv('EchoTvProfile')
patch(p,'        item {TvToggleRow("Reduce motion"', '''        item {Column(Modifier.safeSides()) {
            Text("Background gradient",style=TvType.ItemTitle)
            EchoCinemaSlider(prefs.gradient.toFloat(),0f..100f,"Background gradient") {v->EchoTvPreferences.update {it.copy(gradient=v.toInt())}}
        }}
        item {TvToggleRow("Blur surrounding lyrics",AppSettings.ui.collectAsState().value.blurLyrics,{on->AppSettings.updateUi {it.copy(blurLyrics=on)}},Modifier.safeSides(),subtitle="Keep the sung line sharp in the player and Night mode")}
        item {TvToggleRow("Performance mode",prefs.performance,{on->EchoTvPreferences.update {it.copy(performance=on)}},Modifier.safeSides(),subtitle="Smaller covers and static lyric emphasis; keeps the Cinema layout")}
        item {TvToggleRow("Reduce motion"''')
# An editing field replaces its focusable pill; keep its real input registered.
p=tv('TvKitForms')
patch(p,'            val input = remember { FocusRequester() }','            val input = remember { FocusRequester() }\n            rememberTvFocus(focusKey,entryFocus || editNow,input)')
import subprocess
subprocess.run([sys.executable,str(Path(__file__).with_name('tv_cinema_tests.py')),str(r)],check=True)
