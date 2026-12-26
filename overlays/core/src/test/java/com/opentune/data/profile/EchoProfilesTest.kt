package com.opentune.data.profile
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.opentune.data.history.History
import com.opentune.data.library.LibraryStore
import com.opentune.data.model.Song
import com.opentune.data.settings.AppSettings
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],application=Application::class)
class EchoProfilesTest {
 @Test fun profilesKeepTheirLibraryHistoryNicknameAndPreferences(){
  val app=ApplicationProvider.getApplicationContext<Application>()
  AppSettings.init(app);History.init(app);LibraryStore.init(app)
  val old=Song("old","Existing library","Artist",null)
  LibraryStore.setLiked(old,true)
  EchoProfiles.init(app)
  assertEquals(listOf("old"),LibraryStore.liked.value.map{it.videoId})
  EchoProfiles.activate("alice","alice@example.test");EchoProfiles.nickname("Alice")
  val a=Song("a","A","Artist A",null);LibraryStore.setLiked(a,true);History.record(a,60000);AppSettings.addRecentSearch("Alice search")
  EchoProfiles.activate("bob","bob@example.test")
  assertTrue(LibraryStore.liked.value.isEmpty());assertTrue(History.records.value.isEmpty());assertEquals("",EchoProfiles.state.value.nickname);assertTrue(AppSettings.recentSearches.value.isEmpty())
  EchoProfiles.activate("alice","alice@example.test")
  assertEquals(listOf("a"),LibraryStore.liked.value.map{it.videoId});assertEquals("a",History.records.value.first().videoId);assertEquals("Alice",EchoProfiles.name("Provider"));assertTrue(AppSettings.recentSearches.value.contains("Alice search"))
  EchoProfiles.activate("new-login-id","alice@example.test")
  assertEquals("Alice",EchoProfiles.state.value.nickname);assertEquals("a",LibraryStore.liked.value.first().videoId)
  EchoProfiles.activate(null)
  assertEquals("old",LibraryStore.liked.value.first().videoId)
 }
}
