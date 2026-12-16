package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.account.AccountStore
import com.opentune.data.history.History
import com.opentune.data.library.LibraryStore
import com.opentune.ui.components.glass
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text

@Composable
fun EchoProfileScreen(contentPadding: PaddingValues, onBack: () -> Unit, onSettings: () -> Unit,
    onListening: () -> Unit, onDevices: () -> Unit, onImport: () -> Unit, onTogether: () -> Unit, onAccount: () -> Unit,
    onAppearance: () -> Unit = onSettings, onPlayback: () -> Unit = onSettings, onBackup: () -> Unit = onSettings, onAbout: () -> Unit = onSettings) {
    val account by AccountStore.account.collectAsState()
    val playlists by LibraryStore.playlists.collectAsState()
    val liked by LibraryStore.liked.collectAsState()
    val records by History.records.collectAsState()
    val count = remember(playlists, liked) { (liked + playlists.flatMap { it.songs }).map { it.videoId }.distinct().size }
    val minutes = remember(records) { records.sumOf { it.listenedMs } / 60_000L }
    LazyColumn(Modifier.fillMaxSize().background(Color.Black), contentPadding = echoPadding(contentPadding), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { EchoHeading("Profile", onBack) }
        item { Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(15.dp)) {
            Box(Modifier.size(82.dp).glass(CircleShape), contentAlignment = Alignment.Center) { Text(account?.name?.take(1)?.uppercase() ?: "E", fontSize = 33.sp) }
            Text(account?.name ?: "Your ECHO", fontSize = 28.sp)
        } }
        item { Row(Modifier.fillMaxWidth().glass(androidx.compose.foundation.shape.RoundedCornerShape(22.dp)).padding(vertical = 18.dp)) {
            listOf("$count" to "Songs", "${playlists.size}" to "Playlists", (if (minutes >= 60) "${minutes / 60} h" else "$minutes m") to "Listening").forEach { (value, label) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text(value, fontSize = 22.sp); Text(label, fontSize = 12.sp, color = Color.White.copy(alpha = .6f)) }
            }
        } }
        item { Spacer(Modifier.height(3.dp)) }
        item { EchoMenu("Settings", AppIcons.Settings, onClick = onSettings) }
        item { EchoMenu("Appearance", AppIcons.Palette, onClick = onAppearance) }
        item { EchoMenu("Playback", AppIcons.PlayCircle, onClick = onPlayback) }
        item { EchoMenu("Your devices", AppIcons.Devices, onClick = onDevices) }
        item { EchoMenu("Backup & restore", AppIcons.CloudUpload, onClick = onBackup) }
        item { EchoMenu("Your listening", AppIcons.History, onClick = onListening) }
        item { EchoMenu("Import from Spotify", AppIcons.LibraryMusicOutline, onClick = onImport) }
        item { EchoMenu("Account & connections", AppIcons.PersonOutline, onClick = onAccount) }
        item { EchoMenu("About ECHO", AppIcons.Info, onClick = onAbout) }
    }
}
