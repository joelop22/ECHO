"""Update navigation assertions for ECHO's new destinations without dropping interaction coverage."""
from pathlib import Path
import sys
r=Path(sys.argv[1])/'tv/src/test/java/com/opentune/tv'
def rewrite(file,name,body):
 p=r/(file+'.kt');s=p.read_text();a=s.index('@Test fun '+name+'() {');b=s.index('\n    }',a)+6
 s=s[:a]+'@Test fun '+name+'() {\n'+body+'\n    }'+s[b:];p.write_text(s)
p=r/'TvScreensTest.kt';s=p.read_text().replace('import android.graphics.Bitmap','import androidx.compose.ui.test.*\nimport android.graphics.Bitmap').replace('listOf("Home", "Explore", "Library")','listOf("Home", "Search", "Library", "Together")').replace('onNodeWithText("Explore").assertIsFocused()','onNodeWithText("Search").assertIsFocused()').replace('onNodeWithText("Explore").performKeyInput','onNodeWithText("Search").performKeyInput').replace('onNodeWithText("Your music")','onNodeWithText("Your library")')
s=s.replace('compose.onNodeWithText("Quick picks").assertExists()','compose.onNodeWithTag("echo-tv-feature").assertExists()')
s=s.replace('compose.onNodeWithText("Bohemian Rhapsody").assertExists()','compose.onAllNodesWithText("Bohemian Rhapsody").assertCountEquals(2)').replace('compose.onNodeWithText("Bohemian Rhapsody").performClick()','compose.onNode(hasText("Bohemian Rhapsody") and hasAnyAncestor(hasTestTag("echo-tv-mini-player"))).performClick()')
s=s.replace('        compose.onNodeWithText("Album 3").requestFocus()','        compose.onNode(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange)).performScrollToNode(hasText("Quick picks"))\n        compose.onNodeWithText("Album 3").requestFocus()')
s=s.replace('onNodeWithText("Shuffle").assertExists()', 'onNodeWithContentDescription("Shuffle").assertExists()')
p.write_text(s)
rewrite('TvScreensTest','settingsOffersSignInWhenSignedOut','''        show { SettingsScreen(nav) }
        compose.onNodeWithText("Accounts").performClick()
        compose.onNodeWithText("Use your phone to bring your YouTube Music account here").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Playback").performClick()
        compose.onNodeWithText("Streaming quality").assertExists()
        save("tv-settings")''')
rewrite('TvScreensPhase2aTest','libraryOpensOnLikedSongsWithASignInButtonWhenSignedOut','''        fillLibrary(); nav.goTab(Dest.Library); show { TvShell(nav) }
        compose.onNodeWithText("Your library").assertExists()
        compose.onNodeWithText("Liked songs").assertIsFocused()
        compose.onNodeWithText("Road trip").assertExists()
        save("tv-library-tab")
        scrollTo("Sign in")
        compose.onNodeWithText("Sign in").performClick()
        assertEquals(Dest.Settings, nav.current)''')
rewrite('TvScreensPhase2aTest','librarySignedInShowsTheAccountsPlaylists','''        fillLibrary()
        setFlow(AccountStore, "_signedIn", true)
        setFlow(LibraryCache, "_playlists", (1..6).map { ShelfItem("Mix $it", "Playlist", "https://lh3.googleusercontent.com/m$it=w544-h544", null, "VLPL$it") })
        nav.goTab(Dest.Library); show { TvShell(nav) }
        compose.onNodeWithText("Mix 1").assertExists()
        compose.onNodeWithText("Liked songs").assertIsFocused()
        compose.onNodeWithText("Mix 1").requestFocus()
        compose.onNodeWithText("Mix 1").assertIsFocused()
        save("tv-library-signed-in")''')
rewrite('TvScreensPhase2aTest','settingsOpensOnSignInAndASwitchFlipsWithOk','''        nav.goTab(Dest.Settings); show { TvShell(nav) }
        compose.onNodeWithText("Appearance").assertIsFocused()
        save("tv-settings-top")
        compose.onNodeWithText("Playback").performClick()
        val before=AppSettings.playback.value.losslessStreaming
        compose.onNodeWithText("Lossless streaming").requestFocus()
        compose.onNodeWithText("Lossless streaming").performKeyInput {pressKey(Key.DirectionCenter)}
        assertEquals(!before,AppSettings.playback.value.losslessStreaming)
        scrollTo("Automix");save("tv-settings-switches")''')
rewrite('TvScreensPhase2aTest','settingsSignedInShowsTheAccountAndPairedPhones','''        setFlow(AccountStore,"_signedIn",true)
        setFlow(AccountStore,"_account",Account("Asha Rao","asha@example.com","https://lh3.googleusercontent.com/me=s128"))
        val app=ApplicationProvider.getApplicationContext<android.app.Application>()
        val remote=TvRemote(app,PairedPhones(MemoryStorage())).apply {phones.add("Pixel 8")}
        nav=TvNav(mutableStateListOf<Dest>(Dest.Settings),player,remote)
        show {TvShell(nav)}
        compose.onNodeWithText("Asha Rao").assertExists()
        compose.onNodeWithText("Devices").performClick()
        scrollTo("Pixel 8")
        compose.onNodeWithText("Pixel 8").assertExists()
        save("tv-settings-signed-in")''')
rewrite('TvScreensPhase2aTest','signInShowsACodeAndBackReturnsToTheRow','''        nav.goTab(Dest.Settings);show {TvShell(nav)}
        compose.onNodeWithText("Accounts").performClick()
        compose.onNodeWithText("YouTube Music").performClick()
        compose.onNodeWithText("Sign in to ECHO TV").assertExists()
        save("tv-signin-shell")
        compose.runOnUiThread {compose.activity.onBackPressedDispatcher.onBackPressed()}
        compose.waitForIdle()
        assertEquals(Dest.Settings,nav.current)
        compose.onNodeWithText("Account & connections").assertExists()''')
p=r/'TvScreensPhase2bTest.kt';s=p.read_text().replace('onNodeWithText("Album").assertExists()', 'onNodeWithText("ALBUM").assertExists()').replace('onNodeWithText("Playlist").assertExists()', 'onNodeWithText("PLAYLIST").assertExists()');s=s.replace('        compose.onNodeWithText("Here is the fourth line").assertExists()','        compose.onNodeWithContentDescription("Lyrics").performClick()\n        compose.onNodeWithContentDescription("Play").requestFocus()\n        compose.onNodeWithText("Here is the fourth line").assertExists()')
s=s.replace('        compose.onNodeWithText("Setting up the lyrics…").assertExists()','        compose.onNodeWithContentDescription("Lyrics").performClick()\n        compose.onNodeWithContentDescription("Play").requestFocus()\n        compose.onNodeWithText("Setting up the lyrics…").assertExists()')
s=s.replace('        lyrics.requestFocus()\n','        lyrics.performClick()\n',1)
s=s.replace('        compose.onNodeWithText("Small Hours").assertDoesNotExist()','        compose.onNodeWithText("Up next").assertExists()')
p.write_text(s)
