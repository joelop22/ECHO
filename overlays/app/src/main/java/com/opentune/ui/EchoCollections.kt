package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.Collection
import com.opentune.data.MusicRepository
import com.opentune.data.download.Downloads
import com.opentune.data.download.DownloadState
import com.opentune.data.library.LibraryStore
import com.opentune.data.library.SavedList
import com.opentune.data.model.ArtistPage
import com.opentune.data.model.Song
import com.opentune.data.releases.NewReleases
import com.opentune.ui.browse.SongActions
import com.opentune.ui.components.Artwork
import com.opentune.ui.components.SongMenuSheet
import com.opentune.ui.components.glass
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text
import kotlinx.coroutines.CancellationException

@Composable
internal fun EchoTrack(song: Song, onPlay: () -> Unit, playing: Boolean = false,
    onRemove: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    var options by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).clickable(onClick = onPlay), verticalAlignment = Alignment.CenterVertically) {
        Artwork(song.thumbnailUrl, Modifier.size(46.dp), RoundedCornerShape(10.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, fontSize = 15.sp, color = if (playing) Color(0xFFC9E8E5) else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, fontSize = 12.sp, color = Color.White.copy(alpha = .6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
        EchoIconButton(AppIcons.MoreVert, "Options for ${song.title}", { options = true })
    }
    if (options) SongMenuSheet(song, onDismiss = { options = false }, top = if (onRemove == null) null else { close ->
        com.opentune.ui.components.SheetButton("Remove from playlist", onClick = { onRemove(); close() })
    })
}

/** One ECHO collection face for liked songs, local playlists, albums and remote playlists. */
@Composable
fun EchoCollectionScreen(id: String, kind: String, padding: PaddingValues, actions: SongActions, onSearch: () -> Unit = {}, onBack: () -> Unit) {
    val context = LocalContext.current
    val liked by LibraryStore.liked.collectAsState()
    val playlists by LibraryStore.playlists.collectAsState()
    val saved by LibraryStore.savedLists.collectAsState()
    val local = playlists.firstOrNull { it.id == id }
    val signedIn by com.opentune.data.account.AccountStore.signedIn.collectAsState()
    LaunchedEffect(id, signedIn, local?.remoteId) {
        if (signedIn && local?.remoteId != null) com.opentune.data.library.PlaylistSync.refresh(id)
    }
    var collection by remember(id) { mutableStateOf<Collection?>(null) }
    var failure by remember(id) { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var rename by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    val title = if (kind == "liked") "Liked songs" else local?.name ?: collection?.title ?: "Your music"
    val songs = when {
        kind == "liked" -> liked.map { it.toSong() }
        kind == "local" -> local?.songs.orEmpty().map { it.toSong() }
        else -> collection?.songs.orEmpty()
    }
    val cover = local?.coverUrl ?: collection?.thumbnailUrl ?: songs.firstOrNull()?.thumbnailUrl
    LaunchedEffect(id, kind, attempt) {
        if (kind == "remote") try {
            failure = null
            collection = MusicRepository.collection(id) { collection = it }
        } catch (cancel: CancellationException) { throw cancel }
        catch (error: Exception) { failure = error.message ?: "Couldn't load this collection." }
    }
    EchoPage("", padding, onBack) {
        if (kind != "liked") item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Artwork(cover, Modifier.fillMaxWidth(.76f).aspectRatio(1f), RoundedCornerShape(25.dp))
            }
        } else item {
            Box(Modifier.size(72.dp).glass(CircleShape), contentAlignment = Alignment.Center) { EchoIcon(AppIcons.FavoriteBorder, null, Modifier.size(34.dp)) }
        }
        item { Text(title, fontSize = 28.sp) }
        item { Text(listOfNotNull(collection?.subtitle?.takeIf { it.isNotBlank() }, "${songs.size} songs").joinToString(" · "),
            fontSize = 13.sp, color = Color.White.copy(alpha = .65f)) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            EchoPill("Play", AppIcons.PlayArrow, true, Modifier.weight(1f), songs.isNotEmpty()) { actions.playAll(songs, 0, false, title) }
            EchoPill("Shuffle", AppIcons.Shuffle, modifier = Modifier.weight(1f), enabled = songs.isNotEmpty()) { actions.playAll(songs, 0, true, title) }
            EchoIconButton(AppIcons.Download, "Download collection", { songs.forEach { Downloads.enqueue(context, it) } }, glass = true)
        } }
        if (kind == "remote" && collection != null) item {
            val isSaved = saved.any { it.browseId == id }
            EchoPill(if (isSaved) "Saved to your library" else "Save to library", if (isSaved) AppIcons.Check else AppIcons.PlaylistAdd) {
                LibraryStore.setSaved(SavedList(id, title, collection!!.subtitle, cover), !isSaved)
            }
        }
        if (kind == "local") item { EchoPill("Add songs", AppIcons.Add, modifier = Modifier.fillMaxWidth(), onClick = onSearch) }
        if (kind == "local") item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EchoPill("Rename", AppIcons.Edit) { rename = true }
            EchoPill("Delete", AppIcons.Delete) { delete = true }
        } }
        if (failure != null) item { Text(failure!!, fontSize = 14.sp); EchoPill("Try again", AppIcons.Refresh) { attempt++ } }
        if (kind == "remote" && collection == null && failure == null) item { CircularProgressIndicator(Modifier.size(28.dp), color = Color.White) }
        items(songs.indices.toList(), key = { "${songs[it].videoId}:$it" }) { index ->
            val song = songs[index]
            EchoTrack(song, { actions.playAll(songs, index, false, title) }, song.videoId == actions.currentVideoId,
                onRemove = if (kind == "local") ({ LibraryStore.removeFromPlaylist(id, index) }) else null) {
                if (kind == "liked") EchoIconButton(AppIcons.Favorite, "Unlike ${song.title}", { LibraryStore.setLiked(song, false) })
            }
        }
        if (songs.isEmpty() && kind != "remote") item { Text("Songs you save will appear here.", fontSize = 14.sp, color = Color.White.copy(alpha = .6f)) }
    }
    if (rename && local != null) {
        var draft by remember { mutableStateOf(local.name) }
        AlertDialog(onDismissRequest = { rename = false }, title = { Text("Rename playlist") },
            text = { OutlinedTextField(draft, { draft = it }, singleLine = true) },
            confirmButton = { TextButton({ if (draft.isNotBlank()) { LibraryStore.renamePlaylist(id, draft.trim()); rename = false } }) { Text("Save") } },
            dismissButton = { TextButton({ rename = false }) { Text("Cancel") } })
    }
    if (delete) AlertDialog(onDismissRequest = { delete = false }, title = { Text("Delete $title?") },
        text = { Text("This removes the playlist from your library.") },
        confirmButton = { TextButton({ LibraryStore.deletePlaylist(id); delete = false; onBack() }) { Text("Delete") } },
        dismissButton = { TextButton({ delete = false }) { Text("Cancel") } })
}

@Composable
fun EchoArtistScreen(id: String, padding: PaddingValues, actions: SongActions, onBack: () -> Unit, onBrowse: (String) -> Unit) {
    val context = LocalContext.current
    var artist by remember(id) { mutableStateOf<ArtistPage?>(null) }
    var failure by remember(id) { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val followed by NewReleases.followed.collectAsState()
    val following = followed.any { it.browseId == id }
    LaunchedEffect(id, attempt) { try { failure = null; artist = MusicRepository.artist(id) }
        catch (cancel: CancellationException) { throw cancel }
        catch (error: Exception) { failure = error.message ?: "Couldn't load this artist." } }
    EchoPage("", padding, onBack) {
        item { Artwork(artist?.thumbnailUrl, Modifier.fillMaxWidth().aspectRatio(1.22f), RoundedCornerShape(25.dp)) }
        item { Text(artist?.name ?: "Artist", fontSize = 28.sp) }
        item { Text(artist?.monthlyListenerCount ?: "Artist", fontSize = 13.sp, color = Color.White.copy(alpha = .65f)) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EchoPill(if (following) "Following" else "Follow", modifier = Modifier.weight(1f), enabled = artist != null) {
                if (following) NewReleases.unfollow(context, id) else artist?.let { NewReleases.follow(context, id, it) }
            }
            EchoPill("Play", AppIcons.PlayArrow, true, Modifier.weight(1f), !artist?.songs.isNullOrEmpty()) { artist?.let { actions.playAll(it.songs, 0, false, it.name) } }
        } }
        if (failure != null) item { Text(failure!!); EchoPill("Try again", AppIcons.Refresh) { attempt++ } }
        if (artist == null && failure == null) item { CircularProgressIndicator(Modifier.size(28.dp), color = Color.White) }
        if (!artist?.songs.isNullOrEmpty()) item { Text("Popular songs", fontSize = 19.sp) }
        items(artist?.songs.orEmpty().take(8)) { song -> EchoTrack(song, { artist?.let { actions.playAll(it.songs, it.songs.indexOf(song), false, it.name) } }, song.videoId == actions.currentVideoId) }
        artist?.sections.orEmpty().forEach { section ->
            item { Text(section.title, fontSize = 19.sp) }
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(section.items) { item -> EchoCard(item.title, item.subtitle, item.thumbnailUrl, Modifier.width(138.dp)) {
                    item.browseId?.let(onBrowse) ?: item.videoId?.let { actions.playSong(Song(it, item.title, item.subtitle, item.thumbnailUrl), artist?.name) }
                } }
            } }
        }
        artist?.description?.takeIf { it.isNotBlank() }?.let { bio -> item { Text(bio, fontSize = 13.sp, color = Color.White.copy(alpha = .6f)) } }
    }
}

@Composable
fun EchoDownloadsScreen(padding: PaddingValues, actions: SongActions, onBack: () -> Unit) {
    val entries by Downloads.entries.collectAsState()
    val playlists by LibraryStore.playlists.collectAsState()
    var tab by rememberSaveable { mutableStateOf("Songs") }
    val list = entries.values.sortedByDescending { it.addedAt }
    val songs = list.filter { it.state == DownloadState.DONE }.map { it.song.toSong() }
    val bytes = list.sumOf { it.bytes }
    EchoPage("Downloads", padding, onBack) {
        item { EchoGroup { EchoLine(android.text.format.Formatter.formatShortFileSize(LocalContext.current, bytes) + " used", AppIcons.Download, "${songs.size} songs ready offline") } }
        item { EchoChips(listOf("Songs", "Albums", "Playlists"), tab) { tab = it } }
        if (tab == "Songs") {
            items(list, key = { it.song.videoId }) { entry -> Column {
                EchoTrack(entry.song.toSong(), { if (entry.state == DownloadState.DONE) actions.playAll(songs, songs.indexOfFirst { it.videoId == entry.song.videoId }.coerceAtLeast(0), false, "Downloads") }) {
                    when (entry.state) {
                        DownloadState.DONE -> EchoIcon(AppIcons.CheckCircleOutline, "Downloaded")
                        DownloadState.DOWNLOADING -> Text("${(entry.progress * 100).toInt()}%", fontSize = 12.sp)
                        DownloadState.QUEUED -> EchoIcon(AppIcons.Schedule, "Queued")
                        DownloadState.FAILED -> EchoIcon(AppIcons.ErrorOutline, entry.error ?: "Download failed")
                    }
                }
                if (entry.state == DownloadState.DOWNLOADING) LinearProgressIndicator(progress = { entry.progress }, modifier = Modifier.fillMaxWidth())
            } }
        } else {
            val groups = if (tab == "Albums") songs.groupBy { it.albumName ?: "Other downloads" }
                else playlists.associate { p -> p.name to songs.filter { s -> p.songs.any { it.videoId == s.videoId } } }.filterValues { it.isNotEmpty() }
            groups.forEach { (title, tracks) -> item { EchoMenu(title, AppIcons.LibraryMusicOutline, "${tracks.size} songs") { actions.playAll(tracks, 0, false, title) } } }
        }
        if (list.isEmpty()) item { Text("Download songs from their options menu to listen offline.", fontSize = 14.sp, color = Color.White.copy(alpha = .6f)) }
    }
}
