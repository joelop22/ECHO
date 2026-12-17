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
fun EchoTogetherScreen(contentPadding: PaddingValues, onRoom: () -> Unit, onDevices: () -> Unit, onJoin: () -> Unit = onRoom) {
    LazyColumn(Modifier.fillMaxSize().background(Color.Black), contentPadding = echoPadding(contentPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("E C H O", fontSize = 15.sp) }
        item { Spacer(Modifier.height(15.dp)); EchoHeading("Listen together") }
        item { Text("Your people. One soundtrack.", color = Color.White.copy(alpha = .65f), fontSize = 15.sp) }
        item { Spacer(Modifier.height(65.dp)) }
        item { EchoMenu("Create room", AppIcons.Groups, onClick = onRoom) }
        item { EchoMenu("Join room", AppIcons.Link, onClick = onJoin) }
        item { Spacer(Modifier.height(20.dp)); Text("Play on one device", fontSize = 19.sp) }
        item { EchoMenu("Your devices", AppIcons.Devices, "Choose where the music plays", onDevices) }
        item { Text("Every device plays the shared room queue independently. Paired devices let you control one player remotely.", fontSize = 12.sp, color = Color.White.copy(alpha = .6f)) }
    }
}
