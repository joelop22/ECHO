package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.MusicRepository
import com.opentune.data.history.History
import com.opentune.data.model.*
import com.opentune.data.settings.AppSettings
import com.opentune.ui.components.SongListItem
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** A fresh, single search surface; a new request cancels the old one. */
@Composable
fun EchoSearchScreen(contentPadding: PaddingValues, currentVideoId: String?, isPlaying: Boolean,
    onPlay: (Song) -> Unit, onPlayNext: (Song) -> Unit, onAddToQueue: (Song) -> Unit, onBrowse: (BrowseItem) -> Unit,
    onProfile: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var result by remember { mutableStateOf<UiState<List<SearchResult>>>(UiState.Loading) }
    var retry by remember { mutableIntStateOf(0) }
    var nextToken by remember { mutableStateOf<String?>(null) }
    var loadingMore by remember { mutableStateOf(false) }
    var moreError by remember { mutableStateOf<String?>(null) }
    var generation by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val recentSearches by AppSettings.recentSearches.collectAsState()
    val records by History.records.collectAsState()
    val recentSongs = remember(records) { History.recents(records, 3) }
    LaunchedEffect(submitted, filter, retry) {
        if (submitted.isBlank()) return@LaunchedEffect
        generation++; nextToken = null; loadingMore = false; moreError = null
        result = UiState.Loading
        result = try {
            val page = MusicRepository.searchPage(submitted, SearchFilter.entries.firstOrNull { it.label == filter } ?: SearchFilter.ALL)
            nextToken = page.second
            UiState.Success(page.first)
        }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { UiState.Error(e.message ?: "Search couldn't finish. Try again.") }
    }
    val submit: (String) -> Unit = { value ->
        if (value.isNotBlank()) { query = value.trim(); submitted = query; AppSettings.addRecentSearch(query) }
    }
    LazyColumn(Modifier.fillMaxSize().background(Color.Black), contentPadding = echoPadding(contentPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { EchoHeading("Search", onProfile = onProfile) }
        item { OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Songs, artists, albums", fontSize = 14.sp) }, singleLine = true, shape = CircleShape,
            leadingIcon = { EchoIcon(AppIcons.Search, null) }, trailingIcon = { EchoIconButton(AppIcons.ArrowForward, "Search", { submit(query) }) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { submit(query) })) }
        if (submitted.isBlank()) {
            if (recentSearches.isNotEmpty()) item { Text("Recent searches", fontSize = 19.sp) }
            items(recentSearches.take(6)) { value -> Row(Modifier.fillMaxWidth().clickable { submit(value) }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                EchoIcon(AppIcons.History, null); Spacer(Modifier.width(13.dp)); Text(value, fontSize = 15.sp)
            } }
            if (recentSongs.isNotEmpty()) item { Text("Recently played", fontSize = 19.sp) }
            items(recentSongs) { song -> SongListItem(song, { onPlay(song) }, onPlayNext = { onPlayNext(song) }, onAddToQueue = { onAddToQueue(song) }) }
            item { Text("Browse by mood", fontSize = 19.sp) }
            listOf(listOf("Malayalam", "Focus"), listOf("Indie", "Chill")).forEach { pair -> item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { pair.forEach { title ->
                    EchoPill(title, modifier = Modifier.weight(1f)) { submit(title) }
                } }
            } }
        } else {
            item { EchoChips(listOf("All", "Songs", "Albums", "Artists", "Playlists"), filter) { filter = it } }
            when (val current = result) {
                is UiState.Loading -> item { Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(26.dp)) } }
                is UiState.Error -> item { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Text(current.message, fontSize = 14.sp); EchoPill("Try again", AppIcons.Refresh) { retry++ } } }
                is UiState.Success -> {
                    if (current.data.isEmpty()) item { Text("No results. Try another song or artist.", fontSize = 14.sp) }
                    items(current.data) { entry -> when (entry) {
                        is SearchResult.Track -> SongListItem(entry.song, { onPlay(entry.song) }, isCurrent = entry.song.videoId == currentVideoId,
                            isPlaying = isPlaying, onPlayNext = { onPlayNext(entry.song) }, onAddToQueue = { onAddToQueue(entry.song) })
                        is SearchResult.TopTrack -> SongListItem(entry.song, { onPlay(entry.song) }, isCurrent = entry.song.videoId == currentVideoId,
                            isPlaying = isPlaying, onPlayNext = { onPlayNext(entry.song) }, onAddToQueue = { onAddToQueue(entry.song) })
                        is SearchResult.Browse -> EchoMenu(entry.item.title, AppIcons.Album, entry.item.subtitle) { onBrowse(entry.item) }
                    } }
                }
            }
            if (nextToken != null) item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (moreError != null) Text(moreError!!, fontSize = 12.sp, color = Color(0xFFFFB4A8))
                    EchoPill(if (loadingMore) "Loading…" else "Load more", enabled = !loadingMore) {
                        val token = nextToken
                        if (token != null) scope.launch {
                            val run = generation; loadingMore = true; moreError = null
                            try {
                                val page = MusicRepository.searchMore(token, SearchFilter.entries.firstOrNull { it.label == filter } ?: SearchFilter.ALL)
                                if (run == generation) { result = UiState.Success((result as? UiState.Success<List<SearchResult>>)?.data.orEmpty() + page.first); nextToken = page.second }
                            } catch (e: CancellationException) { throw e }
                            catch (e: Exception) { if (run == generation) moreError = e.message ?: "Could not load more songs" }
                            finally { if (run == generation) loadingMore = false }
                        }
                    }
                }
            }
        }
    }
}
