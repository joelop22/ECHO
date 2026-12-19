"""Only the approved phone changes: a gradient, search clear/undo and the playlist hero source."""
from pathlib import Path
import sys
r=Path(sys.argv[1])
def patch(p,a,b):
 f=r/p;s=f.read_text()
 if a not in s:raise SystemExit(f'Mobile v6 patch missing: {p}: {a[:70]}')
 f.write_text(s.replace(a,b,1))
# ECHO's own page containers. Keep artwork shading, black masks, scanner and launch animation intact.
for f in (r/'app/src/main/java/com/opentune/ui').glob('Echo*.kt'):
 if f.name=='EchoBackground.kt':continue
 s=f.read_text().replace('.background(Color.Black)', '.echoBackground()')
 f.write_text(s)
p='app/src/main/java/com/opentune/ui/AppRoot.kt'
patch(p,'.background(MaterialTheme.colorScheme.background)\n                    .hazeSource(haze)', '.echoBackground()\n                    .hazeSource(haze)')
p='app/src/main/java/com/opentune/ui/browse/BrowseScreens.kt'
patch(p,'    this.background(Color.Black)','    this.background(com.opentune.ui.EchoBackground)')
p='core/src/main/java/com/opentune/data/settings/AppSettings.kt'
patch(p,'    fun clearRecentSearches() = update { it.copy(recentSearches = emptyList()) }', '''    fun clearRecentSearches() = update { it.copy(recentSearches = emptyList()) }

    /** Undo a local clear while retaining searches made after it, newest first. */
    fun restoreRecentSearches(previous: List<String>) = update { s ->
        s.copy(recentSearches = (s.recentSearches + previous).distinctBy { it.lowercase(java.util.Locale.ROOT) }.take(MAX_RECENT))
    }''')
p='app/src/main/java/com/opentune/ui/EchoSearch.kt'
patch(p,'    val scope = rememberCoroutineScope()', '''    val scope = rememberCoroutineScope()
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }''')
patch(p,'    LazyColumn(Modifier.fillMaxSize().echoBackground()', '    Box(Modifier.fillMaxSize()) {\n    LazyColumn(Modifier.fillMaxSize().echoBackground()')
patch(p,'            if (recentSearches.isNotEmpty()) item { Text("Recent searches", fontSize = 19.sp) }', '''            if (recentSearches.isNotEmpty()) item {
                EchoRecentSearchHeader(recentSearches) { previous ->
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        if (snackbar.showSnackbar("Searches cleared", "Undo", duration=androidx.compose.material3.SnackbarDuration.Short) == androidx.compose.material3.SnackbarResult.ActionPerformed)
                            AppSettings.restoreRecentSearches(previous)
                    }
                }
            }''')
f=r/p;s=f.read_text();pos=s.rfind('\n}')
s=s[:pos]+'''\n        androidx.compose.material3.SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom=contentPadding.calculateBottomPadding()+12.dp,start=16.dp,end=16.dp))
    }
'''+s[pos:]+'''
@Composable
internal fun EchoRecentSearchHeader(recent:List<String>,cleared:(List<String>)->Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
        Text("Recent searches",fontSize=19.sp)
        androidx.compose.material3.TextButton(onClick={
            val previous=recent.toList()
            AppSettings.clearRecentSearches()
            cleared(previous)
        }) { Text("Clear all",fontSize=13.sp) }
    }
}
''';f.write_text(s)
p='app/src/main/java/com/opentune/ui/EchoHome.kt'
patch(p,'import androidx.compose.runtime.*','''import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.opentune.data.library.LibraryStore
import com.opentune.data.library.LibraryCache
import com.opentune.data.spotify.SpotifySync
import com.opentune.ui.spotify.SpotifyConnection''')
patch(p,'    val hero = shelves.flatMap { it.items }.firstOrNull { it.browseId != null }\n        ?: shelves.flatMap { it.items }.firstOrNull()', '''    val accounts by AccountStore.accounts.collectAsState()
    val profile by AccountStore.listeningAs.collectAsState()
    val connected by SpotifyConnection.connected.collectAsState()
    val mixes by SpotifySync.mixes.collectAsState()
    val playlists by LibraryStore.playlists.collectAsState()
    val remoteLists by LibraryCache.playlists.collectAsState()
    val scope=rememberCoroutineScope()
    val accountKey=accounts.firstOrNull {it.active}?.id.orEmpty()+"|"+profile.orEmpty()+"|"+connected
    var previousAccount by remember {mutableStateOf(accountKey)}
    var seed by rememberSaveable(accountKey) {mutableLongStateOf(kotlin.random.Random.nextLong())}
    var selected by rememberSaveable(accountKey,seed) {mutableStateOf<String?>(null)}
    LaunchedEffect(accountKey) {
        SpotifyConnection.refresh()
        SpotifyConnection.checkPlaylists(withMixes=true)
        if(accountKey!=previousAccount) {previousAccount=accountKey;MusicRepository.refreshHomeRecommendations();loader.reload(keepContent=true)}
    }
    val candidates=remember(mixes,playlists,remoteLists,shelves,connected) {
        buildList {
            if(connected) {
                mixes.filter {it.songs.isNotEmpty()}.forEach {m->add(EchoHomeChoice("mix:${m.id}",m.name,"Spotify · "+m.readableDescription.ifBlank {"Made for you"},m.imageUrl,EchoHomeChoices.daily(m.name),m.songs.map {it.toSong()}))}
                playlists.filter {it.spotifyId!=null && it.songs.isNotEmpty()}.forEach {p->add(EchoHomeChoice("spotify:${p.id}",p.name,"Playlist · Spotify",p.coverUrl ?: p.songs.firstOrNull()?.thumbnailUrl,songs=p.songs.map {it.toSong()}))}
            }
            (remoteLists+shelves.flatMap {it.items}).filter {it.browseId!=null && MusicRepository.typeOf(it.browseId!!)==BrowseType.PLAYLIST && !it.title.contains("replay mix",ignoreCase=true)}.forEach {p->
                add(EchoHomeChoice("youtube:${p.browseId}",p.title,p.subtitle.ifBlank {"Playlist · YouTube Music"},p.thumbnailUrl,item=p))
            }
        }
    }
    val hero=EchoHomeChoices.pick(candidates,selected,seed)
    LaunchedEffect(hero?.id) {selected=hero?.id}
    val refresh:()->Unit={seed=kotlin.random.Random.nextLong();selected=null;MusicRepository.refreshHomeRecommendations();loader.reload(keepContent=true);SpotifyConnection.checkPlaylists(withMixes=true)}
    val openHero:()->Unit={hero?.let {h->if(h.songs.isNotEmpty()) actions.playAll(h.songs,0,false,h.title) else h.item?.let(onItemClick)}}''')
patch(p,'    LazyColumn(Modifier.fillMaxSize().echoBackground()', '''    com.opentune.ui.components.MarkRefreshBox(isRefreshing=state is UiState.Loading,onRefresh=refresh,modifier=Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().echoBackground()''')
patch(p,'.clip(shape).clickable { onItemClick(hero) }', '.clip(shape).clickable(onClick=openHero)')
patch(p,'Artwork(hero.thumbnailUrl,', 'Artwork(hero.art,')
patch(p,'{ onItemClick(hero) }, glass = true)', 'openHero, glass = true)')
patch(p,'EchoPill("Try again", AppIcons.Refresh, onClick = { loader.reload() })','EchoPill("Try again", AppIcons.Refresh, onClick = refresh)')
f=r/p;s=f.read_text();pos=s.rfind('\n}');s=s[:pos]+'\n    }'+s[pos:];f.write_text(s)
print('Approved mobile gradient, search clear/undo and stable daily/random playlist selection applied')
