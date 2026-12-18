package com.opentune.tv

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.model.ShelfItem
import kotlinx.coroutines.delay

internal fun Modifier.echoTvGlass(shape: Shape = TvShapes.Card): Modifier =
    background(Brush.linearGradient(listOf(Color(0xFF303839), Color(0xFF131819), Color(0xFF202729))), shape)
        .border(1.dp, Color.White.copy(alpha = .18f), shape)

@Composable
internal fun EchoTvBrand(modifier: Modifier = Modifier, showWordmark: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Canvas(Modifier.size(26.dp)) {
            val h = size.height / 9
            for (i in 0..2) drawRoundRect(Color(0xFFF2F5F5), topLeft = androidx.compose.ui.geometry.Offset(0f, size.height * (.22f + i * .24f)), size = androidx.compose.ui.geometry.Size(size.width * if(i == 1) .66f else 1f, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(h / 2))
        }
        if (showWordmark) Text("E C H O", fontSize = 16.sp, color = TvColors.Text)
    }
}

@Composable
internal fun EchoTvHero(item: ShelfItem?, onOpen: () -> Unit) {
    Row(Modifier.safeSides().fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(158.dp).clip(RoundedCornerShape(topStart = 56.dp, topEnd = 18.dp, bottomEnd = 32.dp, bottomStart = 20.dp)).echoTvGlass()) {
            if (item?.thumbnailUrl != null) {
                Cover(item.thumbnailUrl, Modifier.matchParentSize(), px = TvArt.Large)
                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha=.83f), Color.Black.copy(alpha=.18f)))))
            }
            Column(Modifier.padding(horizontal = 25.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("YOUR SOUND. YOUR SPACE.", fontSize = 12.sp, color = TvColors.TextDim, letterSpacing = 2.sp)
                Text(item?.title?.let { "Featured · $it" } ?: "Welcome to ECHO", style = TvType.Headline, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item?.subtitle?.takeIf { it.isNotBlank() } ?: "Make room for the music you love.", style = TvType.Meta, maxLines = 1, color = TvColors.TextDim, overflow = TextOverflow.Ellipsis)
                TvPillButton(if(item != null) "Open featured" else "Get started", onOpen, primary = true, entryFocus = true, focusKey = "echo:featured", modifier = Modifier.height(40.dp))
            }
        }
        Column(Modifier.width(156.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("LISTEN YOUR WAY", fontSize = 12.sp, color = TvColors.TextFaint, letterSpacing = 1.sp)
            Text("A little space.\nA bigger sound.", style = TvType.ItemTitle)
            Text("Use the arrows to explore.\nPress OK to listen.", style = TvType.Meta, color = TvColors.TextDim)
        }
    }
}

@Composable
internal fun EchoTvMiniPlayer(nav: TvNav) {
    val song by nav.player.currentSong.collectAsState()
    val playing by nav.player.isPlaying.collectAsState()
    val current = song ?: return
    Row(Modifier.fillMaxWidth().padding(start=TvSafe.Horizontal, end=TvSafe.Horizontal, top=8.dp, bottom=TvSafe.Vertical).echoTvGlass(TvShapes.Pill).padding(horizontal=12.dp, vertical=7.dp), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        TvSurface(onClick={nav.open(Dest.NowPlaying)}, modifier=Modifier.weight(1f), shape=TvShapes.Pill, container=Color.Transparent, focusKey="echo:mini") { _ ->
            Row(Modifier.padding(4.dp), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Cover(current.thumbnailUrl, Modifier.size(40.dp), TvShapes.Small, px=TvArt.Small)
                Column { Text(current.title, style=TvType.Meta, maxLines=1, overflow=TextOverflow.Ellipsis); Text(current.artist, fontSize=14.sp, color=TvColors.TextDim, maxLines=1) }
            }
        }
        TvIconButton(if(playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if(playing) "Pause" else "Play", nav.player::togglePlayPause, primary=true, size=44.dp)
        TvIconButton(Icons.Rounded.SkipNext, "Next track", nav.player::skipNext, size=44.dp)
    }
}

/** Non-focusable, brief opening; remote input remains with the real screen. */
@Composable
internal fun EchoTvOpening() {
    var visible by remember { mutableStateOf(true) }
    val alpha=remember { Animatable(1f) }
    LaunchedEffect(Unit) { delay(350); alpha.animateTo(0f,tween(400)); visible=false }
    if(visible) Box(Modifier.fillMaxSize().graphicsLayer { this.alpha=alpha.value }.background(Color.Black), contentAlignment=Alignment.Center) {
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(18.dp)) {
            EchoTvBrand(); Text("Your sound. Your space.",style=TvType.Meta,color=TvColors.TextDim)
        }
    }
}
