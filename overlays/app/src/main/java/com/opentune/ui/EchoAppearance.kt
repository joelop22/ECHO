package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Switch
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.settings.AppSettings
import com.opentune.data.settings.GlassStyle
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text

@Composable
fun EchoAppearanceScreen(contentPadding: PaddingValues, onBack: () -> Unit, onReplay: () -> Unit, onAdvanced: () -> Unit) {
    val ui by AppSettings.ui.collectAsState()
    LazyColumn(Modifier.fillMaxSize().background(Color.Black), contentPadding = echoPadding(contentPadding), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item { EchoHeading("Appearance", onBack) }
        item { Text("Liquid glass. A black canvas. Your space.", color = Color.White.copy(alpha = .6f), fontSize = 14.sp) }
        item { Text("Glass style", fontSize = 17.sp) }
        item { EchoChips(listOf("Liquid", "Frosted"), if (ui.glassStyle == GlassStyle.WEB) "Liquid" else "Frosted") { label ->
            AppSettings.updateUi { it.copy(glassStyle = if (label == "Liquid") GlassStyle.WEB else GlassStyle.LIQUID, reduceBlur = false) }
        } }
        item { EchoMenu("Feel the glass", AppIcons.MusicNote, "Touch highlights, a curved lens and a soft spring") {} }
        item { EchoSwitch("Reduce effects", "Use simpler glass surfaces.", ui.reduceBlur) { checked -> AppSettings.updateUi { it.copy(reduceBlur = checked) } } }
        item { EchoSwitch("Enable motion", "Smooth transitions and touch response.", !ui.reduceAnimation) { checked -> AppSettings.updateUi { it.copy(reduceAnimation = !checked) } } }
        item { EchoSwitch("Opening animation", "Let the ECHO logo reveal the app.", ui.openingAnimation) { checked -> AppSettings.updateUi { it.copy(openingAnimation = checked) } } }
        item { EchoPill("Replay opening", AppIcons.PlayArrow, onClick = onReplay, enabled = !ui.reduceAnimation) }
        item { EchoMenu("More appearance options", AppIcons.Tune, onClick = onAdvanced) }
    }
}

@Composable
private fun EchoSwitch(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) { Text(title, fontSize = 15.sp); Spacer(Modifier.height(5.dp)); Text(detail, fontSize = 12.sp, color = Color.White.copy(alpha = .6f)) }
        Switch(checked, onCheckedChange = onChange)
    }
}
