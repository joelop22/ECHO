package com.opentune.tv

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.MusicRepository
import com.opentune.data.model.ShelfItem
import com.opentune.data.library.LibraryStore
import com.opentune.data.library.SavedList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal val LocalEchoTvNav=staticCompositionLocalOf<TvNav?> {null}

/** Quiet surfaces, with the original glass options retained as restrained finishes. */
@Composable
internal fun Modifier.echoTvGlass(shape:Shape=TvShapes.Card):Modifier {
    val p by EchoTvPreferences.state.collectAsState()
    val colors=when(p.glass) {
        "Liquid"->listOf(Color(0xFF20272B),Color(0xFF141A1E),Color(0xFF1B2227))
        "Frosted"->listOf(Color(0xFF242A2F),Color(0xFF1A2024))
        else->listOf(Color(0xFF171D21),Color(0xFF13181C))
    }
    return clip(shape).background(Brush.linearGradient(colors),shape).border(.6.dp,Color.White.copy(alpha=.12f),shape)
}
@Composable
internal fun EchoTvBrand(modifier:Modifier=Modifier,showWordmark:Boolean=true) {
    Row(modifier,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        Canvas(Modifier.size(22.dp)) {val h=size.height/10;for(i in 0..2) drawRoundRect(Color.White,topLeft=Offset(0f,size.height*(.22f+i*.24f)),size=androidx.compose.ui.geometry.Size(size.width*if(i==1) .66f else 1f,h),cornerRadius=androidx.compose.ui.geometry.CornerRadius(h/2))}
        if(showWordmark) Text("E C H O",fontSize=13.sp,color=TvColors.Text,maxLines=1)
    }
}
@Composable
internal fun EchoTvPanel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit) {
    Column(modifier.echoTvGlass(RoundedCornerShape(12.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
}
@Composable
internal fun EchoTvHero(item:ShelfItem?,onOpen:()->Unit) {
    val nav=LocalEchoTvNav.current
    val profile by com.opentune.data.profile.EchoProfiles.state.collectAsState()
    val liked by LibraryStore.liked.collectAsState()
    val lists by LibraryStore.playlists.collectAsState()
    val history by com.opentune.data.history.History.records.collectAsState()
    val spotifyMixes by com.opentune.data.spotify.SpotifySync.mixes.collectAsState()
    val spotifyConnected by com.opentune.data.spotify.SpotifyConnection.connected.collectAsState()
    var clock by remember {mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(Unit){while(true){clock=System.currentTimeMillis();kotlinx.coroutines.delay(15_000)}}
    val period=com.opentune.data.daymix.DaymixEngine.period(clock)
    var source by remember(profile.key,period.stamp){mutableStateOf(emptyList<com.opentune.data.model.Song>())}
    var loading by remember {mutableStateOf(false)}
    var failed by remember {mutableStateOf(false)}
    LaunchedEffect(item?.browseId,profile.key,period.stamp) {
        source=emptyList();failed=false
        item?.browseId?.let {id->
            loading=true
            try { source=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){MusicRepository.collection(id).songs.take(100)} }
            catch(e:CancellationException){throw e}catch(_:Exception){failed=true}finally{loading=false}
        }
    }
    val preferred=remember(spotifyMixes,spotifyConnected,period.stamp){
        if(spotifyConnected)spotifyMixes.firstOrNull{Regex("daily\\s+mix",RegexOption.IGNORE_CASE).containsMatchIn(it.name)} else null
    }
    val mix=remember(profile.key,period.stamp,liked,lists,history,source,item?.title,preferred){com.opentune.data.daymix.NativeDaymix.build(liked,lists,history,preferred?.songs?.map{it.toSong()} ?: source,profile.key,clock,preferred?.name ?: item?.title.orEmpty())}
    val refreshAt=remember(period.stamp){java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(period.nextAt))}
    Row(Modifier.safeSides().fillMaxWidth().heightIn(min=205.dp).testTag("echo-tv-feature"),horizontalArrangement=Arrangement.spacedBy(24.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("YOUR ${period.label.uppercase()} MIX",fontSize=10.sp,letterSpacing=2.sp,color=TvColors.TextDim)
            Text(mix.mix.title,style=TvType.Display,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text(mix.mix.subtitle+" · Refreshes $refreshAt",fontSize=15.sp,color=TvColors.TextDim,maxLines=2,overflow=TextOverflow.Ellipsis)
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                TvPillButton(if(mix.songs.isNotEmpty()) "Play mix" else if(loading) "Loading…" else "Find your music",{
                    if(mix.songs.isNotEmpty()&&nav!=null)nav.playList(mix.songs,0,mix.mix.title)else onOpen()
                },primary=true,icon=Icons.Rounded.PlayArrow,entryFocus=true,focusKey="echo:featured")
                if(mix.songs.isNotEmpty()) TvPillButton("Save mix",{LibraryStore.addAllToPlaylist(LibraryStore.createPlaylist(mix.mix.title),mix.songs)})
            }
            if(failed&&mix.songs.isEmpty())Text("Could not load this source. Your library is still available.",fontSize=12.sp,color=TvColors.TextDim)
        }
        TvSurface({if(mix.songs.isNotEmpty()&&nav!=null)nav.playList(mix.songs,0,mix.mix.title)else onOpen()},Modifier.weight(1.15f).height(190.dp),container=Color.Transparent,shape=TvShapes.Card,focusKey="echo:hero-art") {_ ->Cover(mix.songs.firstOrNull()?.thumbnailUrl ?: item?.thumbnailUrl,Modifier.matchParentSize(),TvShapes.Card,px=TvArt.Large)}
    }
}
@Composable
internal fun EchoTvMiniPlayer(nav:TvNav) {
    val song by nav.player.currentSong.collectAsState();val playing by nav.player.isPlaying.collectAsState()
    val current=song ?: return
    Column(Modifier.fillMaxWidth().padding(start=TvSafe.Horizontal,end=TvSafe.Horizontal,bottom=12.dp).testTag("echo-tv-mini-player")) {
        androidx.compose.material3.HorizontalDivider(color=Color.White.copy(alpha=.16f))
        Row(Modifier.fillMaxWidth().height(43.dp).padding(top=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            TvSurface({nav.open(Dest.NowPlaying)},Modifier.weight(1f).height(36.dp),shape=TvShapes.Small,container=Color.Transparent,focusKey="echo:mini") {_ ->
                Row(Modifier.fillMaxSize().padding(3.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Cover(current.thumbnailUrl,Modifier.size(31.dp),TvShapes.Small,px=TvArt.Small)
                    Text(current.title,modifier=Modifier.weight(.55f,fill=false),fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text("/ ${current.artist}",modifier=Modifier.weight(.45f,fill=false),fontSize=12.sp,color=TvColors.TextDim,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
            TvIconButton(Icons.Rounded.SkipPrevious,"Previous track",nav.player::skipPrevious,size=30.dp)
            TvIconButton(if(playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,if(playing) "Pause" else "Play",nav.player::togglePlayPause,size=32.dp)
            TvIconButton(Icons.Rounded.SkipNext,"Next track",nav.player::skipNext,size=30.dp)
        }
    }
}
@Composable
internal fun EchoTvCoverCard(title:String,subtitle:String?,imageUrl:String?,onClick:()->Unit,modifier:Modifier,kind:TvCardKind,focusKey:String?,entryFocus:Boolean,onLongClick:(()->Unit)?,onFocused:()->Unit) {
    val focus=rememberTvFocus(focusKey,entryFocus)
    Column(modifier.width(kind.width).tvFocusTarget(focus,onClick,onLongClick,onFocused=onFocused)) {
        Box(Modifier.size(kind.width,kind.coverHeight).tvFocusRing(focus.focused,kind.shape).clip(kind.shape)) {Cover(imageUrl,Modifier.matchParentSize(),kind.shape)}
        Spacer(Modifier.height(8.dp))
        Text(title,fontSize=16.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        if(!subtitle.isNullOrBlank()) Text(subtitle,fontSize=12.sp,color=TvColors.TextDim,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
private object EchoTvLaunch { var played=false }

/** Brief, non-blocking ECHO opening reveal. */
@Composable
internal fun EchoTvOpening() {
    val prefs by EchoTvPreferences.state.collectAsState()
    var visible by remember { mutableStateOf(!EchoTvLaunch.played) }
    val alpha=remember { Animatable(1f) }
    LaunchedEffect(Unit) { EchoTvLaunch.played=true;alpha.animateTo(0f,tween(if(prefs.reduceMotion) 0 else 180));visible=false }
    if(visible) Box(Modifier.fillMaxSize().graphicsLayer { this.alpha=alpha.value }.background(Color.Black),contentAlignment=Alignment.Center) {
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(18.dp)) { EchoTvBrand();Text("Your sound. Your space.",style=TvType.Meta,color=TvColors.TextDim) }
    }
}

/** A section changes inside one navigation destination; give its new controls remote focus. */
@Composable
internal fun EchoTvSceneFocus(scene:String,initial:Boolean=false) {
    val memory=LocalPageMemory.current
    val seen=remember {booleanArrayOf(false)}
    LaunchedEffect(scene) {
        // Initial mount belongs to the shell: it may be restoring a card after Back.
        if(seen[0] || initial) memory?.let {it.focusKey=null;it.wantsFocus=true;it.arrivals++}
        seen[0]=true
    }
}
