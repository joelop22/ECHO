"""Apply ECHO's native screen wiring to the pinned upstream revision."""
from pathlib import Path
import sys

root = Path(sys.argv[1])

def change(path, before, after):
    file = root / path
    text = file.read_text(encoding='utf-8')
    if before not in text:
        if after in text:
            return
        raise SystemExit(f'ECHO design patch no longer applies: {path}: {before[:90]}')
    file.write_text(text.replace(before, after, 1), encoding='utf-8')

change('app/src/main/java/com/opentune/MainActivity.kt',
       'if (welcome) WelcomeScreen(onDone = {}) else AppRoot(vm)',
       'if (welcome) com.opentune.ui.EchoWelcomeScreen(onDone = {}) else AppRoot(vm)')
app = 'app/src/main/java/com/opentune/ui/AppRoot.kt'
change(app, '                            HomeScreen(', '                            EchoHomeScreen(')
change(app, 'LibraryScreen(contentPadding = content, actions = actions, nav = libraryNav)',
       'EchoLibraryScreen(contentPadding = content, actions = actions, nav = libraryNav)')
before = '''                            SearchScreen(
                                contentPadding = content,
                                currentVideoId = song?.videoId,
                                isPlaying = isPlaying,
                                onPlay = { vm.play(it, "Search") },
                                onPlayNext = vm::playNext,
                                onAddToQueue = vm::addToQueue,
                                onBrowse = { item: BrowseItem -> nav.openBrowse(item.browseId, item.type) },
                                onRecognize = { pages.open("recognize") },
                                onOpenList = { list ->
                                    list.playlistId?.let { pages.open("playlist/${Uri.encode(it)}") } ?: list.browseId?.let { nav.openBrowse(it) }
                                },
                                explore = {
                                    ExploreScreen(content, onMoodClick = openMood, onItemClick = openItem, showHeader = false)
                                },
                            )'''
after = '''                            EchoSearchScreen(
                                contentPadding = content,
                                currentVideoId = song?.videoId,
                                isPlaying = isPlaying,
                                onPlay = { vm.play(it, "Search") },
                                onPlayNext = vm::playNext,
                                onAddToQueue = vm::addToQueue,
                                onBrowse = { item: BrowseItem -> nav.openBrowse(item.browseId, item.type) },
                                onProfile = { pages.open("profile") },
                            )'''
change(app, before, after)
change(app, 'onSettings = { pages.open("settings") }, onListening = { pages.open("listening") },',
       'onSettings = { pages.open("echo-settings") }, onListening = { pages.open("listening") },')
change(app, 'onTogether = { pages.open("echo-together") }, onAccount = { pages.open("settings?page=account") }) }',
       '''onTogether = { pages.open("echo-together") }, onAccount = { pages.open("settings?page=account") },
                            onAppearance = { pages.open("echo-appearance") }, onPlayback = { pages.open("settings?page=playback") },
                            onBackup = { pages.open("settings?page=data") }, onAbout = { pages.open("settings?page=about") }) }
                        page("echo-settings") { EchoSettingsScreen(content, onBack = { nav.popBackStack() }, open = { pages.open(it) }) }
                        page("echo-appearance") { EchoAppearanceScreen(content, onBack = { nav.popBackStack() },
                            onReplay = { dive = 0f; opening = true }, onAdvanced = { pages.open("settings?page=look") }) }''')
change('app/src/main/java/com/opentune/ui/player/PlayerScreen.kt',
       '    PlayerLayout(\n        PlayerUiState(', '    com.opentune.ui.EchoPlayerLayout(\n        PlayerUiState(')

# The black canvas is a product requirement, including upgraded installations
# that still remember upstream theme and artwork-wash preferences.
theme = 'app/src/main/java/com/opentune/ui/theme/Theme.kt'
change(theme, '    val dark = settings.isDark()', '    val dark = true')
change(theme, '    val scheme = if (dark && settings.pureBlack) base.toPureBlack() else base',
       '''    val scheme = base.toPureBlack().copy(
        background = Color.Black, surface = Color.Black,
        primary = Color(0xFFE2EBED), onPrimary = Color.Black,
        surfaceContainer = Color(0xFF111416), surfaceContainerHigh = Color(0xFF191D20),
        surfaceContainerHighest = Color(0xFF22282B), onSurface = Color(0xFFF3F5F6),
        onSurfaceVariant = Color(0xFFA8B0B6), outline = Color(0xFF657078),
    )''')
change('app/src/main/java/com/opentune/ui/components/Glass.kt',
       '''            style = if (posterLayout()) MaterialTheme.typography.displaySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Black, letterSpacing = (-0.5).sp)
            else MaterialTheme.typography.displaySmall,''',
       '''            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, letterSpacing = (-0.6).sp),''')
wash = 'app/src/main/java/com/opentune/ui/browse/BrowseScreens.kt'
file = root / wash
text = file.read_text(encoding='utf-8')
start = text.index('internal fun Modifier.coverWash(')
end = text.index('\n/** The theme\'s own background', start)
text = text[:start] + '''internal fun Modifier.coverWash(tint: Color, artwork: String? = null, bleed: com.opentune.ui.PageBleed? = null): Modifier =
    this.background(Color.Black)
''' + text[end:]
file.write_text(text, encoding='utf-8')
print('ECHO native screens, player and black-glass theme applied')

# Route every personal-space destination to ECHO, including existing deep links.
path = root / app
s = path.read_text()
a = s.index('                            SettingsScreen(\n', s.index('page("settings?page={page}"'))
b = s.index('\n                        }\n                        page("discord-login")', a)
s = s[:a] + '''                            when (e.arguments?.getString("page")) {
                                "about" -> EchoAboutScreen(content) { nav.popBackStack() }
                                "playback" -> EchoPlaybackScreen(content) { nav.popBackStack() }
                                "account" -> EchoAccountScreen(content, { nav.popBackStack() }, { pages.open("login") }, { pages.open("connect") })
                                "data" -> EchoBackupScreen(content) { nav.popBackStack() }
                                "audio" -> EchoSoundScreen(content) { nav.popBackStack() }
                                "look" -> EchoAppearanceScreen(content, { nav.popBackStack() }, { dive = 0f; opening = true }, {})
                                else -> EchoSettingsScreen(content, { nav.popBackStack() }) { pages.open(it) }
                            }''' + s[b:]
s = s.replace('LikedScreen(content, actions, onBack = { nav.popBackStack() })', 'EchoCollectionScreen("liked", "liked", content, actions) { nav.popBackStack() }')
s = s.replace('LocalPlaylistScreen(e.arguments?.getString("id").orEmpty(), content, actions, onBack = { nav.popBackStack() })', 'EchoCollectionScreen(e.arguments?.getString("id").orEmpty(), "local", content, actions, onSearch = openSearch) { nav.popBackStack() }')
s = s.replace('CollectionScreen(e.arguments?.getString("id").orEmpty(), content, actions, onBack = { nav.popBackStack() })', 'EchoCollectionScreen(e.arguments?.getString("id").orEmpty(), "remote", content, actions) { nav.popBackStack() }')
s = s.replace('EqualizerScreen(content, onBack = { nav.popBackStack() })', 'EchoSoundScreen(content) { nav.popBackStack() }')
s = s.replace('LocalMusicScreen(content, actions, onBack = { nav.popBackStack() })', 'EchoLocalScreen(content, actions) { nav.popBackStack() }')
s = s.replace('com.opentune.ui.library.ListeningProfileScreen(content, onBack = { nav.popBackStack() })', 'EchoListeningScreen(content, actions) { nav.popBackStack() }')
s = s.replace('DownloadsScreen(content, actions, onBack = { nav.popBackStack() }, onOpenList = { id -> pages.open("downloaded/${Uri.encode(id)}") })', 'EchoDownloadsScreen(content, actions) { nav.popBackStack() }')
a = s.index('                            ArtistScreen(\n', s.index('page("artist/{id}"'))
b = s.index('\n                        }\n                        page(', a)
s = s[:a] + '''                            EchoArtistScreen(e.arguments?.getString("id").orEmpty(), content, actions,
                                onBack = { nav.popBackStack() }, onBrowse = { nav.openBrowse(it) })''' + s[b:]
path.write_text(s)

# Shared secondary-page components use the same compact ECHO header and glass groups.
p = root / 'app/src/main/java/com/opentune/ui/components/Glass.kt'
s = p.read_text(); a = s.index('    Column(', s.index('fun PageHeader(')); b = s.index('\n}\n', a)
s = s[:a] + '''    Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp)) {
        com.opentune.ui.EchoHeading(title, onBack, action = actions)
    }''' + s[b:]; p.write_text(s)
p = root / 'app/src/main/java/com/opentune/ui/components/SettingsComponents.kt'
s = p.read_text(); a = s.index('    // The Poster layout lists', s.index('fun GroupCard(')); b = s.index('\n}\n', a)
s = s[:a] + '''    Column(modifier.fillMaxWidth().padding(horizontal = 22.dp)
        .glass(RoundedCornerShape(24.dp)), content = content)''' + s[b:]
s = s.replace('com.opentune.ui.theme.tr(text).uppercase()', 'com.opentune.ui.theme.tr(text)')
s = s.replace('Modifier.padding(start = 72.dp)', 'Modifier.padding(horizontal = 18.dp)')
s = s.replace('MaterialTheme.colorScheme.outlineVariant,', 'MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),')
s = s.replace('Modifier.size(26.dp)', 'Modifier.size(22.dp)').replace('Box(Modifier.width(26.dp))','Box(Modifier.width(14.dp))')
p.write_text(s)
# The two remaining backend-heavy workflows keep their parsing/session state,
# with ECHO's header, glass groups, spacing and a black page behind them.
for relative in ['ui/spotify/ImportScreen.kt', 'ui/connect/ConnectUi.kt', 'ui/together/TogetherScreen.kt']:
    p = root / ('app/src/main/java/com/opentune/' + relative)
    s = p.read_text().replace('contentPadding = contentPadding, modifier = Modifier.fillMaxSize()', 'contentPadding = PaddingValues(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding() + 24.dp), modifier = Modifier.fillMaxSize().background(Color.Black)')
    p.write_text(s)
print('ECHO personal-space, collection, artist, offline and listening routes applied')

change(app, 'com.opentune.ui.connect.ConnectScreen(content, entry.arguments?.getString("join"), onBack = { nav.popBackStack() })',
       'EchoDevicesScreen(content, vm, entry.arguments?.getString("join")) { nav.popBackStack() }')

# User-controlled liquid-glass depth and accents, independent of old theme presets.
change('core/src/main/java/com/opentune/data/settings/AppSettings.kt', 'data class InterfaceSettings(',
       'data class InterfaceSettings(\n    val echoGlassIntensity: Float = 0.7f,\n    val echoAccent: Int = 0xFFE2EBED.toInt(),')
change(theme, '    val dark = true', '    val echoUi by com.opentune.data.settings.AppSettings.ui.collectAsState()\n    val dark = true')
change(theme, 'primary = Color(0xFFE2EBED), onPrimary = Color.Black,', 'primary = Color(echoUi.echoAccent), onPrimary = Color.Black,')
change(theme, '            LocalArtworkSeed provides artworkSeed,', '            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface,\n            LocalArtworkSeed provides artworkSeed,')
glass = 'app/src/main/java/com/opentune/ui/components/Glass.kt'
change(glass, 'body.webLens(backdrop, shape, film, dark, lite) {', 'body.webLens(backdrop, shape, film, dark, lite, intensity = ui.echoGlassIntensity) {')
change(glass, '    overlay: DrawScope.() -> Unit = {},', '    intensity: Float = 0.7f,\n    overlay: DrawScope.() -> Unit = {},')
change(glass, 'val depth = lensDepth(22.dp.toPx(), size.minDimension)', 'val depth = lensDepth((12f + 20f * intensity.coerceIn(0f, 1f)).dp.toPx(), size.minDimension)')
change(glass, 'val depth = lensDepth(30.dp.toPx(), size.minDimension)', 'val depth = lensDepth((16f + 20f * ui.echoGlassIntensity.coerceIn(0f, 1f)).dp.toPx(), size.minDimension)')
# The room's original page included a separate chat dock; ECHO uses its shared capsule.
change(app, 'com.opentune.ui.together.TogetherScreen(content, entry.arguments?.getString("code"), onBack = { nav.popBackStack() })',
       'EchoRoomScreen(content, vm, entry.arguments?.getString("code"), { nav.popBackStack() }, { pages.open("connect") }, openSearch)')
# Import keeps its matching and review engine, with the agreed ECHO file workflow.
p = root / 'app/src/main/java/com/opentune/ui/spotify/ImportScreen.kt'
s = p.read_text().replace('Paste a Spotify or YouTube Music link, share one to ECHO, or pick a CSV export. Songs play from YouTube Music. No sign-in needed.',
    'Use Exportify to export your playlists, then choose the file here. You can also paste a playlist link.')
s = s.replace('Text("CSV file")', 'Text("Choose exported file")')
s = s.replace('Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)', 'Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp)')
p.write_text(s)
p = root / 'app/src/main/java/com/opentune/ui/spotify/ImportScreen.kt'
s = p.read_text()
if 'import androidx.compose.foundation.background' not in s:
    s = s.replace('package com.opentune.ui.spotify', 'package com.opentune.ui.spotify\n\nimport androidx.compose.foundation.background', 1)
p.write_text(s)
change(app, 'com.opentune.ui.library.ListeningHistoryScreen(content, actions, onBack = { nav.popBackStack() })',
       'EchoHistoryScreen(content, actions) { nav.popBackStack() }')
# The file action accepts Exportify's ZIP bundle as well as one CSV, just like
# the in-app export receiver; decoding ZIP bytes as text silently lost songs.
p = root / 'app/src/main/java/com/opentune/ui/spotify/ImportScreen.kt'
s = p.read_text()
before = '''                val (name, body) = withContext(Dispatchers.IO) { fileName(context, uri) to context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }
                val tracks = PlaylistCsv.parse(body)
                if (tracks.isEmpty()) error("No songs found in that file. It needs track name and artist columns.")
                text = ""
                Preview.Ready(Found.FromCsv(name.substringBeforeLast('.').ifBlank { "Imported playlist" }, tracks))'''
after = '''                val (name, bytes) = withContext(Dispatchers.IO) { fileName(context, uri) to context.contentResolver.openInputStream(uri)!!.use { it.readBytes() } }
                val lists = ExportedPlaylists.read(name, bytes)
                if (lists.isEmpty()) error("No songs found. Choose an Exportify CSV or ZIP with track name and artist columns.")
                text = ""
                Preview.Ready(if (lists.size == 1) Found.FromCsv(lists.first().name, lists.first().tracks) else Found.FromBundle(lists))'''
if before not in s: raise SystemExit('ECHO playlist file picker patch no longer applies')
p.write_text(s.replace(before, after, 1).replace('arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/vnd.ms-excel", "*/*")', 'arrayOf("text/csv", "application/zip", "application/x-zip-compressed", "text/plain", "application/vnd.ms-excel", "*/*")'))

change(app, 'EchoTogetherScreen(content, onRoom = { pages.open("together") }, onDevices = { pages.open("connect") })',
       'EchoTogetherScreen(content, onRoom = { pages.open("together") }, onDevices = { pages.open("connect") }, onJoin = { pages.open("together?code=join") })')
# RenderEffect/lens and Haze's Surface-backed blur need an accelerated View.
# Software drawing (previews, accessibility captures and tests) must use the
# existing solid-glass fallback instead of asking RenderScript for no Surface.
change(glass, '    val sampled = backdropBlurOn()',
       '    val hardware = androidx.compose.ui.platform.LocalView.current.isHardwareAccelerated && !androidx.compose.ui.platform.LocalInspectionMode.current\n    val sampled = backdropBlurOn() && hardware')
change(glass, 'LocalHazeState provides haze.takeIf { !ui.reduceBlur },',
       'LocalHazeState provides haze.takeIf { !ui.reduceBlur && hardware },')
# ECHO has a black status/header area, not the inherited automatic frost strip.
# Page controls still use the recorded native liquid-glass backdrop below.
change(glass, '            TopEdgeFrost(Modifier.align(Alignment.TopCenter).pageBleed(bleed))',
       '            // ECHO keeps the page header and status area plain black.')

# AppRoot has a second inherited frost overlay independent of GlassPage.
# Remove it even for upgraded installs with the old preference still enabled.
change(app, '            if (chromeRoute && route != "liked" && route != "playlist/{id}" && route != "collection/{id}") com.opentune.ui.components.TopEdgeFrost(Modifier.align(Alignment.TopCenter))',
       '            // ECHO headers stay clear: safe insets, no page-wide fade overlay.')

# Fully-open sheets must not retain the alpha-zero mini-player replica above controls.
change('app/src/main/java/com/opentune/ui/components/PlayerSheet.kt',
       '        if (miniBar != null) {', '        if (miniBar != null && p() < FACE_FROM) {')
# Wall-clock animation: slow frames must not lengthen the opening artificially.
opening = root/'app/src/main/java/com/opentune/ui/components/OpeningReveal.kt'
s=opening.read_text();a=s.index('    var progress = 0f',s.index('private suspend fun runPhase('));b=s.index('\n}\n',a)
s=s[:a]+'''    target.animateTo(1f, androidx.compose.animation.core.tween(ms, easing = easing)) {
        onProgress(value)
    }'''+s[b:]
s=s.replace('private const val SETTLE_MS = 620','private const val SETTLE_MS = 100').replace('private const val HOLD_MS = 60L','private const val HOLD_MS = 0L').replace('private const val DIVE_MS = 900','private const val DIVE_MS = 240')
opening.write_text(s)
