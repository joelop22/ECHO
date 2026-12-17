package com.opentune.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.settings.AppSettings
import com.opentune.playback.SleepTimer
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EchoSleepTimer(onDismiss: () -> Unit) {
    var minutes by remember { mutableIntStateOf(30) }
    val playback by AppSettings.playback.collectAsState()
    val running by SleepTimer.state.collectAsState()
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF151B1D), contentColor = Color.White) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EchoIcon(AppIcons.BedtimeOutline, null)
            Text("Sleep timer", fontSize = 26.sp)
            Text("Pause playback after a set time.", fontSize = 14.sp, color = Color.White.copy(alpha = .6f))
            listOf(15, 30, 45, 60, 0).forEach { value ->
                EchoPill(if (value == 0) "End of song" else "$value min", if (minutes == value) AppIcons.Check else null,
                    primary = minutes == value, modifier = Modifier.fillMaxWidth()) { minutes = value }
            }
            EchoDivider()
            EchoToggle("Gradually fade out", checked = playback.sleepWindDown) { v -> AppSettings.updatePlayback { it.copy(sleepWindDown = v) } }
            EchoPill("Start timer", AppIcons.PlayArrow, primary = true, modifier = Modifier.fillMaxWidth()) {
                if (minutes == 0) SleepTimer.endOfTrack() else SleepTimer.startMinutes(minutes)
                onDismiss()
            }
            if (running !is SleepTimer.State.Off) EchoPill("Cancel running timer", modifier = Modifier.fillMaxWidth()) { SleepTimer.cancel(); onDismiss() }
        }
    }
}
