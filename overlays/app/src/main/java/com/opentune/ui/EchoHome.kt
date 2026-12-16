package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.MusicRepository
import com.opentune.data.account.AccountStore
import com.opentune.data.history.History
import com.opentune.data.model.*
import com.opentune.ui.browse.SongActions
import com.opentune.ui.components.Artwork
import com.opentune.ui.components.SongListItem
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text

/** ECHO's home owns its layout; its feed and playback remain the native ones. */
@Composable
fun EchoHomeScreen(contentPadding: PaddingValues, actions: SongActions, onItemClick: (ShelfItem) -> Unit,
    onOpenSettings: () -> Unit, onRecognize: (() -> Unit)? = null, covered: Boolean = false, onOpenSpeedDial: () -> Unit = {}) {
    val account by AccountStore.account.collectAsState()
    val records by History.records.collectAsState()
    val loader = rememberLoader("echo-home-v2") { MusicRepository.home() }
    val state by loader.state.collectAsState()
    val shelves = (state as? UiState.Success<List<HomeShelf>>)?.data.orEmpty()
    val recent = remember(records) { History.recents(records, 12) }
    val hero = shelves.flatMap { it.items }.firstOrNull { it.browseId != null }
        ?: shelves.flatMap { it.items }.firstOrNull()
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val greeting = when { hour < 5 -> "Late night"; hour < 12 -> "Good morning"; hour < 17 -> "Good afternoon"; else -> "Good evening" }
    LazyColumn(Modifier.fillMaxSize().background(Color.Black), contentPadding = echoPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(23.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("E C H O", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                EchoIconButton(AppIcons.PersonOutline, "Profile", onOpenSettings, glass = true)
            }
            Text("$greeting,\n${account?.name?.substringBefore(' ')?.takeIf { it.isNotBlank() } ?: "your space"}.",
                Modifier.padding(top = 13.dp), fontSize = 28.sp, lineHeight = 33.sp, fontWeight = FontWeight.Medium)
        }
        if (hero != null) item {
            val shape = RoundedCornerShape(topStart = 60.dp, topEnd = 25.dp, bottomEnd = 40.dp, bottomStart = 26.dp)
            Box(Modifier.fillMaxWidth().height(220.dp).clip(shape).clickable { onItemClick(hero) }) {
                Artwork(hero.thumbnailUrl, Modifier.fillMaxSize(), shape)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .82f)))))
                Row(Modifier.align(Alignment.BottomStart).padding(21.dp), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(hero.title, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 2)
                        Text(hero.subtitle.ifBlank { "A soundtrack for your space" }, fontSize = 12.sp, color = Color.White.copy(alpha = .7f), maxLines = 2)
                    }
                    EchoIconButton(AppIcons.PlayArrow, "Open ${hero.title}", { onItemClick(hero) }, glass = true)
                }
            }
        }
        when (val result = state) {
            is UiState.Loading -> item { Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(26.dp)) } }
            is UiState.Error -> item { Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
                Text("Couldn't load your recommendations", fontSize = 18.sp)
                Text(result.message, fontSize = 13.sp, color = Color.White.copy(alpha = .6f))
                EchoPill("Try again", AppIcons.Refresh, onClick = { loader.reload() })
            } }
            else -> Unit
        }
        if (recent.isNotEmpty()) {
            item { Text("Your rotation", fontSize = 19.sp, fontWeight = FontWeight.Medium) }
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                items(recent.take(8), key = { it.videoId }) { song ->
                    EchoCard(song.title, song.artist, song.thumbnailUrl, Modifier.width(112.dp)) { actions.playSong(song, "Your rotation") }
                }
            } }
            item { Text("Recently played", fontSize = 19.sp, fontWeight = FontWeight.Medium) }
            items(recent.take(5), key = { "recent:${it.videoId}" }) { song ->
                SongListItem(song, { actions.playSong(song, "Recently played") }, isCurrent = song.videoId == actions.currentVideoId,
                    isPlaying = actions.isPlaying, onPlayNext = { actions.playNext(song) }, onAddToQueue = { actions.addToQueue(song) })
            }
        }
        shelves.take(8).forEachIndexed { index, shelf ->
            item(key = "heading:$index") { Text(shelf.title, fontSize = 19.sp, fontWeight = FontWeight.Medium) }
            item(key = "shelf:$index") { LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(shelf.items.take(12)) { entry ->
                    EchoCard(entry.title, entry.subtitle, entry.thumbnailUrl, Modifier.width(145.dp)) { onItemClick(entry) }
                }
            } }
        }
        if (recent.isEmpty() && shelves.isEmpty() && state !is UiState.Loading) item {
            EchoMenu("Make this space yours", AppIcons.LibraryMusicOutline, "Search for a song or bring your playlists over", onOpenSettings)
        }
    }
}
