package com.opentune.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.opentune.data.settings.AppSettings
import com.opentune.data.settings.ThemeSettings
import com.opentune.ui.theme.OpenTuneTheme
import java.io.File
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class EchoPagesTest {
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private var previewCapture by mutableStateOf(false)
    @Before fun init() { AppSettings.init(compose.activity) }
    private fun show(content: @Composable () -> Unit) = compose.setContent {
        OpenTuneTheme(ThemeSettings()) { CompositionLocalProvider(androidx.compose.ui.platform.LocalInspectionMode provides previewCapture) { Surface(Modifier.fillMaxSize(), color = Color.Black) { content() } } }
    }
    @Test fun aboutUsesEchoActionsAndKeepsLicenses() {
        show { EchoAboutScreen(PaddingValues()) {} }
        compose.onNodeWithText("About ECHO").assertIsDisplayed()
        listOf("Licenses", "Privacy", "Diagnostics").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onNodeWithText("Join the Discord").assertDoesNotExist()
        compose.onNodeWithText("Support ECHO").assertDoesNotExist()
        save("about")
        compose.onNodeWithText("Licenses").performClick()
        compose.onNodeWithText("Source code & licenses").assertIsDisplayed()
    }
    @Test fun playbackSwitchChangesTheRealPreference() {
        AppSettings.updatePlayback { it.copy(loudnessNormalization = false) }
        show { EchoPlaybackScreen(PaddingValues()) {} }
        compose.onNodeWithText("Normalize volume").performClick()
        compose.runOnIdle { assertTrue(AppSettings.playback.value.loudnessNormalization) }
        save("playback")
    }
    @Test fun appearanceControlsTheActualMaterial() {
        show { EchoAppearanceScreen(PaddingValues(), {}, {}, {}) }
        compose.onNodeWithText("Minimal").performClick()
        compose.runOnIdle { assertTrue(AppSettings.ui.value.reduceBlur) }
        compose.onNodeWithText("Liquid").performClick()
        compose.runOnIdle { assertFalse(AppSettings.ui.value.reduceBlur) }
        compose.onNode(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.SetProgress))
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(.3f) }
        compose.runOnIdle { assertEquals(.3f, AppSettings.ui.value.echoGlassIntensity, .001f) }
        save("appearance")
    }
    @Test fun settingsLinksUseEchoDestinations() {
        var opened = ""
        show { EchoSettingsScreen(PaddingValues(), {}) { opened = it } }
        compose.onNodeWithText("About ECHO").performScrollTo().performClick()
        assertEquals("settings?page=about", opened)
        save("settings")
    }
    @Test fun soundResetUpdatesTheRealEqualizer() {
        AppSettings.updateEqualizer { it.copy(bands = List(15) { 4f }, balance = .5f) }
        show { EchoSoundScreen(PaddingValues()) {} }
        compose.onNodeWithText("Reset").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(AppSettings.equalizer.value.bands.all { it == 0f }); assertEquals(0f, AppSettings.equalizer.value.balance, .001f) }
        save("sound")
    }
    @Test fun playerOnNarrowPhoneKeepsArtworkAboveControls() {
        com.opentune.data.library.LibraryStore.init(compose.activity)
        val song = com.opentune.data.model.Song("echo-player", "Blue Hour", "Northline", null, "3:46")
        val state = com.opentune.ui.player.PlayerUiState(song, true, true, false, true, false, 0, 226_000L,
            LyricsState.NotFound, listOf(song), 0, emptyList(), com.opentune.data.settings.SoundSettings(), ThemeSettings())
        var nexts = 0
        var closes = 0
        show { Box(Modifier.fillMaxSize()) { Box(Modifier.width(320.dp).height(640.dp)) {
            EchoPlayerLayout(state, { 84_000L }, { 100_000L },
                com.opentune.ui.player.PlayerActions({}, { nexts++ }, {}, {}, {}, {}, {}, {}, { closes++ }))
        } } }
        compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
        compose.onNodeWithContentDescription("Next track").performClick()
        assertEquals(1, nexts)
        val artwork = compose.onNodeWithTag("echo-player-artwork").fetchSemanticsNode().boundsInRoot
        val title = compose.onNodeWithText("Blue Hour").fetchSemanticsNode().boundsInRoot
        assertTrue("Artwork overlaps controls", artwork.bottom <= title.top)
        val queueText = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText("Queue").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(queueText) }
        assertEquals("Queue should fit on one line", 1, queueText.single().lineCount)
        save("full-player")
        compose.onNodeWithContentDescription("Close player").performClick()
        assertEquals(1, closes)
    }

    private fun save(name: String) {
        // A bitmap Canvas cannot run the phone's RuntimeShader. Preview mode
        // renders the same layout through its solid-glass fallback for capture.
        compose.runOnIdle { previewCapture = true }
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File("build/screenshots/echo/$name.png").apply { parentFile!!.mkdirs() }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        compose.runOnIdle { previewCapture = false }
    }
}
