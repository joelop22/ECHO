package com.opentune.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.history.History
import com.opentune.data.local.LocalMusic
import com.opentune.data.settings.*
import com.opentune.ui.browse.SongActions
import com.opentune.ui.components.glass
import com.opentune.ui.library.rememberMusicFolderPicker
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun EchoSoundScreen(padding: PaddingValues, onBack: () -> Unit) {
    val eq by AppSettings.equalizer.collectAsState()
    var presets by remember { mutableStateOf(false) }
    val current by rememberUpdatedState(eq)
    val preset = EqPreset.entries.firstOrNull { it.bands == eq.bands }
    EchoPage("Sound", padding, onBack, "Shape your sound with a 15-band equalizer.") {
        item { EchoGroup { EchoToggle("Equalizer", checked = eq.enabled) { v -> AppSettings.updateEqualizer { it.copy(enabled = v) } } } }
        item { Column {
            Canvas(Modifier.fillMaxWidth().height(220.dp).pointerInput(Unit) {
                detectDragGestures { c, _ ->
                    c.consume()
                    val index = ((c.position.x / size.width) * 15).toInt().coerceIn(0, 14)
                    val value = ((.5f - c.position.y / size.height) * 24f).coerceIn(-12f, 12f)
                    AppSettings.updateEqualizer { it.copy(enabled = true, bands = current.bands.toMutableList().also { b -> b[index] = value }) }
                }
            }) {
                val gap = size.width / 15f
                eq.bands.forEachIndexed { index, db ->
                    val x = gap * (index + .5f)
                    val y = size.height * (.5f - db / 24f)
                    drawLine(Color.White.copy(alpha = .13f), Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
                    drawLine(Color.White.copy(alpha = .4f), Offset(x, y), Offset(x, size.height), 2.dp.toPx())
                    drawCircle(Color.White.copy(alpha = if (eq.enabled) 1f else .4f), 3.dp.toPx(), Offset(x, y))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("25", "63", "160", "400", "1k", "2.5k", "6.3k", "16k").forEach { Text(it, fontSize = 9.sp, color = Color.White.copy(alpha = .6f)) }
            }
        } }
        item { EchoMenu("Preset", AppIcons.Equalizer, preset?.label ?: "Custom") { presets = true } }
        item { Text("Balance", fontSize = 16.sp); Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("L", fontSize = 12.sp)
            EchoSlider(eq.balance, { v -> AppSettings.updateEqualizer { it.copy(balance = v) } }, valueRange = -1f..1f, modifier = Modifier.weight(1f))
            Text("R", fontSize = 12.sp)
        } }
        item { EchoPill("Reset", AppIcons.RestartAlt, modifier = Modifier.fillMaxWidth()) { AppSettings.updateEqualizer { it.copy(bands = List(15) { 0f }, balance = 0f, bassDb = 0f, trebleDb = 0f, preampDb = 0f) } } }
    }
    if (presets) com.opentune.ui.components.ChoiceSheet(title = "Equalizer preset", options = EqPreset.entries,
        selected = preset ?: EqPreset.entries.first(), label = { it.label }, onSelect = { p -> AppSettings.updateEqualizer { it.copy(enabled = true, bands = p.bands) } }, onDismiss = { presets = false })
}

@Composable
fun EchoListeningScreen(padding: PaddingValues, actions: SongActions, onBack: () -> Unit) {
    val records by History.records.collectAsState()
    var period by rememberSaveable { mutableStateOf("Month") }
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val shown = remember(records, period) { if (period == "All time") records else records.filter { it.playedAt >= today.minusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli() } }
    val minutes = shown.sumOf { it.listenedMs } / 60_000
    val top = shown.groupBy { it.artist }.entries.sortedByDescending { e -> e.value.sumOf { it.listenedMs } }.take(3)
    val week = (6 downTo 0).map { ago -> val day = today.minusDays(ago.toLong()); day to records.filter { Instant.ofEpochMilli(it.playedAt).atZone(zone).toLocalDate() == day }.sumOf { it.listenedMs } }
    EchoPage("Your listening", padding, onBack, "A look at your recent activity.") {
        item { EchoChips(listOf("Month", "All time"), period) { period = it } }
        item { EchoGroup { EchoLine("${minutes / 60}h ${minutes % 60}m", AppIcons.BarChart, "listened") } }
        item { Text("Last 7 days", fontSize = 18.sp) }
        item { Column {
            Canvas(Modifier.fillMaxWidth().height(130.dp)) {
                val max = week.maxOf { it.second }.coerceAtLeast(1L)
                val width = size.width / 7
                week.forEachIndexed { i, (_, ms) ->
                    val height = if (ms == 0L) 2.dp.toPx() else size.height * ms.toFloat() / max
                    drawRoundRect(Color(0xFF607E80), Offset(i * width + 4.dp.toPx(), size.height - height), androidx.compose.ui.geometry.Size(width - 8.dp.toPx(), height), androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) { week.forEach { Text(it.first.dayOfWeek.name.take(3).lowercase().replaceFirstChar(Char::uppercase), fontSize = 10.sp, color = Color.White.copy(alpha = .6f)) } }
        } }
        item { Text("Top artists", fontSize = 18.sp) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            top.forEach { (name, plays) -> EchoCard(name, "${plays.size} plays", plays.first().thumbnailUrl, Modifier.weight(1f)) { actions.playSong(plays.first().toSong(), "Your listening") } }
        } }
        item { Text("Recent listening", fontSize = 18.sp) }
        items(shown.distinctBy { it.videoId }.take(30), key = { it.videoId }) { record -> EchoTrack(record.toSong(), { actions.playSong(record.toSong(), "Your listening") }) }
        if (shown.isEmpty()) item { Text("Your listening will appear here as you play music.", fontSize = 14.sp, color = Color.White.copy(alpha = .6f)) }
    }
}

@Composable
fun EchoLocalScreen(padding: PaddingValues, actions: SongActions, onBack: () -> Unit) {
    val context = LocalContext.current
    val library by AppSettings.library.collectAsState()
    var tab by rememberSaveable { mutableStateOf("Folders") }
    var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var songs by remember { mutableStateOf<List<com.opentune.data.model.Song>>(emptyList()) }
    val pickFolder = rememberMusicFolderPicker()
    var failure by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(library.localTree, library.localFolder) {
        try { if (LocalMusic.canRead(context, library)) songs = LocalMusic.tracksDated(context, library).map { it.first } }
        catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
        catch (error: Exception) { failure = error.message }
    }
    EchoPage("On this device", padding, onBack) {
        item { EchoChips(listOf("Folders", "Songs"), tab) { tab = it; selectedFolder = null } }
        item { EchoMenu("Choose folder", AppIcons.Folder, library.localFolder, pickFolder) }
        if (failure != null) item { Text(failure!!, fontSize = 13.sp) }
        if (tab == "Folders") item { EchoMenu("Music", AppIcons.Folder, "${songs.size} songs") { selectedFolder = "Music"; tab = "Songs" } }
        if (tab == "Songs") items(songs, key = { it.videoId }) { song -> EchoTrack(song, { actions.playAll(songs, songs.indexOf(song), false, selectedFolder ?: "On this device") }, song.videoId == actions.currentVideoId) }
        if (songs.isEmpty()) item { Text("Choose a music folder to find the audio files on this device.", fontSize = 14.sp, color = Color.White.copy(alpha = .6f)) }
    }
}

@Composable
fun EchoHistoryScreen(padding: PaddingValues, actions: SongActions, onBack: () -> Unit) {
    val records by History.records.collectAsState()
    EchoPage("Recently played", padding, onBack) {
        items(records, key = { "${it.videoId}:${it.playedAt}" }) { record ->
            EchoTrack(record.toSong(), { actions.playSong(record.toSong(), "Listening history") }, record.videoId == actions.currentVideoId)
        }
        if (records.isEmpty()) item { Text("Your recent listening will appear here.", fontSize = 14.sp, color = Color.White.copy(alpha = .6f)) }
    }
}
