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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.account.AccountStore
import com.opentune.data.model.ShelfItem
import kotlinx.coroutines.delay

internal val LocalEchoTvNav = staticCompositionLocalOf<TvNav?> { null }

/** A still glass material: silver rim, deep film and curved highlights; no animated wallpaper. */
@Composable
internal fun Modifier.echoTvGlass(shape: Shape = TvShapes.Card): Modifier {
    val appearance by EchoTvPreferences.state.collectAsState()
    val film = when (appearance.glass) {
        "Minimal" -> listOf(Color(0xFF191B1D), Color(0xFF111315))
        "Frosted" -> listOf(Color(0xFF343B3D), Color(0xFF202629), Color(0xFF282F31))
        else -> listOf(Color(0xFF41494C), Color(0xFF171D20), Color(0xFF0E1316), Color(0xFF303D40))
    }
    return clip(shape).background(Brush.linearGradient(film), shape)
        .background(Brush.radialGradient(listOf(Color.White.copy(alpha=if(appearance.glass=="Minimal") .025f else .14f), Color.Transparent), center=Offset(30f,0f), radius=540f), shape)
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha=.58f),Color.White.copy(alpha=.06f),Color.White.copy(alpha=.14f),Color.White.copy(alpha=.38f))), shape)
}

@Composable
internal fun EchoTvBrand(modifier: Modifier = Modifier, showWordmark: Boolean = true) {
    Row(modifier, verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        Canvas(Modifier.size(24.dp)) {
            val h=size.height/9
            for(i in 0..2) drawRoundRect(Color(0xFFF2F5F5), topLeft=Offset(0f,size.height*(.22f+i*.24f)), size=androidx.compose.ui.geometry.Size(size.width*if(i==1) .66f else 1f,h),cornerRadius=androidx.compose.ui.geometry.CornerRadius(h/2))
        }
        if(showWordmark) Text("E C H O",fontSize=15.sp,color=TvColors.Text)
    }
}

@Composable
internal fun EchoTvPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.echoTvGlass(RoundedCornerShape(22.dp)).padding(18.dp), verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
}

@Composable
internal fun EchoTvHero(item: ShelfItem?, onOpen: () -> Unit) {
    val nav=LocalEchoTvNav.current
    val account by AccountStore.account.collectAsState()
    val hour=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val greeting=when { hour<12 -> "Good morning";hour<17 -> "Good afternoon";else -> "Good evening" }
    Column(Modifier.safeSides(),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Text("$greeting, ${account?.name?.substringBefore(' ')?.takeIf { it.isNotBlank() } ?: "your space"}.",style=TvType.Headline)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(20.dp)) {
            val shape=RoundedCornerShape(topStart=48.dp,topEnd=20.dp,bottomEnd=32.dp,bottomStart=20.dp)
            Box(Modifier.weight(1f).height(174.dp).clip(shape).echoTvGlass(shape).testTag("echo-tv-feature")) {
                if(item?.thumbnailUrl!=null) Cover(item.thumbnailUrl,Modifier.matchParentSize(),shape,px=TvArt.Large)
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(alpha=.9f)))))
                Column(Modifier.align(Alignment.BottomStart).padding(22.dp).fillMaxWidth(.78f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text(if(item==null) "YOUR SOUND. YOUR SPACE." else "MADE FOR YOUR MOMENT",fontSize=10.sp,letterSpacing=2.sp,color=TvColors.TextDim)
                    Text(item?.title ?: "Welcome to ECHO",style=TvType.Title,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text(item?.subtitle?.ifBlank { null } ?: "Make room for the music you love.",fontSize=14.sp,maxLines=1,color=TvColors.TextDim,overflow=TextOverflow.Ellipsis)
                }
                TvPillButton(if(item==null) "Get started" else "Open featured",onOpen,Modifier.align(Alignment.TopEnd).padding(12.dp).height(36.dp),primary=true,icon=Icons.Rounded.PlayArrow,entryFocus=true,focusKey="echo:featured")
            }
            EchoTvPanel(Modifier.width(176.dp).height(174.dp)) {
                Text("NOW PLAYING",fontSize=10.sp,letterSpacing=1.6.sp,color=TvColors.TextDim)
                val song=nav?.player?.currentSong?.collectAsState()?.value
                if(song!=null) {
                    Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                        Cover(song.thumbnailUrl,Modifier.size(54.dp),TvShapes.Small)
                        Column(Modifier.weight(1f)) { Text(song.title,fontSize=16.sp,maxLines=2,overflow=TextOverflow.Ellipsis);Text(song.artist,fontSize=12.sp,color=TvColors.TextDim,maxLines=1) }
                    }
                    TvPillButton("Open player",{nav?.open(Dest.NowPlaying)},Modifier.height(36.dp),icon=Icons.Rounded.PlayArrow)
                } else {
                    Text("A little space.\nA bigger sound.",style=TvType.ItemTitle)
                    Text("Choose a song to start listening.",fontSize=13.sp,color=TvColors.TextDim)
                }
            }
        }
    }
}

@Composable
internal fun EchoTvMiniPlayer(nav: TvNav) {
    val song by nav.player.currentSong.collectAsState()
    val playing by nav.player.isPlaying.collectAsState()
    val current=song ?: return
    Row(Modifier.fillMaxWidth().padding(start=TvSafe.Horizontal,end=TvSafe.Horizontal,top=10.dp,bottom=TvSafe.Vertical).echoTvGlass(TvShapes.Pill).padding(horizontal=14.dp,vertical=7.dp).testTag("echo-tv-mini-player"),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        TvSurface(onClick={nav.open(Dest.NowPlaying)},modifier=Modifier.weight(.85f),shape=TvShapes.Pill,container=Color.Transparent,focusKey="echo:mini") { _ ->
            Row(Modifier.padding(3.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Cover(current.thumbnailUrl,Modifier.size(40.dp),TvShapes.Small,px=TvArt.Small)
                Column(Modifier.weight(1f)) { Text(current.title,fontSize=15.sp,maxLines=1,overflow=TextOverflow.Ellipsis);Text(current.artist,fontSize=12.sp,color=TvColors.TextDim,maxLines=1,overflow=TextOverflow.Ellipsis) }
            }
        }
        val position by nav.player.position.collectAsState()
        val duration by nav.player.durationMs.collectAsState()
        Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(clock(position),fontSize=11.sp,color=TvColors.TextDim)
            Canvas(Modifier.weight(1f).height(18.dp)) {
                val y=size.height/2;val progress=if(duration>0) (position.toFloat()/duration).coerceIn(0f,1f) else 0f
                drawLine(Color.White.copy(alpha=.2f),Offset(0f,y),Offset(size.width,y),3.dp.toPx(),androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(Color.White,Offset(0f,y),Offset(size.width*progress,y),3.dp.toPx(),androidx.compose.ui.graphics.StrokeCap.Round)
                drawCircle(Color.White,3.dp.toPx(),Offset(size.width*progress,y))
            }
            Text(clock(duration),fontSize=11.sp,color=TvColors.TextDim)
        }
        TvIconButton(Icons.Rounded.SkipPrevious,"Previous track",nav.player::skipPrevious,size=36.dp)
        TvIconButton(if(playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,if(playing) "Pause" else "Play",nav.player::togglePlayPause,primary=true,size=42.dp)
        TvIconButton(Icons.Rounded.SkipNext,"Next track",nav.player::skipNext,size=36.dp)
    }
}

@Composable
internal fun EchoTvCoverCard(title:String,subtitle:String?,imageUrl:String?,onClick:()->Unit,modifier:Modifier,kind:TvCardKind,focusKey:String?,entryFocus:Boolean,onLongClick:(()->Unit)?,onFocused:()->Unit) {
    val focus=rememberTvFocus(focusKey,entryFocus)
    val round=kind==TvCardKind.Round
    Column(modifier.width(kind.width).tvFocusTarget(focus,onClick,onLongClick,onFocused=onFocused)) {
        Box(Modifier.size(kind.width,kind.coverHeight).tvFocusRing(focus.focused,kind.shape).clip(kind.shape).echoTvGlass(kind.shape)) {
            Cover(imageUrl,Modifier.matchParentSize(),kind.shape)
            if(!round) {
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(alpha=.9f)))))
                Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                    Text(title,fontSize=15.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                    if(!subtitle.isNullOrBlank()) Text(subtitle,fontSize=11.sp,color=TvColors.TextDim,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
        }
        if(round) { Spacer(Modifier.height(10.dp));Text(title,fontSize=16.sp,maxLines=1,overflow=TextOverflow.Ellipsis) }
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
