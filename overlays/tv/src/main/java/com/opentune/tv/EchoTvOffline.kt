package com.opentune.tv

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.opentune.data.download.Downloads
import com.opentune.data.download.DownloadState
import com.opentune.data.local.LocalMusic
import com.opentune.data.local.MusicFolder
import com.opentune.data.model.Song
import com.opentune.data.settings.AppSettings
import kotlinx.coroutines.CancellationException

@Composable
internal fun EchoTvOfflineScreen(nav:TvNav,onBack:()->Unit) {
    val context=LocalContext.current
    val entries by Downloads.entries.collectAsState()
    val settings by AppSettings.library.collectAsState()
    var local by remember {mutableStateOf(false)}
    var songs by remember {mutableStateOf<List<Song>>(emptyList())}
    var loading by remember {mutableStateOf(false)}
    var error by remember {mutableStateOf<String?>(null)}
    val folder=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {uri->if(uri!=null && !MusicFolder.use(context,uri)) error="Could not keep access to that folder."}
    LaunchedEffect(local,settings.localTree) {
        if(!local || settings.localTree==null) return@LaunchedEffect
        loading=true
        try {songs=LocalMusic.tracks(context,settings);error=null} catch(e:CancellationException) {throw e} catch(_:Exception) {error="Could not read that music folder."} finally {loading=false}
    }
    EchoTvSettingsPage(if(local) "On this device" else "Downloads","Your music, kept close.",onBack) {
        item {Row(Modifier.safeSides(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {TvPillButton("Downloads",{local=false},primary=!local);TvPillButton("On this device",{local=true},primary=local)}}
        if(local) {
            item {TvRowButton("Choose folder",{try {folder.launch(null)} catch(_:Exception) {error="This TV has no document picker installed."}},Modifier.safeSides(),subtitle=settings.localTreeName,icon=Icons.Rounded.FolderOpen,entryFocus=true)}
            if(loading) item {TvLoadingState(label="Reading music…")}
            if(!loading && songs.isEmpty()) item {TvNote("Choose a music folder to see its songs here.")}
            itemsIndexed(songs,key={_,s->s.videoId}) {i,s->TvSongRow(s.title,s.artist,s.durationText,s.thumbnailUrl,{nav.playList(songs,i,"On this device")},modifier=Modifier.safeSides(),focusKey="local:${s.videoId}")}
        } else {
            if(entries.isEmpty()) item {TvEmptyState("No downloads yet",message="Songs downloaded in ECHO will appear here.",icon=Icons.Rounded.Download)}
            itemsIndexed(entries.values.toList(),key={_,d->d.song.videoId}) {_,d->
                TvRowButton(d.song.title,{if(d.state==DownloadState.DONE) nav.play(d.song.toSong(),"Downloads")},Modifier.safeSides(),subtitle=d.song.artist,icon=if(d.state==DownloadState.DONE) Icons.Rounded.CheckCircle else Icons.Rounded.Downloading,value=when(d.state) {DownloadState.DONE->"Saved";DownloadState.DOWNLOADING->"${(d.progress*100).toInt()}%";DownloadState.QUEUED->"Waiting";else->"Failed"})
            }
        }
        error?.let {message->item {TvNote(message)}}
    }
}
