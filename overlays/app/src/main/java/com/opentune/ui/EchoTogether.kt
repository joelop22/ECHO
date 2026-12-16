package com.opentune.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.opentune.ui.components.PageHeader
import com.opentune.ui.components.glass
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Icon
import com.opentune.ui.theme.Text

@Composable
fun EchoTogetherScreen(contentPadding: PaddingValues, onRoom: () -> Unit, onDevices: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { PageHeader("Listen together") }
        item { Text("Your people. One soundtrack.", Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        listOf(Triple("Every device", "Start a room or join your friends. Everyone plays the shared queue on their own device.", onRoom),
            Triple("One device", "Pair your devices, choose where the sound plays, and control it from another phone or computer.", onDevices))
            .forEachIndexed { index, (title, subtitle, action) ->
                item(key = title) {
                    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().glass(RoundedCornerShape(30.dp))
                        .clickable(onClick = action).padding(26.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Icon(ImageVector.vectorResource(if (index == 0) AppIcons.Groups else AppIcons.Devices), null, Modifier.size(32.dp))
                        Text(title, style = MaterialTheme.typography.headlineSmall)
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        item { Text("A room code joins a listening room. A pairing code grants remote playback control.",
            Modifier.padding(24.dp), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
