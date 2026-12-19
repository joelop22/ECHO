package com.opentune.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.opentune.data.connect.Connect
import com.opentune.data.connect.ConnectGroup
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text

@Composable
fun EchoDevicesScreen(padding: PaddingValues, vm: PlayerViewModel, joining: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val view by Connect.view.collectAsState()
    val name by Connect.deviceName.collectAsState()
    val enabled by Connect.enabled.collectAsState()
    val group by Connect.group.collectAsState()
    val remote by Connect.controlling.collectAsState()
    val playing by vm.isPlaying.collectAsState()
    val volume by vm.player.volume.collectAsState()
    val sendPicks by Connect.sendPicks.collectAsState()
    val automatic by Connect.accountSync.collectAsState()
    val status by Connect.discoveryStatus.collectAsState()
    val signed by com.opentune.data.account.AccountStore.signedIn.collectAsState()
    val account by com.opentune.data.account.AccountStore.account.collectAsState()
    LaunchedEffect(Unit) { Connect.syncAccount() }
    var pairing by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var reset by remember { mutableStateOf(false) }
    LaunchedEffect(joining) { joining?.let(ConnectGroup::parse)?.let { Connect.setEnabled(true); Connect.pair(it) } }
    EchoPage("Play on", padding, onBack, "Your account. All your devices.") {
        item { EchoGroup { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (signed) account?.name ?: "YouTube Music account" else "Sign in to YouTube Music")
            Text(status)
            if (group != null && view?.relays == 0) Text("Connecting to the device network…")
            Text("Use the same YouTube Music profile on phone, TV and PC. Open ECHO on each device; no pairing is needed.")
        } } }
        item { EchoMenu("Refresh devices", AppIcons.Refresh) { Connect.setEnabled(true); Connect.syncAccount() } }
        item { EchoGroup { EchoLine(name.ifBlank { "This phone" }, AppIcons.Smartphone,
            if (remote == null) "Playing here" else "This phone", onClick = { view?.myId?.let(Connect::transferTo) },
            trailing = { EchoIcon(if (remote == null) AppIcons.CheckCircle else AppIcons.RadioButtonUnchecked, null) }) } }
        view?.devices.orEmpty().forEach { device -> item { EchoGroup {
            EchoLine(device.name, if (device.form == "desktop" || device.form == "web") AppIcons.Laptop else if (device.form == "tv") AppIcons.Tv else AppIcons.Smartphone,
                if (remote?.id == device.id) "Playing here" else "Available", onClick = { Connect.transferTo(device.id) },
                trailing = { EchoIcon(if (remote?.id == device.id) AppIcons.CheckCircle else AppIcons.RadioButtonUnchecked, null) })
        } } }
        item { Spacer(Modifier.height(16.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            EchoIconButton(AppIcons.SkipPrevious, "Previous track", vm::skipPrevious)
            EchoIconButton(if (playing) AppIcons.Pause else AppIcons.PlayArrow, if (playing) "Pause" else "Play", vm::togglePlayPause, Modifier.size(68.dp), glass = true)
            EchoIconButton(AppIcons.SkipNext, "Next track", vm::skipNext)
        } }
        item { Row(verticalAlignment = Alignment.CenterVertically) {
            EchoIcon(AppIcons.VolumeUp, null)
            EchoSlider(remote?.state?.volume ?: volume, { if (!Connect.setVolume(it)) vm.player.setVolume(it) }, modifier = Modifier.weight(1f).padding(start = 12.dp))
        } }
        item { Spacer(Modifier.height(18.dp)); EchoMenu("Pair a device manually", AppIcons.QrCodeScanner) { Connect.setEnabled(true); Connect.ensureGroup(); pairing = true } }
        item { EchoToggle("Automatic account discovery", "Find devices signed into your YouTube Music account.", automatic == true, Connect::setAccountSync) }
        item { EchoToggle("Device connections", checked = enabled, change = Connect::setEnabled) }
        item { EchoToggle("Stay reachable while playing", "Keep playback controls available when ECHO is in the background.", Connect.keepInBackground.collectAsState().value, Connect::setKeepInBackground) }
        item { EchoToggle("Play on the selected device", "Songs picked here play on the device you control.", sendPicks, Connect::setSendPicks) }
        if (group != null) item { EchoMenu("Disconnect all devices", AppIcons.Logout) { reset = true } }
    }
    if (pairing) AlertDialog(onDismissRequest = { pairing = false }, title = { Text("Pair a device") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Scan this code from ECHO on another device, or scan its code here.")
            group?.let { g -> Box(Modifier.size(180.dp).background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp)) {
                com.opentune.ui.together.QrCode(g.appLink, Modifier.fillMaxSize())
            } }
            EchoPill("Scan a code", AppIcons.QrCodeScanner, primary = true) { pairing = false; scanning = true }
            EchoPill("Share pairing link", AppIcons.Share) { group?.let { g ->
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, g.webLink), "Pair a device"))
            } }
        }
    }, confirmButton = { TextButton({ pairing = false }) { Text("Done") } })
    if (scanning) com.opentune.ui.account.QrScannerDialog(onDismiss = { scanning = false }) { text ->
        scanning = false
        val code = ConnectGroup.parse(text)
        val watch = com.opentune.data.connect.WatchCode.parse(text)
        if (watch != null) com.opentune.ui.account.PairingLinks.watch.value = watch
        else if (code != null) Connect.pair(code) else com.opentune.data.Pills.error("That isn't a device pairing code", context)
    }
    if (reset) AlertDialog(onDismissRequest = { reset = false }, title = { Text("Disconnect all devices?") },
        text = { Text("This resets device access. Devices using this account can reconnect automatically when ECHO refreshes.") }, confirmButton = { TextButton({ Connect.disconnectAll(); reset = false }) { Text("Disconnect") } },
        dismissButton = { TextButton({ reset = false }) { Text("Cancel") } })
}
