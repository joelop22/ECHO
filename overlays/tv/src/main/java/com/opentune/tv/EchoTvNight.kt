package com.opentune.tv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import com.opentune.data.settings.AppSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.lyrics.Lyrics
import com.opentune.data.lyrics.lyricsOffset
import com.opentune.data.model.Song
import kotlinx.coroutines.delay

internal object EchoNightRules {
    fun canonical(mode:String)=when(mode) {"Artwork","Dim player"->"Artwork";"Black screen","Dark screen"->"Black screen";else->"Lyrics"}
    fun scheduleWindow(now:java.time.LocalDateTime):String? = when {
        now.hour>=22 -> now.toLocalDate().toString()
        now.hour<6 -> now.toLocalDate().minusDays(1).toString()
        else -> null
    }
}
internal data class EchoLyricWindow(val previous:String="",val current:String="",val next:String="",val index:Int=0)
internal fun echoLyricWindow(lyrics:Lyrics,position:Long,duration:Long):EchoLyricWindow {
    val lines:List<String>;val index:Int
    when(lyrics) {
        is Lyrics.Synced -> {lines=lyrics.lines.map {it.text};index=activeLine(lyrics.lines,position+lyricsOffset(null,lyrics))}
        is Lyrics.Plain -> {lines=lyrics.text.lines().map {it.trim()}.filter {it.isNotBlank()};index=if(duration>0) ((position.toDouble()/duration).coerceIn(0.0,.999)*lines.size).toInt() else 0}
    }
    return EchoLyricWindow(lines.getOrNull(index-1).orEmpty(),lines.getOrNull(index).orEmpty(),lines.getOrNull(index+1).orEmpty(),index)
}
@Composable
internal fun EchoNightSchedule(nav:TvNav) {
    val settings by EchoTvPreferences.state.collectAsState()
    if(!settings.scheduled) return
    val now by produceState(java.time.LocalDateTime.now()) {while(true) {delay(60_000);value=java.time.LocalDateTime.now()}}
    val playing by nav.player.isPlaying.collectAsState()
    var entered by remember {mutableStateOf<String?>(null)}
    val window=EchoNightRules.scheduleWindow(now)
    LaunchedEffect(window,playing,nav.current) {
        if(window!=null && entered!=window && playing && nav.current==Dest.NowPlaying) {
            entered=window;EchoTvPreferences.update {it.copy(night=true)};nav.open(Dest.Night)
        }
    }
}
@Composable
internal fun EchoTvNightSettings(nav:TvNav?=LocalEchoTvNav.current,onBack:()->Unit) {
    val prefs by EchoTvPreferences.state.collectAsState()
    val song=nav?.player?.currentSong?.collectAsState()?.value
    val mode=EchoNightRules.canonical(prefs.nightView)
    EchoTvSettingsPage("Night mode","A separate, calmer space for late listening.",onBack) {
        item {Row(Modifier.safeSides().fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            listOf("Lyrics","Artwork","Black screen").forEach {view->
                TvSurface({EchoTvPreferences.update {it.copy(nightView=view)}},Modifier.weight(1f).height(92.dp),shape=TvShapes.Small,entryFocus=mode==view,focusKey="night:$view") {_ ->
                    Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        Icon(when(view) {"Lyrics"->Icons.Rounded.Lyrics;"Artwork"->Icons.Rounded.Image;else->Icons.Rounded.Tv},null,Modifier.size(25.dp))
                        Text(view,fontSize=16.sp)
                    }
                    if(mode==view) Icon(Icons.Rounded.CheckCircle,null,Modifier.align(Alignment.TopEnd).padding(8.dp).size(18.dp))
                }
            }
        }}
        item {
            Column(Modifier.safeSides().fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {Text("Night brightness",style=TvType.ItemTitle);Text("${prefs.nightBrightness}%",style=TvType.Meta)}
                EchoCinemaSlider(prefs.nightBrightness.toFloat(),5f..100f,"Night brightness") {v->EchoTvPreferences.update {it.copy(nightBrightness=v.toInt(),dim=100-v.toInt())}}
                Text("Applies to Lyrics and Artwork. Black screen stays completely black.",fontSize=13.sp,color=TvColors.TextDim)
            }
        }
        item {TvToggleRow("Schedule",prefs.scheduled,{on->EchoTvPreferences.update {it.copy(scheduled=on)}},Modifier.safeSides(),subtitle="10 PM – 6 AM, this TV's local time")}
        item {Row(Modifier.safeSides(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
            TvPillButton("Start night mode",{if(nav!=null && song!=null) {EchoTvPreferences.update {it.copy(night=true)};nav.open(Dest.Night)}},primary=true,icon=Icons.Rounded.NightsStay,focusKey="night:start")
            Text(if(song==null) "Start a song first." else "Press Back or a direction key to leave. Playback continues.",fontSize=13.sp,color=TvColors.TextDim,maxLines=2)
        }}
    }
}

/** A real remote-adjustable slider, not a cycling percentage label. */
@Composable
internal fun EchoCinemaSlider(value:Float,range:ClosedFloatingPointRange<Float>,label:String,onChange:(Float)->Unit) {
    androidx.compose.material3.Slider(value=value,onValueChange=onChange,valueRange=range,modifier=Modifier.fillMaxWidth().height(38.dp).testTag("slider:$label")
        .onPreviewKeyEvent {e->if(e.type==KeyEventType.KeyDown && e.key in listOf(Key.DirectionLeft,Key.DirectionRight)) {onChange((value+if(e.key==Key.DirectionRight) 5f else -5f).coerceIn(range.start,range.endInclusive));true} else false},
        colors=androidx.compose.material3.SliderDefaults.colors(thumbColor=Color.White,activeTrackColor=Color(0xFFADE5D2),inactiveTrackColor=Color(0xFF353C41)))
}
@Composable
internal fun EchoTvNightDisplay(nav:TvNav) {
    val p=nav.player
    val song by p.currentSong.collectAsState();val words by p.words.collectAsState();val position by p.position.collectAsState();val duration by p.durationMs.collectAsState()
    val prefs by EchoTvPreferences.state.collectAsState()
    val focus=remember {FocusRequester()};val input=LocalInputModeManager.current.inputMode
    val leave:()->Unit={EchoTvPreferences.update {it.copy(night=false)};if(!nav.back()) nav.goTab(Dest.Home)}
    BackHandler(onBack=leave)
    LaunchedEffect(input) {withFrameNanos { };runCatching {focus.requestFocus()}}
    Box(Modifier.fillMaxSize().focusRequester(focus).focusable().onPreviewKeyEvent {e->
        if(mediaKey(e,p,10_000L)) true
        else if(e.type==KeyEventType.KeyDown && e.key in listOf(Key.DirectionUp,Key.DirectionDown,Key.DirectionLeft,Key.DirectionRight,Key.DirectionCenter,Key.Enter)) {leave();true} else false
    }.pointerInput(Unit) {detectTapGestures {leave()}}.testTag("echo-tv-night-page")) {
        EchoNightContent(song,words,position,duration,EchoNightRules.canonical(prefs.nightView),prefs.nightBrightness)
    }
}
@Composable
internal fun EchoNightContent(song:Song?,words:Words,position:Long,duration:Long,mode:String,brightness:Int) {
    if(EchoNightRules.canonical(mode)=="Black screen") {
        Box(Modifier.fillMaxSize().background(Color.Black).testTag("echo-tv-night-black"));return
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        BoxWithConstraints(Modifier.fillMaxSize().alpha(brightness.coerceIn(5,100)/100f).cinemaBackground().testTag("echo-tv-night-content")) {
            val artworkSide=minOf(maxHeight*.52f,250.dp)
            if(EchoNightRules.canonical(mode)=="Artwork") {
                Column(Modifier.align(Alignment.Center).testTag("echo-night-artwork-group").widthIn(max=maxWidth*.48f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Cover(song?.thumbnailUrl,Modifier.size(artworkSide).testTag("echo-night-artwork"),TvShapes.Card,px=TvArt.Large)
                    if(song!=null) {Text(song.title,style=TvType.Headline,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis);Text(song.artist,style=TvType.Meta,color=TvColors.TextDim,textAlign=TextAlign.Center,maxLines=1)}
                }
            } else {
                if(song!=null) Row(Modifier.align(Alignment.TopStart).widthIn(max=maxWidth*.45f).padding(TvSafe.Horizontal,TvSafe.Vertical).testTag("echo-night-track-info"),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Cover(song.thumbnailUrl,Modifier.size(40.dp),TvShapes.Small,px=TvArt.Small)
                    Column {Text(song.title,fontSize=14.sp,maxLines=1);Text(song.artist,fontSize=12.sp,color=TvColors.TextDim,maxLines=1)}
                }
                EchoCinemaLyrics(words,position,duration,Modifier.align(Alignment.Center).fillMaxWidth(.82f))
            }
        }
    }
}
@Composable
internal fun EchoCinemaLyrics(words:Words,position:Long,duration:Long,modifier:Modifier=Modifier) {
    BoxWithConstraints(modifier) {
    val compact=maxHeight<220.dp
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(if(compact) 8.dp else 18.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        when(words) {
            Words.Looking -> Text("Setting up the lyrics…",style=TvType.Title,color=TvColors.TextDim,textAlign=TextAlign.Center)
            Words.None -> Text("No lyrics for this one",style=TvType.Title,color=TvColors.TextDim,textAlign=TextAlign.Center)
            is Words.Ready -> {
                val window=echoLyricWindow(words.lyrics,position,duration)
                val ui by AppSettings.ui.collectAsState()
                val prefs by EchoTvPreferences.state.collectAsState()
                val blurred=ui.blurLyrics && !ui.reduceBlur && !ui.liteMode && !prefs.performance && android.os.Build.VERSION.SDK_INT>=31
                listOf(window.previous,window.current.ifBlank {"♪"},window.next).forEachIndexed {offset,line->
                    key(window.index+offset-1) {
                        val active=offset==1
                        val radius by animateFloatAsState(if(blurred && !active) 2.4f else 0f,tween(if(prefs.reduceMotion) 0 else 260),label="lyricBlur")
                        Text(line,style=if(active) {if(compact) TvType.Headline.copy(fontSize=28.sp,lineHeight=34.sp) else TvType.Display} else {if(compact) TvType.Title.copy(fontSize=18.sp,lineHeight=24.sp) else TvType.Title},
                            color=when(offset) {0->TvColors.TextFaint;1->TvColors.Text;else->TvColors.TextDim},
                            textAlign=TextAlign.Center,maxLines=if(compact) 1 else 2,overflow=TextOverflow.Ellipsis,
                            modifier=Modifier.blur(radius.dp,BlurredEdgeTreatment.Unbounded).testTag(if(active) "echo-lyric-current" else "echo-lyric-surrounding"))
                    }
                }
            }
        }
    }
}

}
