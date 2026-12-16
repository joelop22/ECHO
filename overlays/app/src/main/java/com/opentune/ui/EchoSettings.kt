package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text

@Composable
fun EchoSettingsScreen(contentPadding: PaddingValues, onBack: () -> Unit, open: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().background(Color.Black), contentPadding = echoPadding(contentPadding), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { EchoHeading("Settings", onBack) }
        item { Text("Personalize your listening experience.", fontSize = 14.sp, color = Color.White.copy(alpha = .65f)) }
        item { Spacer(Modifier.height(8.dp)) }
        item { EchoMenu("Appearance", AppIcons.Palette) { open("echo-appearance") } }
        item { EchoMenu("Playback", AppIcons.PlayCircle) { open("settings?page=playback") } }
        item { EchoMenu("Sound", AppIcons.Equalizer) { open("settings?page=audio") } }
        item { EchoMenu("Storage", AppIcons.Folder) { open("downloads") } }
        item { EchoMenu("Connections", AppIcons.Devices) { open("settings?page=account") } }
        item { EchoMenu("Backup & restore", AppIcons.CloudUpload) { open("settings?page=data") } }
        item { EchoMenu("About ECHO", AppIcons.Info) { open("settings?page=about") } }
    }
}
