package com.opentune.tv

import android.app.Application
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35],qualifiers="w960dp-h540dp-land-television-xhdpi",application=Application::class)
class EchoTvStabilityTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    @Test fun repeatedlyReplacingAnUnfocusedShelfDoesNotRetainADeletedFocusTarget() {
        var cards by mutableStateOf((1..40).toList())
        var input:androidx.compose.ui.input.InputModeManager?=null
        compose.setContent {
            input=LocalInputModeManager.current
            TvTheme {Column(Modifier.fillMaxSize()) {
                TvPillButton("Outside",{})
                TvShelf("Changing shelf") {
                    items(cards,key={it}) {id->TvPillButton("Card $id",{},Modifier.width(120.dp),focusKey="card:$id")}
                }
            }}
        }
        compose.runOnIdle {input!!.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard)}
        repeat(20) {
            val first=cards.first()
            compose.onNodeWithText("Card $first").requestFocus()
            compose.onNodeWithText("Outside").requestFocus()
            compose.runOnIdle {cards=cards.drop(1)}
            compose.onNodeWithText("Outside").performKeyInput {pressKey(Key.DirectionDown)}
            compose.onNode(isFocused()).assertExists()
            compose.onNodeWithText("Card $first").assertDoesNotExist()
        }
    }
    @Test fun enteringAnUnchangedShelfRestoresItsMountedChild() {
        var input:androidx.compose.ui.input.InputModeManager?=null
        compose.setContent {input=LocalInputModeManager.current;TvTheme {Column {
            TvPillButton("Outside",{})
            TvShelf("Shelf") {items((1..4).toList(),key={it}) {id->TvPillButton("Card $id",{},Modifier.width(120.dp),focusKey="card:$id")}}
        }}}
        compose.runOnIdle {input!!.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard)}
        compose.onNodeWithText("Card 3").requestFocus()
        compose.onNodeWithText("Card 3").assertIsFocused()
        compose.onNodeWithText("Outside").requestFocus()
        compose.onNodeWithText("Outside").assertIsFocused()
        compose.onNodeWithText("Outside").performKeyInput {pressKey(Key.DirectionDown)}
        compose.onNodeWithText("Card 3").assertIsFocused()
    }
    @Test fun aTargetDetachedBeforeItsDisposalFallsBackWithoutCrashing() {
        val shelf=EchoShelfFocus()
        val target=androidx.compose.ui.focus.FocusRequester()
        shelf.mounted.add(target);shelf.last=target
        assertFalse(shelf.restore())
        shelf.remove(target)
        assertNull(shelf.last);assertTrue(shelf.mounted.isEmpty())
    }
    @Test fun diagnosticsKeepTheFailureTypeWithoutAccountUrlsOrMessages() {
        val trace="""Sun Dec 20 on main
java.lang.IllegalStateException: secret-account https://example.com/?token=secret
    at androidx.compose.foundation.lazy.layout.LazyLayoutPinnableItem.release(LazyLayoutPinnableItem.kt:159)
Caused by: java.io.IOException: private-cookie
    at com.opentune.tv.Example.open(Example.kt:42)
"""
        val report=echoCrashSummary(trace)
        assertTrue(report.contains("java.lang.IllegalStateException"))
        assertTrue(report.contains("LazyLayoutPinnableItem.kt:159"))
        assertTrue(report.contains("java.io.IOException"))
        assertFalse(report.contains("secret"));assertFalse(report.contains("private-cookie"));assertFalse(report.contains("https://"))
    }
    @Test fun performancePreferenceSurvivesAnUpdateAndKeepsOtherSettings() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        EchoTvPreferences.init(context)
        val original=EchoTvPreferences.state.value
        try {
            EchoTvPreferences.update {it.copy(performance=true,nightView="Artwork",nightBrightness=35)}
            EchoTvPreferences.init(context)
            assertTrue(EchoTvPreferences.state.value.performance)
            assertEquals("Artwork",EchoTvPreferences.state.value.nightView)
            assertEquals(35,EchoTvPreferences.state.value.nightBrightness)
            EchoTvPreferences.update {it.copy(performance=false)}
            EchoTvPreferences.init(context)
            assertFalse(EchoTvPreferences.state.value.performance)
        } finally {EchoTvPreferences.update {original}}
    }
}
