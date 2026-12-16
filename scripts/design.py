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
