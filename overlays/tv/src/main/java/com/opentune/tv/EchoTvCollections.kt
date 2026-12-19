package com.opentune.tv

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.MusicRepository
import com.opentune.data.account.AccountStore
import com.opentune.data.history.History
import com.opentune.data.library.LibraryStore
import com.opentune.data.library.LibraryCache
import com.opentune.data.model.Song
import com.opentune.data.spotify.ExportedPlaylists
import com.opentune.data.spotify.PlaylistImport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class EchoLibraryCard(val key:String,val title:String,val subtitle:String,val art:String?,val open:()->Unit)

@Composable
internal fun EchoTvLibrary(nav:TvNav) {
    val signedIn by AccountStore.signedIn.collectAsState()
    val liked by LibraryStore.liked.collectAsState()
    val local by LibraryStore.playlists.collectAsState()
    val remote by LibraryCache.playlists.collectAsState()
    val saved by LibraryStore.savedLists.collectAsState()
    var filter by rememberSaveable { mutableStateOf("Playlists") }
    var adding by rememberSaveable { mutableStateOf(false) }
    EchoTvSceneFocus("library:$adding")
    LaunchedEffect(signedIn) {if(signedIn) runCatching {MusicRepository.libraryPlaylists()}}
    if(adding) {EchoTvAddPlaylist(nav) {adding=false};return}
    val cards=mutableListOf<EchoLibraryCard>()
    if(filter=="Playlists") {
        cards+=EchoLibraryCard("liked","Liked songs",songCount(liked.size),liked.firstOrNull()?.thumbnailUrl) {nav.open(Dest.Liked)}
        local.forEach {p->cards+=EchoLibraryCard("local:${p.id}",p.name,songCount(p.songs.size),p.songs.firstOrNull()?.thumbnailUrl) {nav.open(Dest.Local(p.id))}}
        remote.forEachIndexed {i,p->cards+=EchoLibraryCard("remote:$i:${p.browseId}",p.title,p.subtitle,p.thumbnailUrl) {nav.openShelfItem(p,"Library")}}
    } else saved.filter {if(filter=="Artists") it.browseId.startsWith("UC") else MusicRepository.typeOf(it.browseId)==com.opentune.data.model.BrowseType.ALBUM}.forEach {p->
        cards+=EchoLibraryCard("saved:${p.browseId}",p.title,p.subtitle,p.thumbnailUrl) {if(filter=="Artists") nav.open(Dest.Artist(p.browseId,p.title)) else nav.open(Dest.Collection(p.browseId,p.title,p.thumbnailUrl))}
    }
    BoxWithConstraints(Modifier.fillMaxSize().testTag("echo-tv-library")) {
        val columns=if(maxWidth<680.dp) 2 else 3
        TvPage(spacing=18.dp,scroll=TvScroll.List) {
            item {Row(Modifier.safeSides().fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                Text("Your music",style=TvType.Headline)
                TvPillButton("Add playlist",{adding=true},icon=Icons.Rounded.Add,modifier=Modifier.height(40.dp))
            }}
            item {Row(Modifier.safeSides(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {listOf("Playlists","Albums","Artists","Liked").forEach {label->TvSurface({if(label=="Liked") nav.open(Dest.Liked) else filter=label},Modifier.height(38.dp).width(100.dp),container=Color.Transparent,shape=TvShapes.Small) {_ -> Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally) {Text(label,fontSize=16.sp,color=if(filter==label) Color.White else TvColors.TextDim);Spacer(Modifier.height(8.dp));Box(Modifier.width(36.dp).height(2.dp).background(if(filter==label) Color.White else Color.Transparent))}}}}}
            itemsIndexed(cards.chunked(columns),key={i,_->"grid:$filter:$i"}) {row,chunk->
                Row(Modifier.safeSides().fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                    chunk.forEachIndexed {i,c->
                        TvSurface(c.open,Modifier.weight(1f).height(174.dp),shape=TvShapes.Small,container=Color.Transparent,focusKey=c.key,entryFocus=row==0&&i==0) {_ ->
                            Column(Modifier.fillMaxSize().padding(4.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                Box(Modifier.fillMaxWidth().weight(1f)) {
                                    Cover(c.art,Modifier.matchParentSize(),TvShapes.Small)
                                    if(c.key=="liked") Icon(Icons.Rounded.Favorite,null,Modifier.align(Alignment.Center).size(30.dp))
                                }
                                Text(c.title,fontSize=16.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                                Text(c.subtitle,fontSize=12.sp,color=TvColors.TextDim,maxLines=1,overflow=TextOverflow.Ellipsis)
                            }
                        }
                    }
                    repeat(columns-chunk.size) {Spacer(Modifier.weight(1f))}
                }
            }
            if(cards.isEmpty()) item {TvEmptyState("No saved ${filter.lowercase()} yet",message="Your saved collection will appear here.")}
            if(filter=="Playlists" && !signedIn) item {Row(Modifier.safeSides(),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.CenterVertically) {Text("Bring your YouTube Music library to ECHO.",fontSize=16.sp,color=TvColors.TextDim);TvPillButton("Sign in",{nav.goTab(Dest.Settings)},modifier=Modifier.height(38.dp))}}
        }
    }
}

@Composable
internal fun EchoTvSongListPage(nav:TvNav,title:String,subtitle:String?,songs:List<Song>,source:String,empty:String,art:String?,round:Boolean,note:String?,more:LazyListScope.()->Unit,kind:String?,covers:Boolean,songsTitle:String?) {
    val playing by nav.player.currentSong.collectAsState()
    val memory=LocalPageMemory.current
    Row(Modifier.fillMaxSize().safeSides().padding(top=8.dp,bottom=10.dp).testTag("echo-tv-collection"),horizontalArrangement=Arrangement.spacedBy(26.dp)) {
        Column(Modifier.width(210.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Cover(art,Modifier.size(154.dp),if(round) TvShapes.Round else TvShapes.Card,px=TvArt.Large)
            if(kind!=null) Text(kind.uppercase(),fontSize=11.sp,letterSpacing=1.7.sp,color=TvColors.TextDim)
            Text(title,style=TvType.Headline,maxLines=3,overflow=TextOverflow.Ellipsis)
            if(!subtitle.isNullOrBlank()) Text(subtitle,fontSize=15.sp,maxLines=3,color=TvColors.TextDim)
            if(songs.isNotEmpty()) Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                TvPillButton("Play",{nav.playList(songs,0,source)},primary=true,icon=Icons.Rounded.PlayArrow,entryFocus=true,focusKey="play",modifier=Modifier.height(42.dp).focusProperties {memory?.requesters?.get("song/0:${songs.first().videoId}")?.let {right=it;down=it}})
                TvIconButton(Icons.Rounded.Shuffle,"Shuffle",{nav.playList(songs,0,source,shuffle=true)},size=42.dp,focusKey="shuffle")
            }
            if(!note.isNullOrBlank()) Text(note,fontSize=13.sp,color=TvColors.TextDim,maxLines=6,overflow=TextOverflow.Ellipsis)
        }
        LazyColumn(Modifier.weight(1f).fillMaxHeight().echoTvGlass(TvShapes.Card).padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp),contentPadding=PaddingValues(6.dp)) {
            item {Text(songsTitle ?: "Songs",style=TvType.ItemTitle,modifier=Modifier.padding(bottom=6.dp))}
            if(songs.isEmpty()) item {Text(empty,fontSize=16.sp,color=TvColors.TextDim)}
            itemsIndexed(songs,key={i,s->"$i:${s.videoId}"}) {i,s->
                TvSongRow(s.title,s.artist,s.durationText,if(covers) s.thumbnailUrl else null,{nav.playList(songs,i,source)},index=i+1,playing=s.videoId==playing?.videoId,showCover=covers,focusKey="song/$i:${s.videoId}")
            }
            more()
        }
    }
}

@Composable
internal fun EchoTvAddPlaylist(nav:TvNav,onClose:()->Unit) {
    var create by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var explanation by rememberSaveable { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    var reading by remember { mutableStateOf(false) }
    EchoTvSceneFocus("add-playlist:$create:$explanation")
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val progress by PlaylistImport.progress.collectAsState()
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {uri:Uri?->
        if(uri!=null) scope.launch {
            reading=true;problem=null
            try {
                val lists=withContext(Dispatchers.IO) {
                    val fileName=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use {if(it.moveToFirst()) it.getString(0) else null} ?: "Playlist.csv"
                    val bytes=context.contentResolver.openInputStream(uri)?.use {it.readBytes()} ?: error("The file could not be opened.")
                    require(bytes.size<=20*1024*1024) {"Choose a playlist export smaller than 20 MB."}
                    ExportedPlaylists.read(fileName,bytes)
                }
                require(lists.isNotEmpty()) {"No songs found. Choose an Exportify CSV or ZIP."}
                PlaylistImport.startAll(lists.map {p->p.name to (suspend {p.tracks})})
            } catch(e:CancellationException) {throw e} catch(e:Exception) {problem=e.message ?: "Could not read that playlist."} finally {reading=false}
        }
    }
    fun choose() {try {picker.launch(arrayOf("text/csv","application/zip","text/plain","*/*"))} catch(_:Exception) {problem="This TV has no file picker. Install a document picker or use a TV with file access."}}
    BackHandler {if(create || explanation) {create=false;explanation=false} else onClose()}
    TvPage(title=if(create) "Create playlist" else if(explanation) "Import from Spotify" else "Add playlist",spacing=16.dp) {
        if(create) {
            item {TvTextField(name,{name=it},"Playlist name",Modifier.safeSides(),editNow=true)}
            item {Row(Modifier.safeSides(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {TvPillButton("Create",{if(name.isNotBlank()) {val id=LibraryStore.createPlaylist(name.trim());onClose();nav.open(Dest.Local(id))}},primary=true);TvPillButton("Cancel",{create=false})}}
        } else {
            if(explanation) item {EchoTvPanel(Modifier.safeSides().fillMaxWidth()) {Text("Export your playlists with Exportify on your phone or computer, then choose the CSV or ZIP on this TV.",style=TvType.Body);Text("Songs are matched on YouTube Music. This imports playlists; it does not stream Spotify audio.",style=TvType.Meta,color=TvColors.TextDim)}}
            if(!explanation) item {TvRowButton("Create playlist",{create=true},Modifier.safeSides(),icon=Icons.Rounded.Add,entryFocus=true)}
            if(!explanation) item {TvRowButton("Import from Spotify",{explanation=true},Modifier.safeSides(),subtitle="Bring an Exportify playlist file",icon=Icons.Rounded.CloudDownload)}
            item {TvRowButton(if(explanation) "Choose exported file" else "Import a file",{choose()},Modifier.safeSides(),subtitle="CSV or ZIP",icon=Icons.Rounded.Description)}
            if(reading) item {TvLoadingState(label="Reading playlist…")}
            problem?.let {message->item {TvNote(message)}}
            progress?.let {p->item {EchoTvPanel(Modifier.safeSides().fillMaxWidth()) {
                Text(p.name,style=TvType.Title)
                Text(if(p.finished) "${p.matched} matched · ${p.missed.size} unavailable" else "${p.done} of ${p.total} tracks checked",style=TvType.Body)
                p.error?.let {Text(it,color=TvColors.Error)}
                if(p.finished) p.playlistId?.let {id->TvPillButton("View playlist",{onClose();nav.open(Dest.Local(id))},primary=true)}
                if(!p.finished) TvPillButton("Cancel import",PlaylistImport::cancel)
            }}}
            item {TvPillButton("Back",{if(explanation) explanation=false else onClose()},Modifier.safeSides())}
        }
    }
}
