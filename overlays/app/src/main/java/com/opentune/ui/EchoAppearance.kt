package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    val style = if (ui.reduceBlur) "Minimal" else if (ui.glassStyle == GlassStyle.WEB) "Liquid" else "Frosted"
    EchoPage("Appearance", contentPadding, onBack, "Choose the look and feel of ECHO.") {
        item { Spacer(Modifier.height(8.dp)); Text("Glass style", fontSize = 18.sp) }
        item { EchoChips(listOf("Liquid", "Frosted", "Minimal"), style) { label -> AppSettings.updateUi {
            it.copy(glassStyle = if (label == "Frosted") GlassStyle.LIQUID else GlassStyle.WEB, reduceBlur = label == "Minimal", materialLook = false)
        } } }
        item { EchoGroup { EchoLine("Your sound. Your space.", AppIcons.MusicNote, "Touch the glass to see the light move.") } }
        item { Text("Glass intensity", fontSize = 16.sp); Row(verticalAlignment = Alignment.CenterVertically) {
            EchoSlider(ui.echoGlassIntensity, { value -> AppSettings.updateUi { it.copy(echoGlassIntensity = value) } }, modifier = Modifier.weight(1f))
            Text("${(ui.echoGlassIntensity * 100).toInt()}%", Modifier.padding(start = 12.dp), fontSize = 12.sp)
        } }
        item { Text("Accent color", fontSize = 16.sp); Spacer(Modifier.height(14.dp)); Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(0xFFE2EBED.toInt(), 0xFF88C4BE.toInt(), 0xFFD5A257.toInt(), 0xFFBEAB8A.toInt()).forEach { color ->
                Box(Modifier.weight(1f).height(38.dp).clip(CircleShape).background(Color(color))
                    .border(if (ui.echoAccent == color) 2.dp else 0.dp, Color.White, CircleShape)
                    .clickable(onClickLabel = "Set accent color") { AppSettings.updateUi { it.copy(echoAccent = color) } })
            }
        } }
        item { EchoDivider(); EchoToggle("Reduce effects", "Use a simpler, lighter interface.", ui.reduceBlur) { value -> AppSettings.updateUi { it.copy(reduceBlur = value) } } }
        item { EchoToggle("Enable motion", "Keep smooth transitions and animations.", !ui.reduceAnimation) { value -> AppSettings.updateUi { it.copy(reduceAnimation = !value) } } }
        item { EchoToggle("Opening animation", "Reveal ECHO when you open the app.", ui.openingAnimation) { value -> AppSettings.updateUi { it.copy(openingAnimation = value) } } }
        item { EchoPill("Replay opening", AppIcons.PlayArrow, enabled = !ui.reduceAnimation, onClick = onReplay) }
    }
}
