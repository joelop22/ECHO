package com.opentune.tv

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.model.Song
import com.opentune.data.library.LibraryStore
import com.opentune.playback.SleepTimer
import kotlinx.coroutines.delay

@Composable
internal fun EchoTvPlayerBody(nav:TvNav,song:Song) {
    val p=nav.player
    val settings by EchoTvPreferences.state.collectAsState()
    var pane by rememberSaveable { mutableStateOf("Up next") }
    var pairing by rememberSaveable { mutableStateOf(false) }
    var timer by rememberSaveable { mutableStateOf(false) }
    var dark by remember { mutableStateOf(false) }
    var lastInput by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val time by produceState(java.time.LocalTime.now()) { while(true) { delay(60_000);value=java.time.LocalTime.now() } }
    val scheduled=settings.scheduled && (time.hour>=22 || time.hour<6)
    val night=settings.night || scheduled
    val inputMode=androidx.compose.ui.platform.LocalInputModeManager.current.inputMode
    val play=remember { FocusRequester() }
    val black=remember { FocusRequester() }
    val queueButton=remember { FocusRequester() }
    val queueEntry=remember { FocusRequester() }
    var jumps by remember { mutableIntStateOf(0) }
    LaunchedEffect(night,settings.nightView,lastInput) {
        dark=false
        if(night && settings.nightView=="Dark screen") { delay(30_000);dark=true }
    }
    LaunchedEffect(dark,pairing,timer,inputMode) { if(!pairing && !timer) {withFrameNanos { };runCatching { if(dark) black.requestFocus() else play.requestFocus() }} }
    LaunchedEffect(night,settings.nightView) { if(night && settings.nightView=="Lyrics") pane="Lyrics" }
    BackHandler(enabled=dark || pane!="Up next") { if(dark) {dark=false;lastInput=SystemClock.elapsedRealtime()} else pane="Up next" }
    if(pairing) { BackHandler { pairing=false };PairWithPhonePanel(nav.remote) {pairing=false};return }
    if(timer) { EchoTvSleepScreen {timer=false};return }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).onPreviewKeyEvent { event ->
        if(event.type==KeyEventType.KeyDown) {
            lastInput=SystemClock.elapsedRealtime()
            if(dark && event.key in listOf(Key.DirectionUp,Key.DirectionDown,Key.DirectionLeft,Key.DirectionRight,Key.DirectionCenter,Key.Enter,Key.Back)) {dark=false;return@onPreviewKeyEvent true}
        }
        mediaKey(event,p,10_000L)
    }.testTag("echo-tv-full-player")) {
        val compact=maxWidth<800.dp
        val cover=minOf(if(compact) 168.dp else 220.dp,(maxHeight-54.dp)*.42f)
        Column(Modifier.fillMaxSize().padding(horizontal=TvSafe.Horizontal,vertical=TvSafe.Vertical).alpha(if(night) 1f-settings.dim/100f else 1f),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth().height(36.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                TvIconButton(Icons.Rounded.ArrowBack,"Back",{nav.back()},size=34.dp)
                EchoTvBrand()
                Spacer(Modifier.weight(1f))
                Text(if(night) "NIGHT LISTENING" else "YOUR SOUND. YOUR SPACE.",fontSize=11.sp,letterSpacing=1.4.sp,color=TvColors.TextDim)
                if(night) Text(time.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a")),fontSize=14.sp,color=TvColors.TextDim)
            }
            Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(if(compact) 18.dp else 24.dp),verticalAlignment=Alignment.CenterVertically) {
                Cover(song.thumbnailUrl,Modifier.size(cover).testTag("echo-tv-player-art"),TvShapes.Card,px=TvArt.Large)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    if(!compact) Text("NOW PLAYING",fontSize=10.sp,letterSpacing=1.8.sp,color=TvColors.TextDim)
                    Text(song.title,fontSize=if(compact) 24.sp else 32.sp,lineHeight=if(compact) 29.sp else 38.sp,maxLines=if(compact) 1 else 2,overflow=TextOverflow.Ellipsis)
                    Text(song.artist,fontSize=16.sp,color=TvColors.TextDim,maxLines=1,overflow=TextOverflow.Ellipsis)
                    val buffering by p.isBuffering.collectAsState()
                    val remote by p.controlling.collectAsState()
                    if(buffering) Text("Loading…",fontSize=12.sp,color=TvColors.TextDim)
                    remote?.let {Text("Playing on ${it.name}",fontSize=12.sp,color=TvColors.TextDim,maxLines=1)}
                    Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                        EchoTvSmallAction(Icons.Rounded.Lyrics,"Lyrics",pane=="Lyrics") {pane=if(pane=="Lyrics") "Up next" else "Lyrics"}
                        EchoTvSmallAction(Icons.Rounded.QueueMusic,"Queue",pane=="Queue",queueButton) {pane=if(pane=="Queue") "Up next" else "Queue";jumps++}
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                        EchoTvSmallAction(Icons.Rounded.Devices,"Play on",pane=="Play on") {pane=if(pane=="Play on") "Up next" else "Play on"}
                        EchoTvSmallAction(Icons.Rounded.NightsStay,"Night",night) {EchoTvPreferences.update {it.copy(night=!night)}}
                    }
                }
                EchoTvPanel(Modifier.weight(if(compact) 1.05f else 1.15f).fillMaxHeight().testTag("echo-tv-player-panel")) {
                    Text(pane,style=TvType.ItemTitle)
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when(pane) {
                            "Lyrics" -> LyricsPane(p)
                            "Queue" -> QueuePane(nav,queueEntry,jumps) {runCatching {queueButton.requestFocus()}}
                            "Play on" -> EchoTvDeviceList {pairing=true}
                            else -> EchoTvUpNext(nav)
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().echoTvGlass(TvShapes.Card).padding(horizontal=18.dp,vertical=8.dp).testTag("echo-tv-player-dock")) {
                val position by p.position.collectAsState()
                val duration by p.durationMs.collectAsState()
                SeekBar(position,duration,p::seekBy,p::seekTo)
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                    val likes by LibraryStore.liked.collectAsState()
                    val liked=likes.any {it.videoId==song.videoId}
                    TvIconButton(if(liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,if(liked) "Unlike" else "Like",{p.toggleLike(song)},active=liked,size=36.dp)
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(compact) 12.dp else 24.dp)) {
                        val shuffle by p.shuffle.collectAsState();val repeat by p.repeat.collectAsState();val playing by p.isPlaying.collectAsState()
                        TvIconButton(Icons.Rounded.Shuffle,"Shuffle",p::toggleShuffle,active=shuffle,size=36.dp)
                        TvIconButton(Icons.Rounded.SkipPrevious,"Previous",p::skipPrevious,size=40.dp)
                        TvIconButton(if(playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,if(playing) "Pause" else "Play",p::togglePlayPause,primary=true,size=if(compact) 52.dp else 58.dp,focusRequester=play,entryFocus=true,focusKey="np:play")
                        TvIconButton(Icons.Rounded.SkipNext,"Next",p::skipNext,size=40.dp)
                        TvIconButton(if(repeat==1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,"Repeat",p::cycleRepeat,active=repeat!=0,size=36.dp)
                    }
                    TvIconButton(Icons.Rounded.Bedtime,"Sleep timer",{timer=true},size=36.dp)
                }
            }
        }
        if(dark) Box(Modifier.fillMaxSize().background(Color.Black).focusRequester(black).focusable().clickable {dark=false;lastInput=SystemClock.elapsedRealtime()}.testTag("echo-tv-dark-screen"))
    }
}

@Composable
private fun EchoTvSmallAction(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,active:Boolean,focus:FocusRequester?=null,onClick:()->Unit) {
    TvSurface(onClick,Modifier.width(84.dp).height(36.dp).semantics {contentDescription=title},shape=TvShapes.Small,container=if(active) TvColors.SurfaceTop else TvColors.Surface,focusRequester=focus) { _ ->
        Row(Modifier.align(Alignment.Center),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {Icon(icon,null,Modifier.size(15.dp));Text(title,fontSize=12.sp)}
    }
}

@Composable
private fun EchoTvUpNext(nav:TvNav) {
    val queue by nav.player.queue.collectAsState();val current by nav.player.currentIndex.collectAsState()
    val next=queue.withIndex().filter {it.index>current}.take(3)
    if(next.isEmpty()) Text("Your next song will appear here.",fontSize=14.sp,color=TvColors.TextDim)
    else LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp)) {itemsIndexed(next,key={_,v->"${v.index}:${v.value.videoId}"}) {_,v ->
        TvSurface({nav.player.playQueueItem(v.index)},Modifier.fillMaxWidth(),shape=TvShapes.Small,container=Color.Transparent) {_ ->
            Row(Modifier.padding(4.dp),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically) {
                Cover(v.value.thumbnailUrl,Modifier.size(36.dp),TvShapes.Small)
                Column(Modifier.weight(1f)) {Text(v.value.title,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis);Text(v.value.artist,fontSize=11.sp,maxLines=1,color=TvColors.TextDim)}
            }
        }
    }}
}

@Composable
internal fun EchoTvSleepScreen(onClose:()->Unit) {
    EchoTvSceneFocus("sleep-timer",initial=true)
    var selected by remember { mutableIntStateOf(30) }
    val state by SleepTimer.state.collectAsState()
    BackHandler(onBack=onClose)
    Box(Modifier.fillMaxSize().background(Color.Black).padding(32.dp),contentAlignment=Alignment.Center) {
        EchoTvPanel(Modifier.widthIn(max=620.dp).fillMaxWidth()) {
            Text("Sleep timer",style=TvType.Headline)
            Text("Let your music fade into the night.",style=TvType.Meta,color=TvColors.TextDim)
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {listOf(15,30,60,0).forEach {m->TvPillButton(if(m==0) "End of song" else "$m min",{selected=m},primary=selected==m,modifier=Modifier.height(42.dp))}}
            Text("Playback fades gently before a timed stop.",fontSize=14.sp,color=TvColors.TextDim)
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                TvPillButton("Start timer",{if(selected==0) SleepTimer.endOfTrack() else SleepTimer.startMinutes(selected);onClose()},primary=true,entryFocus=true)
                if(state!=SleepTimer.State.Off) TvPillButton("Cancel timer",{SleepTimer.cancel();onClose()})
                TvPillButton("Close",onClose)
            }
        }
    }
}
