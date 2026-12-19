package com.opentune.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.model.Song
import com.opentune.data.library.LibraryStore
import com.opentune.playback.SleepTimer

@Composable
internal fun EchoTvPlayerBody(nav:TvNav,song:Song) {
    val p=nav.player
    var pane by rememberSaveable {mutableStateOf("")}
    var pairing by rememberSaveable {mutableStateOf(false)}
    var timer by rememberSaveable {mutableStateOf(false)}
    var returning by remember {mutableStateOf("")}
    val lyricsButton=remember {FocusRequester()};val devicesButton=remember {FocusRequester()};val play=remember {FocusRequester()};val queueButton=remember {FocusRequester()};val queueEntry=remember {FocusRequester()};val devicesEntry=remember {FocusRequester()}
    var jumps by remember {mutableIntStateOf(0)}
    val input=androidx.compose.ui.platform.LocalInputModeManager.current.inputMode
    LaunchedEffect(pairing,timer,pane,input) {
        if(!pairing && !timer) {withFrameNanos { };runCatching {when(pane) {"Play on"->devicesEntry.requestFocus();"Queue"->Unit;"Lyrics"->lyricsButton.requestFocus();else->if(pane.isBlank() && returning.isNotBlank()) {when(returning) {"Queue"->queueButton;"Lyrics"->lyricsButton;else->devicesButton}.requestFocus();returning=""} else play.requestFocus()}}}
    }
    BackHandler(enabled=pane.isNotBlank()) {returning=pane;pane=""}
    if(pairing) {BackHandler {pairing=false};PairWithPhonePanel(nav.remote) {pairing=false};return}
    if(timer) {EchoTvSleepScreen {timer=false};return}
    val switch:(String)->Unit={next->returning=if(pane==next) next else "";pane=if(pane==next) "" else next;if(next=="Queue") jumps++}
    val night:()->Unit={EchoTvPreferences.update {it.copy(night=true)};nav.open(Dest.Night)}
    BoxWithConstraints(Modifier.fillMaxSize().cinemaBackground().onPreviewKeyEvent {mediaKey(it,p,10_000L)}.testTag("echo-tv-full-player")) {
        val compact=maxWidth<800.dp
        val cover=minOf(maxHeight*.60f,maxWidth*.36f,300.dp)
        Column(Modifier.fillMaxSize().padding(TvSafe.Horizontal,TvSafe.Vertical),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth().height(34.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                TvIconButton(Icons.Rounded.ArrowBack,"Back",{if(pane.isNotBlank()) pane="" else if(!nav.back()) nav.goTab(Dest.Home)},size=32.dp)
                EchoTvBrand()
                Spacer(Modifier.weight(1f))
                val remote by p.controlling.collectAsState()
                remote?.let {Text("Playing on ${it.name}",fontSize=12.sp,color=TvColors.TextDim,maxLines=1)}
                TvIconButton(Icons.Rounded.Bedtime,"Sleep timer",{timer=true},size=32.dp)
            }
            if(pane.isBlank()) {
                Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(if(compact) 24.dp else 36.dp),verticalAlignment=Alignment.CenterVertically) {
                    Cover(song.thumbnailUrl,Modifier.size(cover).testTag("echo-tv-player-art"),TvShapes.Card,px=TvArt.Large)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(if(compact) 6.dp else 10.dp)) {
                        Text("NOW PLAYING",fontSize=10.sp,letterSpacing=2.sp,color=TvColors.TextDim)
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(song.title,style=if(compact) TvType.Headline else TvType.Display,modifier=Modifier.weight(1f),maxLines=if(compact) 1 else 2,overflow=TextOverflow.Ellipsis)
                            val liked by LibraryStore.liked.collectAsState()
                            val yes=liked.any {it.videoId==song.videoId}
                            TvIconButton(if(yes) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,if(yes) "Unlike" else "Like",{p.toggleLike(song)},active=yes,size=34.dp)
                        }
                        Text(song.artist,style=TvType.Meta,color=TvColors.TextDim,maxLines=1,overflow=TextOverflow.Ellipsis)
                        val loading by p.isBuffering.collectAsState();if(loading) Text("Loading…",fontSize=12.sp,color=TvColors.TextDim)
                        EchoCinemaTransport(nav,play,queueButton,lyricsButton,devicesButton,pane,switch,night,compact)
                    }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth().testTag("echo-tv-player-panel")) {
                    when(pane) {
                        "Lyrics" -> {
                            val words by p.words.collectAsState();val position by p.position.collectAsState();val duration by p.durationMs.collectAsState()
                            Row(Modifier.align(Alignment.TopStart),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                Cover(song.thumbnailUrl,Modifier.size(40.dp),TvShapes.Small)
                                Column {Text(song.title,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis);Text(song.artist,fontSize=12.sp,color=TvColors.TextDim,maxLines=1,overflow=TextOverflow.Ellipsis)}
                            }
                            EchoCinemaLyrics(words,position,duration,Modifier.align(Alignment.Center).fillMaxWidth(.88f))
                        }
                        "Queue" -> Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp)) {Text("Up next",style=TvType.Headline);Box(Modifier.weight(1f)) {QueuePane(nav,queueEntry,jumps) {runCatching {queueButton.requestFocus()}}}}
                        "Play on" -> Column(Modifier.fillMaxSize()) {Text("Play on",style=TvType.Headline);Box(Modifier.weight(1f)) {EchoTvDeviceList(Modifier.fillMaxSize(),remote=nav.remote,entry=devicesEntry) {pairing=true}}}
                    }
                }
                EchoCinemaTransport(nav,play,queueButton,lyricsButton,devicesButton,pane,switch,night,compact)
            }
        }
    }
}
@Composable
private fun EchoCinemaTransport(nav:TvNav,play:FocusRequester,queueButton:FocusRequester,lyricsButton:FocusRequester,devicesButton:FocusRequester,pane:String,switch:(String)->Unit,night:()->Unit,compact:Boolean) {
    val p=nav.player
    val position by p.position.collectAsState();val duration by p.durationMs.collectAsState()
    val shuffle by p.shuffle.collectAsState();val repeat by p.repeat.collectAsState();val playing by p.isPlaying.collectAsState()
    Column(Modifier.fillMaxWidth().testTag("echo-tv-player-dock"),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        SeekBar(position,duration,p::seekBy,p::seekTo)
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(compact) 12.dp else 22.dp)) {
                TvIconButton(Icons.Rounded.Shuffle,"Shuffle",p::toggleShuffle,active=shuffle,size=32.dp)
                TvIconButton(Icons.Rounded.SkipPrevious,"Previous",p::skipPrevious,size=38.dp)
                TvIconButton(if(playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,if(playing) "Pause" else "Play",p::togglePlayPause,primary=true,size=if(compact) 52.dp else 60.dp,focusRequester=play,entryFocus=true,focusKey="np:play")
                TvIconButton(Icons.Rounded.SkipNext,"Next",p::skipNext,size=38.dp)
                TvIconButton(if(repeat==1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,"Repeat",p::cycleRepeat,active=repeat!=0,size=32.dp)
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
            EchoCinemaAction(Icons.Rounded.Lyrics,"Lyrics",pane=="Lyrics",lyricsButton) {switch("Lyrics")}
            EchoCinemaAction(Icons.Rounded.QueueMusic,"Queue",pane=="Queue",queueButton) {switch("Queue")}
            EchoCinemaAction(Icons.Rounded.Devices,"Play on",pane=="Play on",devicesButton) {switch("Play on")}
            EchoCinemaAction(Icons.Rounded.NightsStay,"Night",false,onClick=night)
        }
    }
}
@Composable
private fun EchoCinemaAction(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,active:Boolean,focus:FocusRequester?=null,onClick:()->Unit) {
    TvSurface(onClick,Modifier.width(80.dp).height(34.dp).semantics {contentDescription=title},shape=TvShapes.Small,container=if(active) TvColors.SurfaceHigh else Color.Transparent,focusRequester=focus) {_ ->
        Row(Modifier.align(Alignment.Center),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {Icon(icon,null,Modifier.size(16.dp));Text(if(title=="Play on") "Devices" else title,fontSize=12.sp)}
    }
}
@Composable
internal fun EchoTvSleepScreen(onClose:()->Unit) {
    EchoTvSceneFocus("sleep-timer",initial=true)
    var selected by remember { mutableIntStateOf(30) }
    val state by SleepTimer.state.collectAsState()
    BackHandler(onBack=onClose)
    Box(Modifier.fillMaxSize().cinemaBackground().padding(32.dp),contentAlignment=Alignment.Center) {
        EchoTvPanel(Modifier.widthIn(max=620.dp).fillMaxWidth()) {
            Text("Sleep timer",style=TvType.Headline)
            Text("Let your music fade into the night.",style=TvType.Meta,color=TvColors.TextDim)
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {listOf(15,30,45,60,0).forEach {m->TvPillButton(if(m==0) "End of song" else "$m min",{selected=m},primary=selected==m,modifier=Modifier.height(42.dp))}}
            Text("Playback fades gently before a timed stop.",fontSize=14.sp,color=TvColors.TextDim)
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                TvPillButton("Start timer",{if(selected==0) SleepTimer.endOfTrack() else SleepTimer.startMinutes(selected);onClose()},primary=true,entryFocus=true)
                if(state!=SleepTimer.State.Off) TvPillButton("Cancel timer",{SleepTimer.cancel();onClose()})
                TvPillButton("Close",onClose)
            }
        }
    }
}
