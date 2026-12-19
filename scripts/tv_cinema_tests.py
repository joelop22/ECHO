"""Keep interaction tests aligned with Cinema's vertical navigation and split player."""
from pathlib import Path
import sys
r=Path(sys.argv[1])/'tv/src/test/java/com/opentune/tv'
def rewrite(file,name,body):
 p=r/(file+'.kt');s=p.read_text();a=s.index('@Test fun '+name+'() {');b=s.index('\n    }',a)+6
 p.write_text(s[:a]+'@Test fun '+name+'() {\n'+body+'\n    }'+s[b:])
rewrite('TvScreensTest','rightArrowMovesAlongTheBarAndOkOpens','''        show { TvRoot(player) }
        compose.onNodeWithText("Search").requestFocus()
        listOf("Home","Explore","Library").forEach {next->
            compose.onNode(isFocused()).performKeyInput {pressKey(Key.DirectionDown)}
            compose.onNodeWithText(next).assertIsFocused()
        }
        compose.onNodeWithText("Library").performKeyInput {pressKey(Key.DirectionCenter)}
        compose.onNodeWithText("Your music").assertExists()
        compose.onNodeWithText("Liked songs").assertIsFocused()''')
rewrite('TvScreensTest','upFromThePageLandsOnTheCurrentTab','''        showHome()
        compose.onNodeWithText("Open featured").assertIsFocused()
        compose.onNodeWithText("Open featured").performKeyInput {pressKey(Key.DirectionLeft)}
        compose.onNodeWithText("Home").assertIsFocused()
        compose.onNodeWithText("Home").performKeyInput {pressKey(Key.DirectionRight)}
        compose.onNodeWithText("Open featured").assertIsFocused()''')
p=r/'TvScreensTest.kt';s=p.read_text().replace('onAllNodesWithText("Bohemian Rhapsody").assertCountEquals(2)','onAllNodesWithText("Bohemian Rhapsody").assertCountEquals(1)');p.write_text(s)
p=r/'TvScreensPhase2aTest.kt';s=p.read_text().replace('compose.onNodeWithText("Devices").performClick()','compose.onNode(hasText("Devices") and !hasAnyAncestor(hasTestTag("echo-tv-navigation"))).performClick()');p.write_text(s)
p=r/'TvScreensPhase2bTest.kt';s=p.read_text().replace('        lyrics.performKeyInput { pressKey(Key.DirectionCenter) }','        lyrics.requestFocus()\n        lyrics.performKeyInput { pressKey(Key.DirectionCenter) }').replace('        compose.onNodeWithText("Up next").assertExists()','        compose.onNodeWithTag("echo-tv-player-art").assertExists()');p.write_text(s)
p=r/'EchoTvRedesignTest.kt';s=p.read_text().replace('assertTrue(art.bottom<dock.top)','assertTrue(art.right<dock.left)');s=s.replace('        compose.onNodeWithText("Night listening").performClick()\n        compose.onNodeWithText("Dark screen").performClick()\n        compose.runOnIdle {assertTrue(EchoTvPreferences.state.value.night);assertEquals("Dark screen",EchoTvPreferences.state.value.nightView)}','        compose.onNodeWithText("Black screen").performClick()\n        compose.runOnIdle {assertEquals("Black screen",EchoTvPreferences.state.value.nightView)}');p.write_text(s)
p=r/'EchoTvTest.kt';s=p.read_text().replace('assertEquals(Color.Black,TvColors.Background)','assertEquals(Color(0xFF080A0C),TvColors.Background)').replace('field.top > navigation.bottom','field.left > navigation.right');a=s.index('        assertEquals("Navigation should be centered');b=s.index('\n    }',a)
s=s[:a]+'''        assertTrue("Rail must sit at the left edge",tabs.left<=1f)
        assertTrue("Brand must stay inside the rail",brand.left>=tabs.left && brand.right<=tabs.right)
        assertTrue("Profile must stay inside the rail",profile.left>=tabs.left && profile.right<=tabs.right)
        assertTrue("Profile must fit above the footer",profile.bottom<=tabs.bottom && tabs.bottom<=root.bottom)
        assertTrue("Profile must remain below navigation rows",profile.top>brand.bottom)'''+s[b:];p.write_text(s)
for p in r.glob('*.kt'):
 s=p.read_text().replace('package com.opentune.tv','package com.opentune.tv\nimport androidx.compose.ui.test.*',1).replace('"Your library"','"Your music"').replace('"Open featured"','"Play mix"');p.write_text(s)

p=r/'TvScreensTest.kt';s=p.read_text();a=s.index('@Test fun homeOpensOnItsFirstCardWithTheShelvesUnderIt');b=s.index('@Test fun theStripShowsWhatIsPlaying',a);body=s[a:b].replace('compose.onNodeWithText("Play mix").assertIsFocused()','''compose.onNodeWithText("Play mix").assertIsFocused()
        val feature=compose.onNodeWithTag("echo-tv-feature").fetchSemanticsNode().boundsInRoot
        val root=compose.onNodeWithTag("echo-tv-shell").fetchSemanticsNode().boundsInRoot
        assertTrue("The featured header must remain visible at startup",feature.top>=root.top-1f)''');p.write_text(s[:a]+body+s[b:])
