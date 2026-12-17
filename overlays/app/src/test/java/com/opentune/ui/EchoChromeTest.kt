package com.opentune.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.opentune.data.model.Song
import com.opentune.data.settings.AppSettings
import com.opentune.data.settings.ThemeSettings
import com.opentune.ui.components.PlayerMorph
import com.opentune.ui.player.MiniPlayer
import com.opentune.ui.theme.OpenTuneTheme
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Exercise the real fillMaxSize mini row inside the same bottom Column as AppRoot. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class EchoChromeTest {
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val song = Song("echo-layout", "Highway to Hell", "AC/DC", null, "3:28")
    private var opens = 0
    private var pauses = 0
    private var nexts = 0
    private var searches = 0
    private var selected by mutableIntStateOf(0)
    private var searchSelected by mutableStateOf(false)

    @Before fun init() { AppSettings.init(compose.activity) }
    @After fun clearMorph() {
        PlayerMorph.miniBar = null
        PlayerMorph.miniCover = null
    }

    private fun show(height: Dp = 780.dp, playing: Boolean = true) {
        compose.setContent {
            OpenTuneTheme(ThemeSettings()) {
                Box(Modifier.width(360.dp).height(height).background(Color.Black).testTag("page")) {
                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                        EchoBottomChrome(
                            inline = false, tabs = emptyList(), selected = selected,
                            onSelect = { selected = it; searchSelected = false }, onExpand = {},
                            searchSelected = searchSelected,
                            onSearch = { searches++; searchSelected = true },
                            modifier = Modifier.testTag("chrome"),
                            mini = if (!playing) null else { folded, m ->
                                MiniPlayer(song, true, false, true, { .3f },
                                    onTogglePlay = { pauses++ }, onNext = { nexts++ }, onPrevious = {},
                                    onClick = { opens++ }, modifier = m.testTag("mini"), inline = folded)
                            },
                        )
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun assertCompact() {
        compose.onNodeWithTag("mini").assertHeightIsEqualTo(64.dp).assertIsDisplayed()
        compose.onNodeWithTag("chrome").assertHeightIsEqualTo(134.dp)
        listOf("Home", "Search", "Library", "Together").forEach {
            compose.onNodeWithContentDescription(it).assertIsDisplayed()
        }
    }

    @Test fun tallPhoneKeepsMiniCompactAndControlsUsable() {
        show()
        assertCompact()
        compose.onNodeWithContentDescription("Pause").performClick()
        compose.onNodeWithContentDescription("Next").performClick()
        compose.onNodeWithText(song.title).performClick()
        assertEquals(1, pauses); assertEquals(1, nexts); assertEquals(1, opens)
        compose.onNodeWithContentDescription("Search").performClick()
        assertEquals(1, searches)
        compose.onNodeWithContentDescription("Library").performClick()
        assertEquals(1, selected)
        assertCompact()
        save("portrait")
    }

    @Test fun shortWindowKeepsNavigationBelowMini() {
        show(height = 320.dp)
        assertCompact()
        val mini = compose.onNodeWithTag("mini").fetchSemanticsNode().boundsInRoot
        val chrome = compose.onNodeWithTag("chrome").fetchSemanticsNode().boundsInRoot
        val page = compose.onNodeWithTag("page").fetchSemanticsNode().boundsInRoot
        assertEquals(page.bottom, chrome.bottom, 1f)
        org.junit.Assert.assertTrue(mini.bottom < chrome.bottom)
        save("short-window")
    }

    @Test fun withoutPlaybackOnlyTheNavigationTakesSpace() {
        show(playing = false)
        compose.onNodeWithTag("mini").assertDoesNotExist()
        compose.onNodeWithTag("chrome").assertHeightIsEqualTo(60.dp)
        compose.onNodeWithContentDescription("Together").performClick()
        assertEquals(2, selected)
    }

    private fun save(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File("build/screenshots/echo/$name.png").apply { parentFile!!.mkdirs() }.outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }
}
