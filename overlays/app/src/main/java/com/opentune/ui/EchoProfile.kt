package com.opentune.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.opentune.data.account.AccountStore
import com.opentune.data.library.LibraryStore
import com.opentune.ui.components.PageHeader
import com.opentune.ui.components.glass
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Icon
import com.opentune.ui.theme.Text

@Composable
fun EchoProfileScreen(contentPadding: PaddingValues, onBack: () -> Unit, onSettings: () -> Unit,
    onListening: () -> Unit, onDevices: () -> Unit, onImport: () -> Unit,
    onTogether: () -> Unit, onAccount: () -> Unit) {
    val account by AccountStore.account.collectAsState()
    val playlists by LibraryStore.playlists.collectAsState()
    val liked by LibraryStore.liked.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PageHeader("Profile", onBack = onBack) }
        item {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(82.dp).glass(CircleShape), contentAlignment = Alignment.Center) {
                    Icon(ImageVector.vectorResource(AppIcons.PersonOutline), null, Modifier.size(38.dp), tint = Color.White)
                }
                Text(account?.name ?: "Your ECHO", style = MaterialTheme.typography.headlineMedium)
                Text("${liked.size} liked songs  ·  ${playlists.size} playlists",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val actions = listOf(Triple("Settings", AppIcons.Settings, onSettings),
            Triple("Your listening", AppIcons.History, onListening), Triple("Your devices", AppIcons.Devices, onDevices),
            Triple("Listen together", AppIcons.Groups, onTogether),
            Triple("Import from Spotify", AppIcons.LibraryMusicOutline, onImport),
            Triple("Account & connections", AppIcons.PersonOutline, onAccount))
        actions.forEach { (title, icon, action) ->
            item(key = title) {
                Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(62.dp).glass(CircleShape)
                    .clickable(onClick = action).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(ImageVector.vectorResource(icon), null, Modifier.size(23.dp))
                    Spacer(Modifier.width(16.dp)); Text(title, Modifier.weight(1f)); Text("›")
                }
            }
        }
        item { Text("ECHO 0.1.1 · Personal edition", Modifier.padding(24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
