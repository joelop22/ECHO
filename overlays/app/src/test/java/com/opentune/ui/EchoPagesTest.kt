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
    @Before fun init() { AppSettings.init(compose.activity) }
    private fun show(content: @Composable () -> Unit) = compose.setContent {
        OpenTuneTheme(ThemeSettings()) { Surface(Modifier.fillMaxSize(), color = Color.Black) { content() } }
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
    private fun save(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File("build/screenshots/echo/$name.png").apply { parentFile!!.mkdirs() }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
