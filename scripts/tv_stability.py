"""TV-only runtime budgets and non-pinning lazy-row focus restoration."""
from pathlib import Path
import sys
r=Path(sys.argv[1])
def patch(path,old,new):
 p=r/path;s=p.read_text()
 if old not in s:raise SystemExit(f'TV stability patch missing {path}: {old[:80]}')
 p.write_text(s.replace(old,new,1))
def tv(n):return f'tv/src/main/java/com/opentune/tv/{n}.kt'
patch('tv/build.gradle.kts','versionCode = appVersionCode','versionCode = 14')
patch('tv/build.gradle.kts','versionName = appVersionName','versionName = "0.6.1"')
# Never fall back to another release key: this update must install over the retained TV APK.
patch('tv/build.gradle.kts','signingConfig = if (unsignedRelease) null else (signingConfigs.findByName("release") ?: signingConfigs.getByName("debug"))','signingConfig = if (unsignedRelease) null else signingConfigs.getByName("debug")')
patch(tv('TvApp'),'.maxSizePercent(context, 0.15)', '.maxSizeBytes((Runtime.getRuntime().maxMemory()/16).coerceIn(4L*1024*1024,24L*1024*1024))')
patch(tv('TvApp'),'.crossfade(100)', '.crossfade(false)')
# No lazy item is held pinned after leaving a row; restore only a mounted child.
for name in ('TvKit','TvSearch'):
 p=r/tv(name);s=p.read_text();assert '.focusRestorer()' in s
 p.write_text(s.replace('.focusRestorer()', '.echoShelfFocus()').replace('import androidx.compose.ui.focus.focusRestorer\n',''))
patch(tv('TvKit'),'import androidx.compose.runtime.Composable','import androidx.compose.runtime.Composable\nimport androidx.compose.runtime.collectAsState')
patch(tv('TvKit'),'val request = remember(url, px) {\n                ImageRequest.Builder(context).data(artUrl(url, px)).size(px).crossfade(false).build()', '''val preferences by EchoTvPreferences.state.collectAsState()
            val pixels=if(preferences.performance) minOf(px,if(px>TvArt.Row) 480 else 256) else px
            val request = remember(url, pixels) {
                ImageRequest.Builder(context).data(artUrl(url, pixels)).size(pixels).crossfade(false).build()''')
# Audio and image memory share the same process. This script runs only in --tv builds;
# phone and PC budgets are unchanged. Keep a byte ceiling even for high bitrate files.
p='core/src/main/java/com/opentune/playback/PlaybackService.kt'
patch(p,'const val FAR_BUFFER_BYTES = 48 * 1024 * 1024','val FAR_BUFFER_BYTES = (Runtime.getRuntime().maxMemory()/8).coerceIn(4L*1024*1024,24L*1024*1024).toInt()')
patch(p,'const val FAR_BUFFER_MS = 15 * 60 * 1000','const val FAR_BUFFER_MS = 90 * 1000')
patch(p,'const val BACK_BUFFER_MS = 30_000','const val BACK_BUFFER_MS = 5_000')
patch(p,'.setBufferDurationsMsForStreaming(30_000, FAR_BUFFER_MS, 500, 2_000)','.setBufferDurationsMsForStreaming(15_000, FAR_BUFFER_MS, 500, 2_000)')
patch(p,'// The byte ceiling decides, not the time one: a whole song at CD\n            // quality, a couple of minutes at 24-bit/96 kHz, so a fetched track is\n            // fetched once and seeks within it are instant. 8 MB held only about\n            // 15 s of hi-res FLAC, and any dip in the connection stalled it.', '// TV shares a small heap with the scrolling UI. Bound compressed audio\n            // by bytes; cached audio on disk remains available for seeking.')
patch(p,'// However heavy the stream, at least the minimum time ahead is held.', '// The byte ceiling takes precedence for very high bitrate audio.')
patch(p,'.setPrioritizeTimeOverSizeThresholds(true)','.setPrioritizeTimeOverSizeThresholds(false)')
patch(p,'.setBufferDurationsMsForStreaming((AUDITION_AHEAD_MS + 10_000).toInt(), (AUDITION_AHEAD_MS + 20_000).toInt(), 500, 1_000)\n                        .setPrioritizeTimeOverSizeThresholds(true)', '''.setBufferDurationsMsForStreaming((AUDITION_AHEAD_MS + 10_000).toInt(), (AUDITION_AHEAD_MS + 20_000).toInt(), 500, 1_000)
                        .setTargetBufferBytes(4 * 1024 * 1024)
                        .setPrioritizeTimeOverSizeThresholds(false)''')
# A progress tick need not rebuild the complete lyrics column or map every synced line.
p=tv('EchoTvNight')
patch(p,'val window=echoLyricWindow(words.lyrics,position,duration)', '''val window by remember(words,duration) {derivedStateOf {echoLyricWindow(words.lyrics,positionState.value,duration)}}''')
patch(p,'    BoxWithConstraints(modifier) {\n    val compact=', '    val positionState=rememberUpdatedState(position)\n    BoxWithConstraints(modifier) {\n    val compact=')
# Avoid a fresh full text list on every 200ms playback tick (only three neighbours are shown).
pth=r/p;s=pth.read_text();a=s.index('internal fun echoLyricWindow(');b=s.index('\n@Composable',a)
s=s[:a]+'''internal fun echoLyricWindow(lyrics:Lyrics,position:Long,duration:Long):EchoLyricWindow {
    return when(lyrics) {
        is Lyrics.Synced -> {
            val index=activeLine(lyrics.lines,position+lyricsOffset(null,lyrics))
            EchoLyricWindow(lyrics.lines.getOrNull(index-1)?.text.orEmpty(),lyrics.lines.getOrNull(index)?.text.orEmpty(),lyrics.lines.getOrNull(index+1)?.text.orEmpty(),index)
        }
        is Lyrics.Plain -> {
            val lines=lyrics.text.lines().map {it.trim()}.filter {it.isNotBlank()}
            val index=if(duration>0) ((position.toDouble()/duration).coerceIn(0.0,.999)*lines.size).toInt() else 0
            EchoLyricWindow(lines.getOrNull(index-1).orEmpty(),lines.getOrNull(index).orEmpty(),lines.getOrNull(index+1).orEmpty(),index)
        }
    }
}
''' + s[b:];pth.write_text(s)
print('ECHO TV 0.6.1: release identity, bounded images/audio, safe shelf focus and crash diagnostics')

# Shelf restoration is based on live controls, not reusable lazy-layout node IDs.
patch(tv('TvKit'),'    val state = remember(req, focusKey) { TvFocusState(req, interactions, focusKey, hover) }', '''    val state = remember(req, focusKey) { TvFocusState(req, interactions, focusKey, hover) }
    val shelf=LocalEchoShelfFocus.current
    DisposableEffect(shelf,req) {
        shelf?.mounted?.add(req)
        onDispose {shelf?.remove(req)}
    }''')
patch(tv('TvKit'),'    val memory = LocalPageMemory.current\n    val click:', '    val memory = LocalPageMemory.current\n    val shelf=LocalEchoShelfFocus.current\n    val click:')
patch(tv('TvKit'),'                    memory?.focusKey = state.key','                    memory?.focusKey = state.key\n                    shelf?.last=state.requester')
patch(tv('TvKit'),'CompositionLocalProvider(LocalBringIntoViewSpec provides spec) {\n            LazyRow(', 'CompositionLocalProvider(LocalBringIntoViewSpec provides spec,LocalEchoShelfFocus provides remember {EchoShelfFocus()}) {\n            LazyRow(')
p=Path(r/tv('TvSearch'));s=p.read_text();a=s.index('private fun RecentSearches(');b=s.index('\n/**',a)
part=s[a:b];part=part.replace('    Column(Modifier.fillMaxWidth()) {','    CompositionLocalProvider(LocalEchoShelfFocus provides remember {EchoShelfFocus()}) {\n    Column(Modifier.fillMaxWidth()) {',1).rstrip()+'\n}\n'
s=s[:a]+part+s[b:]
if 'import androidx.compose.runtime.CompositionLocalProvider' not in s:s=s.replace('import androidx.compose.runtime.Composable','import androidx.compose.runtime.Composable\nimport androidx.compose.runtime.CompositionLocalProvider',1)
p.write_text(s)
# Kotlin 2.4 requires R8 >=9.1.29; AGP 8.10's bundled shrinker is older.
p=r/'build.gradle.kts';s=p.read_text();p.write_text('''buildscript {
    repositories { google(); mavenCentral(); maven { url = uri("https://storage.googleapis.com/r8-releases/raw") } }
    dependencies { classpath("com.android.tools:r8:9.1.29") }
}

'''+s)
