package com.opentune.ui

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.opentune.data.settings.AppSettings
import com.opentune.data.settings.ThemeSettings
import com.opentune.ui.theme.OpenTuneTheme
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],application=Application::class)
class EchoMobileV6Test {
    @get:Rule val compose=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private fun choice(id:String,daily:Boolean=false)=EchoHomeChoice(id,id,"Playlist",null,daily)
    @Test fun dailyMixWinsWhenThereIsNoPriorSelection() {
        assertEquals("daily",EchoHomeChoices.pick(listOf(choice("youtube"),choice("spotify"),choice("daily",true)),null,9)?.id)
        assertTrue(EchoHomeChoices.daily("Daily Mix 3"));assertFalse(EchoHomeChoices.daily("Discover Weekly"))
    }
    @Test fun randomFallbackCanUseEitherServiceAndDoesNotNeedADailyMix() {
        val pool=listOf(choice("youtube"),choice("spotify"))
        assertEquals(setOf("youtube","spotify"),(0L..60L).mapNotNull {EchoHomeChoices.pick(pool,null,it)?.id}.toSet())
        assertNull(EchoHomeChoices.pick(emptyList(),null,1))
    }
    @Test fun selectedPlaylistDoesNotJumpAsRecommendationsLoad() {
        val first=choice("youtube")
        assertEquals(first,EchoHomeChoices.pick(listOf(first,choice("daily",true)),first.id,200))
    }
    @Test fun aRemovedPlaylistIsReplacedWithAValidCandidate() {
        assertEquals("new",EchoHomeChoices.pick(listOf(choice("new")),"removed",1)?.id)
    }
    @Test fun clearButtonClearsLocalHistoryAndUndoKeepsNewSearches() {
        AppSettings.init(compose.activity);AppSettings.clearRecentSearches()
        AppSettings.addRecentSearch("Night Drive");AppSettings.addRecentSearch("Blue Hour")
        var undo=emptyList<String>()
        compose.setContent {OpenTuneTheme(ThemeSettings()) {Surface(Modifier.fillMaxWidth()) {EchoRecentSearchHeader(AppSettings.recentSearches.value) {undo=it}}}}
        compose.onNodeWithText("Clear all").performClick()
        assertTrue(AppSettings.recentSearches.value.isEmpty())
        AppSettings.addRecentSearch("Afterglow");AppSettings.addRecentSearch("blue hour")
        AppSettings.restoreRecentSearches(undo)
        assertEquals(listOf("blue hour","Afterglow","Night Drive"),AppSettings.recentSearches.value)
    }
}
