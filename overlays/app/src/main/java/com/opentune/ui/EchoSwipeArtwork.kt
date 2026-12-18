package com.opentune.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.opentune.data.model.Song
import com.opentune.ui.components.Artwork
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/** The cover owns its gesture; queue mutations remain the playback service's job. */
@Composable
internal fun EchoSwipeArtwork(song:Song, previous:Song?, next:Song?, hasNext:Boolean,
    onPrevious:()->Unit,onNext:()->Unit,reduceMotion:Boolean,modifier:Modifier=Modifier) {
    val scope=rememberCoroutineScope()
    var offset by remember { mutableFloatStateOf(0f) }
    var moving by remember { mutableStateOf(false) }
    val currentId by rememberUpdatedState(song.videoId)
    val previousAction by rememberUpdatedState(onPrevious)
    val nextAction by rememberUpdatedState(onNext)
    val canNext by rememberUpdatedState(hasNext)
    val canPrevious by rememberUpdatedState(previous!=null)
    LaunchedEffect(song.videoId) {offset=0f}
    BoxWithConstraints(modifier.clipToBounds().testTag("echo-player-artwork")) {
        val width=constraints.maxWidth.toFloat().coerceAtLeast(1f)
        fun settle(cancelled:Boolean=false) {
            if(moving) return
            val direction=when { !cancelled && offset < -width*.22f && canNext -> -1; !cancelled && offset > width*.22f && canPrevious -> 1;else -> 0 }
            val startId=currentId
            moving=true
            scope.launch {
                try {
                    val value=Animatable(offset)
                    value.animateTo(if(direction==0) 0f else direction*(width+24f),tween(if(reduceMotion) 0 else 180)) {offset=this.value}
                    if(direction!=0) {
                        if(direction<0) nextAction() else previousAction()
                        // The adjacent card is already centered while the service acknowledges the skip.
                        val changed=withTimeoutOrNull(1_500) {snapshotFlow {currentId}.first {it!=startId}}
                        if(changed==null && !reduceMotion) {
                            val back=Animatable(offset);back.animateTo(0f,tween(150)) {offset=this.value}
                        }
                    }
                } finally {offset=0f;moving=false}
            }
        }
        Box(Modifier.fillMaxSize().pointerInput(width,reduceMotion) {
            detectHorizontalDragGestures(
                onDragEnd={settle()},onDragCancel={settle(true)},
                onHorizontalDrag={change,delta->
                    change.consume()
                    if(!moving) offset=(offset+delta).coerceIn(-width,width)
                })
        }.semantics {
            customActions=buildList {
                if(canNext) add(CustomAccessibilityAction("Next track") {nextAction();true})
                if(canPrevious) add(CustomAccessibilityAction("Previous track") {previousAction();true})
            }
        }) {
            fun layer(x:Float)=Modifier.fillMaxSize().graphicsLayer {
                translationX=x
                val distance=(abs(x)/width).coerceIn(0f,1f)
                scaleX=1f-distance*.07f;scaleY=scaleX
                rotationZ=if(reduceMotion) 0f else (x/width)*4f
            }
            if(offset<0f && next!=null) Artwork(next.thumbnailUrl,layer(offset+width+24f),RoundedCornerShape(25.dp))
            if(offset>0f && previous!=null) Artwork(previous.thumbnailUrl,layer(offset-width-24f),RoundedCornerShape(25.dp))
            Artwork(song.thumbnailUrl,layer(offset),RoundedCornerShape(25.dp))
        }
    }
}
