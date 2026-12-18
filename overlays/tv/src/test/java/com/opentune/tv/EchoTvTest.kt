package com.opentune.tv

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.opentune.data.account.InternetSignInReceiver
import com.opentune.data.account.WebShareOffer
import com.opentune.data.library.LibraryStore
import com.opentune.data.model.ShelfItem
import com.opentune.data.settings.AppSettings
import java.io.File
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35],qualifiers="w960dp-h540dp-land-television-xhdpi",application=Application::class)
class EchoTvTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    private lateinit var nav:TvNav
    @Before fun setup() {
        val app=ApplicationProvider.getApplicationContext<Application>()
        AppSettings.init(app);LibraryStore.init(app)
        nav=TvNav(mutableStateListOf(Dest.Home),TvPlayer(app,connectNow=false))
    }
    @Test fun heroOpensItsRealCollectionAndTheCanvasIsBlack() {
        assertEquals(Color.Black,TvColors.Background)
        val item=ShelfItem("Night Drive","Your late-night soundtrack",null,null,"VLfixture")
        var opened=false
        compose.setContent { TvTheme { Box(Modifier.fillMaxSize().background(TvColors.Background).padding(top=32.dp)) { EchoTvHero(item) { opened=true } } } }
        compose.onNodeWithText("Open featured").performClick()
        assertTrue(opened)
        save("echo-tv-home-feature")
    }
    @Test fun gettingStartedOpensAccountSetupInsteadOfRetryingAnEmptyFeed() {
        var opened=false
        compose.setContent { TvTheme { HomeContent(emptyList(),Load.Done(emptyList()),emptyList(),{fail("Welcome retried the feed")},{},{},onWelcome={opened=true}) } }
        compose.onNodeWithText("Get started").performClick()
        assertTrue(opened)
    }
    @Test fun settingsAndTvLauncherIdentityAreEcho() {
        compose.setContent { TvTheme { Box(Modifier.fillMaxSize().background(TvColors.Background)) { SettingsScreen(nav) } } }
        compose.onNodeWithText("Profile & settings").assertExists()
        compose.onNodeWithText("Use your phone to bring your YouTube Music account here").assertExists()
        save("echo-tv-profile")
    }
    @Test fun tvCodeIsReadableByTheReleasedPhoneProtocol() {
        val link=InternetSignInReceiver().link
        assertEquals(setOf("youtube"),WebShareOffer.parse(link.substringAfter('#')).take)
        compose.setContent { TvTheme { PhoneCodePanel("Sign in to ECHO TV","Use ECHO on your phone. Different networks work.",link,CodeState.Ready,{}, {}) } }
        compose.onNodeWithText("Sign in to ECHO TV").assertExists()
        compose.onNodeWithText("Cancel").assertExists()
        save("echo-tv-sign-in")
    }
    private fun save(name:String) {
        compose.waitForIdle()
        val view=compose.activity.window.decorView
        val b=Bitmap.createBitmap(view.width.coerceAtLeast(1),view.height.coerceAtLeast(1),Bitmap.Config.ARGB_8888)
        view.draw(Canvas(b))
        File("build/screenshots/$name.png").apply { parentFile!!.mkdirs() }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
    }
}
