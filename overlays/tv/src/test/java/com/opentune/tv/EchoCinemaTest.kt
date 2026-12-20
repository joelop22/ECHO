package com.opentune.tv

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.opentune.data.history.History
import com.opentune.data.library.LibraryStore
import com.opentune.data.model.Song
import com.opentune.data.settings.AppSettings
import com.opentune.data.lyrics.LyricLine
import com.opentune.data.lyrics.Lyrics
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDateTime

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35],qualifiers="w960dp-h540dp-land-television-xhdpi",application=Application::class)
class EchoCinemaTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    private lateinit var nav:TvNav
    private val song=Song("night-fixture","Blue Hour","Northline","https://fixture.invalid/art","3:46")
    private val lyrics=Lyrics.Synced(listOf("The fog keeps secrets","Let the city fade","Into the blue").mapIndexed {i,t->LyricLine(i*4_000L,i*4_000L+3500,t,emptyList(),false)},"test")
    @Before fun setup() {
        val app=ApplicationProvider.getApplicationContext<Application>()
        AppSettings.init(app);LibraryStore.init(app);History.init(app);EchoTvPreferences.init(app)
        EchoTvPreferences.update {EchoTvAppearance()}
        nav=TvNav(mutableStateListOf(Dest.Home),TvPlayer(app,connectNow=false,findWords={_,_->kotlinx.coroutines.flow.flowOf(lyrics)}))
    }
    @After fun cleanup() {EchoTvPreferences.update {EchoTvAppearance()}}
    @Suppress("UNCHECKED_CAST") private fun field(name:String,value:Any?) {
        val f=nav.player.player.javaClass.getDeclaredField(name).apply {isAccessible=true}
        (f.get(nav.player.player) as MutableStateFlow<Any?>).value=value
    }
    private fun playing() {field("_currentSong",song);field("_queue",listOf(song));field("_currentIndex",0);field("_durationMs",226_000L);nav.open(Dest.NowPlaying)}
    private fun show(content:@Composable ()->Unit) {
        var input:androidx.compose.ui.input.InputModeManager?=null
        compose.setContent {input=LocalInputModeManager.current;TvTheme {CompositionLocalProvider(LocalInspectionMode provides true,LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler {
            Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888).apply {eraseColor(0xFF70A0C0.toInt())}.asImage()
        }) {Box(Modifier.fillMaxSize().background(Color.Black)) {content()}}}}
        compose.runOnIdle {input!!.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard)}
        compose.waitForIdle()
    }
    private fun capture(name:String?=null):Bitmap {
        compose.waitForIdle();val view=compose.activity.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
        val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888);view.draw(Canvas(b))
        if(name!=null) File("build/screenshots/$name.png").apply {parentFile!!.mkdirs()}.outputStream().use {b.compress(Bitmap.CompressFormat.PNG,100,it)}
        return b
    }
    @Test fun blackNightIsEmptyAndEveryPixelIsBlack() {
        playing();EchoTvPreferences.update {it.copy(nightView="Black screen",nightBrightness=100)};nav.open(Dest.Night)
        show {TvShell(nav)}
        compose.onNodeWithTag("echo-tv-night-black").assertIsDisplayed()
        compose.onNodeWithText(song.title).assertDoesNotExist()
        compose.onNodeWithTag("echo-tv-navigation").assertDoesNotExist()
        compose.onNodeWithContentDescription("Play").assertDoesNotExist()
        compose.onNodeWithTag("echo-tv-mini-player").assertDoesNotExist()
        val b=capture("cinema-night-black")
        val pixels=IntArray(b.width*b.height);b.getPixels(pixels,0,b.width,0,0,b.width,b.height)
        assertTrue("Black night contains visible pixels",pixels.all {it==android.graphics.Color.BLACK})
        b.recycle()
    }
    @Test fun artworkNightIsCenteredAndBrightnessReallyDimsIt() {
        var brightness by mutableIntStateOf(100)
        show {EchoNightContent(song,Words.Ready(lyrics),4500,226000,"Artwork",brightness)}
        val art=compose.onNodeWithTag("echo-night-artwork").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val group=compose.onNodeWithTag("echo-night-artwork-group").fetchSemanticsNode().boundsInRoot
        val root=compose.onRoot().fetchSemanticsNode().boundsInRoot
        assertEquals(root.center.x,group.center.x,2f);assertEquals(root.center.y,group.center.y,2f)
        compose.onNodeWithText(song.artist).assertIsDisplayed()
        compose.onNodeWithTag("echo-night-track-info").assertDoesNotExist()
        compose.onNodeWithContentDescription("Play").assertDoesNotExist()
        val bright=capture("cinema-night-artwork")
        val brightRed=android.graphics.Color.red(bright.getPixel(art.center.x.toInt(),art.center.y.toInt()));bright.recycle()
        compose.runOnIdle {brightness=25}
        val dim=capture("cinema-night-artwork-dim")
        val dimRed=android.graphics.Color.red(dim.getPixel(art.center.x.toInt(),art.center.y.toInt()));dim.recycle()
        assertTrue("Brightness must change the displayed artwork: $brightRed / $dimRed",brightRed>30 && dimRed<brightRed*.4f)
    }
    @Test fun lyricsNightHasSmallCornerMetadataAndCenteredTimedWords() {
        var position by mutableLongStateOf(4500)
        show {EchoNightContent(song,Words.Ready(lyrics),position,226000,"Lyrics",45)}
        val info=compose.onNodeWithTag("echo-night-track-info").fetchSemanticsNode().boundsInRoot
        val current=compose.onNodeWithText("Let the city fade").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val root=compose.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue(info.bottom<root.center.y && info.right<root.center.x)
        assertEquals(root.center.x,current.center.x,2f)
        compose.onNodeWithContentDescription("Seek").assertDoesNotExist()
        capture("cinema-night-lyrics").recycle()
        compose.runOnIdle {position=8500}
        compose.onNodeWithText("The fog keeps secrets").assertDoesNotExist()
        assertEquals("Into the blue",echoLyricWindow(lyrics,position,226000).current)
    }
    @Test fun nightSettingsPersistSelectionAndOpenTheSeparatePage() {
        playing();nav.goTab(Dest.Personal("Night mode"));show {TvShell(nav)}
        compose.onNodeWithText("Artwork").performClick()
        compose.onNodeWithTag("slider:Night brightness").performSemanticsAction(SemanticsActions.SetProgress) {it(35f)}
        compose.runOnIdle {EchoTvPreferences.init(ApplicationProvider.getApplicationContext<Application>());assertEquals("Artwork",EchoTvPreferences.state.value.nightView);assertEquals(35,EchoTvPreferences.state.value.nightBrightness)}
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Start night mode"))
        compose.onNodeWithText("Start night mode").performClick()
        compose.runOnIdle {assertEquals(Dest.Night,nav.current)}
        compose.onNodeWithTag("echo-night-artwork").assertIsDisplayed()
        compose.onNodeWithTag("echo-tv-navigation").assertDoesNotExist()
        compose.runOnIdle {nav.back()}
        compose.onNodeWithText("Start night mode").assertIsFocused()
    }
    @Test fun directionKeyLeavesNightWithoutSkippingTheSong() {
        playing();EchoTvPreferences.update {it.copy(nightView="Artwork",night=true)};nav.open(Dest.Night)
        show {TvShell(nav)}
        compose.onNodeWithTag("echo-tv-night-page").performKeyInput {pressKey(Key.DirectionRight)}
        compose.runOnIdle {assertEquals(Dest.NowPlaying,nav.current);assertEquals(song,nav.player.currentSong.value);assertFalse(EchoTvPreferences.state.value.night)}
        compose.onNodeWithContentDescription("Play").assertIsFocused()
    }
    @Test @Config(qualifiers="w720dp-h405dp-land-television-xhdpi")
    fun compactRailKeepsAllDestinationsAndProfileReachable() {
        nav.goTab(Dest.Search);show {TvShell(nav)}
        compose.onNodeWithText("Search").requestFocus()
        listOf("Home","Explore","Library","Together","Devices","Settings").forEach {name->
            compose.onNode(isFocused()).performKeyInput {pressKey(Key.DirectionDown)}
            compose.onNodeWithText(name).assertIsFocused().assertIsDisplayed()
        }
        compose.onNodeWithText("Settings").performKeyInput {pressKey(Key.DirectionDown)}
        compose.onNodeWithContentDescription("Profile").assertIsFocused().assertIsDisplayed()
        capture("cinema-compact-navigation").recycle()
    }
    @Test @Config(qualifiers="w720dp-h405dp-land-television-xhdpi")
    fun compactPlayerKeepsLongTitlesAndLyricsAboveTheActions() {
        playing();field("_currentSong",song.copy(title="A very long recording title that should never push playback controls outside the television"))
        show {TvShell(nav)}
        val root=compose.onNodeWithTag("echo-tv-full-player").fetchSemanticsNode().boundsInRoot
        val night=compose.onNodeWithContentDescription("Night").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(night.bottom<=root.bottom)
        compose.onNodeWithContentDescription("Lyrics").performClick()
        compose.onNodeWithTag("echo-lyric-current").assertIsDisplayed()
        val line=compose.onNodeWithTag("echo-lyric-current").fetchSemanticsNode().boundsInRoot
        val dock=compose.onNodeWithTag("echo-tv-player-dock").fetchSemanticsNode().boundsInRoot
        assertTrue("Compact lyrics must stay clear of transport",line.bottom<dock.top)
        compose.onNodeWithContentDescription("Night").assertIsDisplayed()
        capture("cinema-compact-lyrics").recycle()
    }
    @Test fun clickingACardFromTheSidebarReturnsToThatCardAfterBack() {
        LibraryStore.createPlaylist("Cinema first",song);LibraryStore.createPlaylist("Cinema second",song)
        nav.goTab(Dest.Library);show {TvShell(nav)}
        compose.onNodeWithText("Library").requestFocus()
        compose.onNodeWithText("Cinema second").performClick()
        compose.runOnIdle {assertTrue(nav.current is Dest.Local);nav.back()}
        compose.onNodeWithText("Cinema second").assertIsFocused()
    }
    @Test fun diagnosticsCanBeReadUsingTheRemoteOnACompactTv() {
        nav.goTab(Dest.Personal("Diagnostics"));show {TvShell(nav)}
        compose.waitUntil(5000) {compose.onAllNodes(hasText("Heap:",substring=true)).fetchSemanticsNodes().isNotEmpty()}
        compose.onNode(hasText("Heap:",substring=true)).requestFocus()
        compose.onNode(hasText("Heap:",substring=true)).assertIsFocused().assertIsDisplayed()
        compose.onNode(isFocused()).performKeyInput {pressKey(Key.DirectionDown)}
        compose.onNode(hasText("Performance mode:",substring=true)).assertIsFocused().assertIsDisplayed()
    }
    @Test fun scheduleUsesOneNightWindowAcrossMidnight() {
        assertNull(EchoNightRules.scheduleWindow(LocalDateTime.parse("2026-12-19T21:59")))
        assertEquals("2026-12-19",EchoNightRules.scheduleWindow(LocalDateTime.parse("2026-12-19T22:00")))
        assertEquals("2026-12-19",EchoNightRules.scheduleWindow(LocalDateTime.parse("2026-12-20T02:00")))
        assertNull(EchoNightRules.scheduleWindow(LocalDateTime.parse("2026-12-20T06:00")))
        assertEquals("Artwork",EchoNightRules.canonical("Dim player"));assertEquals("Black screen",EchoNightRules.canonical("Dark screen"))
    }
}
