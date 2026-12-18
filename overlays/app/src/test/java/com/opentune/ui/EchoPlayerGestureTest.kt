package com.opentune.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.opentune.data.library.LibraryStore
import com.opentune.data.model.Song
import com.opentune.data.settings.AppSettings
import com.opentune.data.settings.SoundSettings
import com.opentune.data.settings.ThemeSettings
import com.opentune.ui.components.OpeningReveal
import com.opentune.ui.components.PlayerMorph
import com.opentune.ui.components.PlayerSheet
import com.opentune.ui.player.PlayerUiState
import com.opentune.ui.player.PlayerActions
import com.opentune.ui.theme.OpenTuneTheme
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35],application=Application::class,qualifiers="w411dp-h891dp-xxhdpi")
class EchoPlayerGestureTest {
    @get:Rule val compose=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val queue=(1..3).map {Song("track$it","Track $it","Artist",null,"3:00")}
    private var index by mutableIntStateOf(1)
    private var nexts=0;private var previous=0;private var under=0;private var replica=0;private var toggles=0
    @Before fun setup() {AppSettings.init(compose.activity);LibraryStore.init(compose.activity)}
    @After fun cleanup() {PlayerMorph.miniBar=null;PlayerMorph.miniCover=null}
    private fun show() {
        PlayerMorph.miniBar=Rect(30f,2300f,1100f,2450f)
        compose.setContent {OpenTuneTheme(ThemeSettings()) {CompositionLocalProvider(LocalInspectionMode provides true) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Red).clickable {under++}.pointerInput(Unit) {detectHorizontalDragGestures {change,_->change.consume();under++}})
                PlayerSheet(open=true,onSettled={},onReopen={},face={Box(Modifier.fillMaxSize().testTag("mini-replica").clickable {replica++})}) {
                    val state=PlayerUiState(queue[index],true,true,false,index<2,false,0,180_000,LyricsState.NotFound,queue,index,if(index<2) listOf(index+1) else emptyList(),SoundSettings(),ThemeSettings())
                    EchoPlayerLayout(state,{20_000},{40_000},PlayerActions({toggles++},{nexts++;if(index<2) index++},{previous++;if(index>0) index--},{},{},{},{},{},{}))
                }
            }
        }}}
        compose.mainClock.advanceTimeBy(1800)
        compose.waitForIdle()
    }
    @Test fun swipeLeftSkipsOnceAndNeverTouchesHomeOrMiniReplica() {
        show()
        compose.onNodeWithTag("mini-replica").assertDoesNotExist()
        compose.onNodeWithTag("echo-player-artwork").performTouchInput {swipeLeft()}
        compose.mainClock.advanceTimeBy(600)
        assertEquals(2,index);assertEquals(1,nexts);assertEquals(0,under);assertEquals(0,replica)
        compose.onNodeWithText("Track 3").assertExists()
    }
    @Test fun swipeRightPlaysPreviousAndButtonsStillWork() {
        show()
        compose.onNodeWithTag("echo-player-artwork").performTouchInput {swipeRight()}
        compose.mainClock.advanceTimeBy(600)
        assertEquals(0,index);assertEquals(1,previous)
        compose.onNodeWithContentDescription("Pause").performClick()
        assertEquals(1,toggles);assertEquals(0,under)
    }
    @Test fun endOfQueueAndSmallDragsNeverChangePlayback() {
        index=2;show()
        compose.onNodeWithTag("echo-player-artwork").performTouchInput {swipeLeft()}
        compose.mainClock.advanceTimeBy(500)
        assertEquals(0,nexts);assertEquals(2,index);assertEquals(0,under)
        compose.onNodeWithTag("echo-player-artwork").performTouchInput {down(center);moveBy(androidx.compose.ui.geometry.Offset(-12f,0f));up()}
        compose.mainClock.advanceTimeBy(500)
        assertEquals(0,nexts);assertEquals(0,previous)
    }
    @Test fun openingFinishesWithinHalfASecond() {
        var done=false;var dive=0f
        compose.setContent {OpeningReveal({dive=it},{done=true})}
        compose.mainClock.advanceTimeBy(500)
        compose.runOnIdle {assertTrue(done);assertEquals(1f,dive,.001f)}
    }
}
