package com.opentune.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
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
@Config(sdk=[35], application=Application::class, qualifiers="w360dp-h780dp-xxhdpi")
class EchoInsetsTest {
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Before fun init() { AppSettings.init(compose.activity) }

    @Test fun statusAndNavigationInsetsAreReservedOnce() {
        val safe = PaddingValues(top=42.dp, bottom=24.dp)
        val initial = echoSafePadding(PaddingValues(), safe, LayoutDirection.Ltr)
        assertEquals(56.dp, initial.calculateTopPadding())
        assertEquals(48.dp, initial.calculateBottomPadding())
        val reserved = echoSafePadding(PaddingValues(top=42.dp, bottom=180.dp), safe, LayoutDirection.Ltr)
        assertEquals(56.dp, reserved.calculateTopPadding())
        assertEquals(204.dp, reserved.calculateBottomPadding())
    }

    @Test fun landscapeCutoutKeepsThePhysicalSafeSideInBothDirections() {
        val safe = PaddingValues.Absolute(left=48.dp, bottom=24.dp)
        for (direction in listOf(LayoutDirection.Ltr, LayoutDirection.Rtl)) {
            val p = echoSafePadding(PaddingValues(), safe, direction)
            assertEquals(70.dp, p.calculateLeftPadding(direction))
            assertEquals(22.dp, p.calculateRightPadding(direction))
        }
    }

    @Test fun largeTextHeaderAndProfileStayBelowATallStatusBar() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.4f)) {
                OpenTuneTheme(ThemeSettings()) {
                    LazyColumn(Modifier.fillMaxSize().background(Color.Black).testTag("page"),
                        contentPadding=echoPadding(PaddingValues(bottom=140.dp), WindowInsets(top=42.dp, bottom=24.dp))) {
                        item { EchoHeading("Search", onProfile={}) }
                    }
                }
            }
        }
        val page = compose.onNodeWithTag("page").fetchSemanticsNode().boundsInRoot
        val title = compose.onNodeWithText("Search").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val profile = compose.onNodeWithContentDescription("Profile").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val top = with(compose.density) { 56.dp.toPx() }
        assertTrue(title.top >= page.top + top - 1f)
        assertTrue(profile.top >= page.top + top - 1f)
        val view=compose.activity.window.decorView
        val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File("build/screenshots/echo/safe-header-large-text.png").apply { parentFile!!.mkdirs() }.outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG,100,it)
        }
        bitmap.recycle()
    }
}
