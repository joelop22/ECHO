package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.library.LibraryStore
import com.opentune.ui.components.Artwork
import com.opentune.ui.components.GlassPage
import com.opentune.ui.components.SongMenuSheet
import com.opentune.ui.components.glass
import com.opentune.ui.player.*
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text

/** ECHO's player face, driven by the existing playback, lyric, queue and timer state. */
@Composable
fun EchoPlayerLayout(state: PlayerUiState, position: () -> Long, buffered: () -> Long, actions: PlayerActions,
    seeks: () -> Long = { 0L }, onCovering: (Boolean) -> Unit = {},
    videoSurface: @Composable BoxScope.() -> Unit = {}, videoPage: VideoPage? = null, docked: Boolean = false,
    onVideoShown: (Boolean) -> Unit = {}, videoReady: () -> Boolean = { true }) {
    // Keep the native video and PiP implementation available when a music video is selected.
    if (state.videoMode) {
        PlayerLayout(state, position, buffered, actions, seeks, onCovering = onCovering, videoSurface = videoSurface,
            videoPage = videoPage, docked = docked, onVideoShown = onVideoShown, videoReady = videoReady)
        return
    }
    var pane by rememberSaveable { mutableStateOf("Cover") }
    var timer by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val liked by LibraryStore.liked.collectAsState()
    val isLiked = liked.any { it.videoId == state.song.videoId }
    val report by rememberUpdatedState(onCovering)
    DisposableEffect(Unit) { report(true); onDispose { report(false) } }
    LaunchedEffect(Unit) { onVideoShown(false) }
    var controlsHeightPx by remember { mutableIntStateOf(0) }
    val bottom = with(LocalDensity.current) { controlsHeightPx.toDp() }
    // A modal player owns empty-space touches too; opacity alone does not block hit testing.
    GlassPage(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures(onTap = {}) }, overlay = {
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { controlsHeightPx = it.height }.navigationBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(32.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                if (pane == "Cover") Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(state.song.title, fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.Medium, maxLines = 2)
                        Text(state.song.artist, color = Color.White.copy(alpha = .65f), fontSize = 14.sp, maxLines = 1)
                    }
                    EchoIconButton(if (isLiked) AppIcons.Favorite else AppIcons.FavoriteBorder, if (isLiked) "Unlike" else "Like", {
                        LibraryStore.setLiked(state.song, !isLiked)
                    })
                }
                SeekBar(position, buffered, state.durationMs, actions.seekTo, Modifier.fillMaxWidth(), wavy = false, playing = state.isPlaying)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    EchoIconButton(AppIcons.Shuffle, "Shuffle", actions.toggleShuffle)
                    EchoIconButton(AppIcons.SkipPrevious, "Previous track", actions.previous)
                    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        EchoIconButton(if (state.isPlaying) AppIcons.Pause else AppIcons.PlayArrow,
                            if (state.isPlaying) "Pause" else "Play", actions.togglePlay, Modifier.size(64.dp), glass = true)
                    }
                    EchoIconButton(AppIcons.SkipNext, "Next track", actions.next)
                    EchoIconButton(if (state.repeatMode == 1) AppIcons.RepeatOne else AppIcons.Repeat, "Repeat", actions.cycleRepeat)
                }
                if (state.isBuffering) Text(state.loadingMessage ?: "Loading audio…", fontSize = 12.sp, color = Color.White.copy(alpha = .65f))
            }
            Row(Modifier.fillMaxWidth().glass(androidx.compose.foundation.shape.CircleShape).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                EchoPill("Lyrics", AppIcons.Lyrics, primary = pane == "Lyrics", modifier = Modifier.weight(1f)) { pane = if (pane == "Lyrics") "Cover" else "Lyrics" }
                EchoIconButton(AppIcons.Devices, "Play on a device", actions.openDevices)
                EchoPill("Queue", AppIcons.QueueMusic, primary = pane == "Queue", modifier = Modifier.weight(1f)) { pane = if (pane == "Queue") "Cover" else "Queue" }
            }
        }
    }, content = {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(start = 22.dp, end = 22.dp, bottom = bottom), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                EchoIconButton(AppIcons.ExpandMore, "Close player", actions.collapse)
                EchoIconButton(AppIcons.BedtimeOutline, "Sleep timer", { timer = true })
                EchoIconButton(AppIcons.MoreVert, "Song options", { menu = true })
            }
            if (pane != "Cover") Row(verticalAlignment = Alignment.CenterVertically) {
                Artwork(state.song.thumbnailUrl, Modifier.size(48.dp), RoundedCornerShape(10.dp)); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(state.song.title, fontSize = 17.sp, maxLines = 1); Text(state.song.artist, fontSize = 12.sp, color = Color.White.copy(alpha = .65f)) }
            }
            when (pane) {
                "Queue" -> QueuePane(state.queue, state.currentIndex, state.upNext, state.isPlaying, state.shuffle,
                    actions.playIndex, actions.removeIndex, actions.moveIndex, Modifier.weight(1f), onClearUpNext = actions.clearUpNext)
                "Lyrics" -> LyricsView(state.lyrics, position, actions.seekTo, Modifier.weight(1f).fillMaxWidth(),
                    shareSong = state.song, playing = { state.isPlaying }, seeks = seeks)
                else -> BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EchoSwipeArtwork(state.song,
                        previous = state.queue.getOrNull(state.currentIndex - 1),
                        next = state.queue.getOrNull(state.upNext.firstOrNull() ?: (state.currentIndex + 1)),
                        hasNext = state.hasNext, onPrevious = actions.previous, onNext = actions.next,
                        reduceMotion = state.ui.reduceAnimation,
                        modifier = Modifier.size(minOf(maxWidth, maxHeight.coerceAtLeast(1.dp))))
                }
            }
        }
    })
    if (timer) EchoSleepTimer { timer = false }
    if (menu) SongMenuSheet(state.song, onDismiss = { menu = false })
}
