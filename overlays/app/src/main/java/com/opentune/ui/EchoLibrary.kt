package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.library.LibraryStore
import com.opentune.data.account.AccountStore
import com.opentune.data.library.LibraryCache
import com.opentune.data.library.PlaylistLinks
import com.opentune.data.MusicRepository
import com.opentune.data.releases.NewReleases
import com.opentune.ui.browse.SongActions
import com.opentune.ui.components.SongListItem
import com.opentune.ui.library.LibraryNav
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EchoLibraryScreen(contentPadding: PaddingValues, actions: SongActions, nav: LibraryNav) {
    val playlists by LibraryStore.playlists.collectAsState()
    val saved by LibraryStore.savedLists.collectAsState()
    val liked by LibraryStore.liked.collectAsState()
    val signedIn by AccountStore.signedIn.collectAsState()
    val cached by LibraryCache.playlists.collectAsState()
    val artists by NewReleases.followed.collectAsState()
    LaunchedEffect(signedIn) { if (signedIn) runCatching { MusicRepository.libraryPlaylists() } }
    val remote = remember(cached, playlists, saved, signedIn) {
        if (signedIn) PlaylistLinks.unlinked(cached, playlists).filter { it.browseId != null && it.browseId !in setOf("LM", "VLLM") && saved.none { s -> s.browseId == it.browseId } }
        else emptyList()
    }
    var tab by rememberSaveable { mutableStateOf("Playlists") }
    var add by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().background(Color.Black), contentPadding = echoPadding(contentPadding), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { EchoHeading("Your library", action = { EchoIconButton(AppIcons.Add, "Add playlist", { add = true }, glass = true) }) }
        item { EchoChips(listOf("Playlists", "Albums", "Artists", "Songs"), tab) { tab = it } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EchoPill("Liked songs", AppIcons.FavoriteBorder, modifier = Modifier.weight(1f), onClick = nav.liked)
            EchoPill("Downloads", AppIcons.Download, modifier = Modifier.weight(1f), onClick = nav.downloads)
        } }
        when (tab) {
            "Songs" -> {
                val all = (liked + playlists.flatMap { it.songs }).distinctBy { it.videoId }.map { it.toSong() }
                items(all, key = { it.videoId }) { song -> SongListItem(song, { actions.playSong(song, "Your library") },
                    isCurrent = song.videoId == actions.currentVideoId, isPlaying = actions.isPlaying,
                    onPlayNext = { actions.playNext(song) }, onAddToQueue = { actions.addToQueue(song) }) }
                if (all.isEmpty()) item { Text("Your saved songs will appear here.", color = Color.White.copy(alpha = .6f), fontSize = 14.sp) }
            }
            "Artists" -> {
                items(artists.chunked(2)) { pair -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    pair.forEach { artist -> EchoCard(artist.name, "Artist", artist.thumbnailUrl, Modifier.weight(1f)) { nav.browse(artist.browseId) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                } }
                if (artists.isEmpty()) item { Text("Follow an artist from their page to keep them here.", color = Color.White.copy(alpha = .6f), fontSize = 14.sp) }
            }
            "Albums" -> {
                val albums = saved.filter { it.browseId.startsWith("MPRE") || it.browseId.startsWith("OLAK") }
                items(albums.chunked(2)) { pair -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    pair.forEach { album -> EchoCard(album.title, album.subtitle, album.thumbnailUrl, Modifier.weight(1f)) { nav.browse(album.browseId) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                } }
                if (albums.isEmpty()) item { Text("Save an album from its page to keep it here.", color = Color.White.copy(alpha = .6f), fontSize = 14.sp) }
            }
            else -> {
                items(playlists.chunked(2)) { pair -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    pair.forEach { list -> EchoCard(list.name, "${list.songs.size} songs", list.coverUrl ?: list.songs.firstOrNull()?.thumbnailUrl, Modifier.weight(1f)) { nav.playlist(list.id) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                } }
                val lists = saved.filterNot { it.browseId.startsWith("MPRE") || it.browseId.startsWith("OLAK") }
                items(lists.chunked(2)) { pair -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    pair.forEach { list -> EchoCard(list.title, list.subtitle, list.thumbnailUrl, Modifier.weight(1f)) { nav.browse(list.browseId) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                } }
                items(remote.chunked(2)) { pair -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    pair.forEach { list -> EchoCard(list.title, list.subtitle, list.thumbnailUrl, Modifier.weight(1f)) { list.browseId?.let(nav.browse) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                } }
                if (playlists.isEmpty() && lists.isEmpty() && remote.isEmpty()) item { Column(Modifier.padding(vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Your music, close by.", fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    Text("Create a playlist or bring your favourites over.", fontSize = 14.sp, color = Color.White.copy(alpha = .6f))
                    EchoPill("Import from Spotify", AppIcons.CloudUpload, primary = true, onClick = nav.importPlaylist)
                } }
            }
        }
        item { EchoMenu("On this device", AppIcons.Folder, onClick = nav.local) }
        item { EchoMenu("Your listening", AppIcons.History, onClick = nav.history) }
    }
    if (add) ModalBottomSheet(onDismissRequest = { add = false }, containerColor = Color(0xFF151B1D), contentColor = Color.White) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).navigationBarsPadding().padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Add playlist", fontSize = 27.sp)
            EchoMenu("Create playlist", AppIcons.Add) { add = false; naming = true }
            EchoMenu("Import from Spotify", AppIcons.CloudUpload, "Exportify, CSV, or a playlist link") { add = false; nav.importPlaylist() }
            EchoMenu("Import a file", AppIcons.Description) { add = false; nav.importPlaylist() }
        }
    }
    if (naming) AlertDialog(onDismissRequest = { naming = false }, title = { Text("Create playlist") }, text = {
        OutlinedTextField(value = name, onValueChange = { name = it.take(160) }, label = { Text("Playlist name") }, singleLine = true)
    }, confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = {
        val id = LibraryStore.createPlaylist(name.trim()); naming = false; name = ""; nav.playlist(id)
    }) { Text("Create") } }, dismissButton = { TextButton(onClick = { naming = false }) { Text("Cancel") } })
}
