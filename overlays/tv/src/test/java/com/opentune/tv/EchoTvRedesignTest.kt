package com.opentune.tv

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.opentune.data.history.History
import com.opentune.data.library.LibraryStore
import com.opentune.data.model.Song
import com.opentune.data.model.ShelfItem
import com.opentune.data.model.HomeShelf
import com.opentune.data.settings.AppSettings
import com.opentune.playback.SleepTimer
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35],qualifiers="w960dp-h540dp-land-television-xhdpi",application=Application::class)
class EchoTvRedesignTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    private lateinit var nav:TvNav
    private val songs=listOf("Blue Hour","Afterglow","Night Drive","Malare").mapIndexed {i,t->Song("echo$i",t,"Northline","https://fixture.invalid/$i","3:46")}
    @Before fun setup() {
        val app=ApplicationProvider.getApplicationContext<Application>()
        AppSettings.init(app);LibraryStore.init(app);History.init(app);EchoTvPreferences.init(app)
        EchoTvPreferences.update {EchoTvAppearance()}
        nav=TvNav(mutableStateListOf(Dest.Home),TvPlayer(app,connectNow=false))
    }
    @After fun cleanup() {EchoTvPreferences.update {EchoTvAppearance()};SleepTimer.cancel()}
    @Suppress("UNCHECKED_CAST") private fun field(name:String,value:Any?) {
        val f=nav.player.player.javaClass.getDeclaredField(name).apply {isAccessible=true}
        (f.get(nav.player.player) as MutableStateFlow<Any?>).value=value
    }
    private fun startPlayer() {
        field("_queue",songs);field("_currentIndex",0);field("_durationMs",226_000L);field("_currentSong",songs[0]);nav.open(Dest.NowPlaying)
    }
    private fun show(content:@Composable ()->Unit) {
        var input:androidx.compose.ui.input.InputModeManager?=null
        compose.setContent {input=LocalInputModeManager.current;TvTheme {CompositionLocalProvider(LocalInspectionMode provides true,LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler {
            val b=Bitmap.createBitmap(320,320,Bitmap.Config.ARGB_8888)
            Canvas(b).drawRect(0f,0f,320f,320f,Paint().apply {shader=LinearGradient(0f,0f,300f,320f,0xFF5597A3.toInt(),0xFF11232B.toInt(),Shader.TileMode.CLAMP)})
            b.asImage()
        }) {Box(Modifier.fillMaxSize().background(Color.Black)) {content()}}}}
        compose.runOnIdle {input!!.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard)}
        compose.waitForIdle()
    }
    @Test fun immersivePlayerHasOneDockAndAnActionablePairPanel() {
        startPlayer();show {TvShell(nav)}
        compose.onNodeWithTag("echo-tv-player-dock").assertIsDisplayed()
        compose.onNodeWithTag("echo-tv-mini-player").assertDoesNotExist()
        val art=compose.onNodeWithTag("echo-tv-player-art").fetchSemanticsNode().boundsInRoot
        val dock=compose.onNodeWithTag("echo-tv-player-dock").fetchSemanticsNode().boundsInRoot
        assertTrue(art.bottom<dock.top)
        compose.onNodeWithText("Blue Hour").assertIsDisplayed()
        compose.onNodeWithContentDescription("Play").assertIsFocused()
        save("echo-v5-full-player")
        compose.onNodeWithContentDescription("Queue").performClick();save("echo-v5-queue")
        compose.onNodeWithContentDescription("Play on").performClick()
        compose.onNodeWithText("Pair a device").assertIsDisplayed()
        save("echo-v5-devices-pane")
        compose.onNodeWithContentDescription("Lyrics").performClick();save("echo-v5-lyrics")
    }
    @Test @Config(qualifiers="w720dp-h405dp-land-television-xhdpi")
    fun compactPlayerKeepsArtworkAndTransportInsideTheWindow() {
        startPlayer();show {TvShell(nav)}
        compose.onNodeWithTag("echo-tv-player-art").assertIsDisplayed()
        compose.onNodeWithContentDescription("Next").assertIsDisplayed()
        val root=compose.onNodeWithTag("echo-tv-full-player").fetchSemanticsNode().boundsInRoot
        val dock=compose.onNodeWithTag("echo-tv-player-dock").fetchSemanticsNode().boundsInRoot
        assertTrue(dock.bottom<=root.bottom)
        save("echo-v5-player-compact")
    }
    @Test fun homeLibraryProfileAndAboutUseRealDestinations() {
        songs.forEach {History.record(it,60_000)}
        val id=LibraryStore.createPlaylist("Night Drive");LibraryStore.addAllToPlaylist(id,songs)
        nav.memoryAt(0).loads["home"]=Load.Done(listOf(HomeShelf("Your rotation",songs.map {ShelfItem(it.title,it.artist,it.thumbnailUrl,it.videoId,null)})))
        show {TvShell(nav)};save("echo-v5-home")
        val playing=nav.player.currentSong.value
        compose.onNodeWithText("View mix").performClick()
        compose.runOnIdle {assertTrue(nav.current is Dest.Daymix);assertEquals(playing,nav.player.currentSong.value)}
        compose.onNodeWithTag("echo-tv-collection").assertIsDisplayed()
        compose.runOnIdle {nav.back()}
        compose.onNodeWithText("Library").performClick()
        compose.onNodeWithText("Your library").assertIsDisplayed();save("echo-v5-library")
        compose.onNodeWithText("Night Drive").performClick();save("echo-v5-playlist")
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Appearance").assertExists();save("echo-v5-profile")
        compose.onNodeWithText("Appearance").performClick();save("echo-v5-appearance")
        compose.onNodeWithText("Minimal").performClick()
        compose.runOnIdle {assertEquals("Minimal",EchoTvPreferences.state.value.glass)}
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Accounts").performClick();save("echo-v5-accounts")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("About"))
        compose.onNodeWithText("About").performClick();save("echo-v5-about")
        compose.onNodeWithText("Licenses").performScrollTo().performClick()
        compose.onNodeWithText("GNU General Public License v3").assertExists();save("echo-v5-licenses")
    }
    @Test fun sleepTimerNightPreferencesAndTogetherAreFunctional() {
        show {TvShell(nav)}
        compose.onNodeWithText("Together").performClick()
        compose.onNodeWithText("Create room").assertIsDisplayed()
        compose.onNodeWithText("Join room").assertIsDisplayed();save("echo-v5-together")
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Night mode").performClick()
        compose.onNodeWithText("Night listening").performClick()
        compose.onNodeWithText("Dark screen").performClick()
        compose.runOnIdle {assertTrue(EchoTvPreferences.state.value.night);assertEquals("Dark screen",EchoTvPreferences.state.value.nightView)}
        save("echo-v5-night-settings")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Playback").performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Sleep timer"))
        compose.onNodeWithText("Sleep timer").performClick();save("echo-v5-sleep-timer")
        compose.onNodeWithText("Start timer").performClick()
        compose.runOnIdle {assertTrue(SleepTimer.state.value is SleepTimer.State.At)}
    }
    private fun save(name:String) {
        compose.waitForIdle();val view=compose.activity.window.decorView
        val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888);view.draw(Canvas(b))
        File("build/screenshots/$name.png").apply {parentFile!!.mkdirs()}.outputStream().use {b.compress(Bitmap.CompressFormat.PNG,100,it)};b.recycle()
    }
}
