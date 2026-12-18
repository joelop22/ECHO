package com.opentune.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.BuildConfig
import com.opentune.data.LogExport
import com.opentune.data.account.AccountStore
import com.opentune.data.history.History
import com.opentune.data.library.LibraryStore
import com.opentune.data.settings.*
import com.opentune.ui.components.glass
import com.opentune.ui.components.GlassPage
import com.opentune.ui.components.launchSafely
import com.opentune.ui.components.markPath
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

@Composable
internal fun EchoPage(title: String, padding: PaddingValues, onBack: () -> Unit,
    subtitle: String? = null, content: LazyListScope.() -> Unit) {
    GlassPage(Modifier.fillMaxSize().background(Color.Black), content = { Box(Modifier.fillMaxSize().background(Color.Black)) }, overlay = {
      Surface(color = Color.Transparent, contentColor = Color(0xFFF3F5F6)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = echoPadding(padding), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            item { EchoHeading(title, onBack) }
            if (subtitle != null) item { Text(subtitle, fontSize = 14.sp, color = Color.White.copy(alpha = .65f)) }
            content()
        }
      }
    })
}

@Composable
internal fun EchoGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(25.dp)).padding(horizontal = 16.dp, vertical = 4.dp), content = content)
}

@Composable
internal fun EchoLine(title: String, icon: Int? = null, detail: String? = null,
    onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 58.dp)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { EchoIcon(icon, null); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color(0xFFF3F5F6), fontSize = 15.sp)
            if (detail != null) Text(detail, fontSize = 12.sp, color = Color.White.copy(alpha = .6f))
        }
        if (trailing != null) trailing() else if (onClick != null) EchoIcon(AppIcons.ChevronRight, null)
    }
}

@Composable
internal fun EchoDivider() { HorizontalDivider(color = Color.White.copy(alpha = .10f)) }

@Composable
internal fun EchoToggle(title: String, detail: String? = null, checked: Boolean, change: (Boolean) -> Unit) {
    EchoLine(title, detail = detail, onClick = { change(!checked) }, trailing = {
        Switch(checked, change, colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF667779),
            uncheckedThumbColor = Color(0xFFCAD2D4), uncheckedTrackColor = Color(0xFF303739),
            uncheckedBorderColor = Color.Transparent))
    })
}

@Composable
fun EchoAboutScreen(padding: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<String?>(null) }
    EchoPage("About ECHO", padding, onBack) {
        item { Column(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Canvas(Modifier.size(96.dp)) { scale(size.width / 108f, size.height / 108f, pivot = androidx.compose.ui.geometry.Offset.Zero) { drawPath(markPath(), Color.White) } }
            Text("E C H O", fontSize = 30.sp)
            Text("Your sound. Your space.", fontSize = 14.sp, color = Color.White.copy(alpha = .65f))
            Text("Version ${BuildConfig.VERSION_NAME}", fontSize = 12.sp, color = Color.White.copy(alpha = .5f))
        } }
        item { EchoMenu("Licenses", AppIcons.Description) { detail = "Licenses" } }
        item { EchoMenu("Privacy", AppIcons.Lock) { detail = "Privacy" } }
        item { EchoMenu("Diagnostics", AppIcons.BugReport) { scope.launch {
            val log = LogExport.recent()
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "ECHO ${BuildConfig.VERSION_NAME} diagnostics").putExtra(Intent.EXTRA_TEXT, log), "Share diagnostics"))
        } } }
        item { Text("Released under the GNU GPL v3.",
            Modifier.fillMaxWidth().padding(top = 12.dp), fontSize = 12.sp,
            color = Color.White.copy(alpha = .5f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
    }
    if (detail != null) AlertDialog(onDismissRequest = { detail = null }, title = { Text(detail!!) },
        text = { Text(if (detail == "Privacy")
            "Your library, preferences and listening history are stored on this device. Signing in connects to YouTube Music. Search, streaming, artwork and optional device connections contact their respective services. Backups are files you choose to save. ECHO's upstream usage reporting and automatic updater are disabled."
            else "ECHO is free software under GNU GPL v3. It includes OpenTune / Neptune by justshivv, aerluc and contributors, and their dependencies. Copyright and license notices are retained in the source. You can inspect, modify and redistribute it under those licenses.") },
        confirmButton = { TextButton({ detail = null }) { Text("Done") } },
        dismissButton = { if (detail == "Licenses") TextButton({ context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/joelop22/ECHO"))) }) { Text("Source code & licenses") } })
}

@Composable
fun EchoPlaybackScreen(padding: PaddingValues, onBack: () -> Unit) {
    val playback by AppSettings.playback.collectAsState()
    var quality by remember { mutableStateOf<Boolean?>(null) }
    EchoPage("Playback", padding, onBack, "Control your listening preferences.") {
        item { EchoSystemMusicOption() }
        item { EchoLine("Streaming quality", detail = "Quality when on Wi-Fi or unrestricted data.", onClick = { quality = true },
            trailing = { EchoPill(playback.wifiQuality.label) { quality = true } }) }
        item { EchoDivider() }
        item { EchoLine("Mobile quality", detail = "Quality when using mobile data.", onClick = { quality = false },
            trailing = { EchoPill(playback.mobileQuality.label) { quality = false } }) }
        item { EchoDivider() }
        item { Column {
            EchoToggle("Crossfade", "Smoothly blend between songs.", playback.crossfadeSeconds > 0) { enabled ->
                AppSettings.updatePlayback { it.copy(crossfadeSeconds = if (enabled) 5 else 0, automix = false) }
            }
            if (playback.crossfadeSeconds > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                EchoSlider(playback.crossfadeSeconds.toFloat(), { v -> AppSettings.updatePlayback { it.copy(crossfadeSeconds = v.toInt()) } },
                    valueRange = 1f..12f, steps = 10, modifier = Modifier.weight(1f))
                Text("${playback.crossfadeSeconds} s", Modifier.padding(start = 12.dp), fontSize = 13.sp)
            }
        } }
        item { EchoDivider() }
        item { EchoToggle("Normalize volume", "Keep playback at a consistent level.", playback.loudnessNormalization) { v -> AppSettings.updatePlayback { it.copy(loudnessNormalization = v) } } }
        item { EchoDivider() }
        item { EchoToggle("Preload next song", "Prepare the next track for seamless playback.", playback.preloadUpcoming) { v -> AppSettings.updatePlayback { it.copy(preloadUpcoming = v) } } }
        item { EchoDivider() }
        item { EchoToggle("Autoplay", "Keep listening when the queue ends.", playback.autoplay) { v -> AppSettings.updatePlayback { it.copy(autoplay = v) } } }
        item { EchoToggle("Sleep timer fade out", "Gently lower the volume as the timer ends.", playback.sleepWindDown) { v -> AppSettings.updatePlayback { it.copy(sleepWindDown = v) } } }
    }
    quality?.let { wifi -> com.opentune.ui.components.ChoiceSheet(
        title = if (wifi) "Streaming quality" else "Mobile quality", options = AudioQuality.entries,
        selected = if (wifi) playback.wifiQuality else playback.mobileQuality, label = { it.label },
        onSelect = { q -> AppSettings.updatePlayback { if (wifi) it.copy(wifiQuality = q) else it.copy(mobileQuality = q) } },
        onDismiss = { quality = null }) }
}

@Composable
fun EchoAccountScreen(padding: PaddingValues, onBack: () -> Unit, onSignIn: () -> Unit, onDevices: () -> Unit) {
    val account by AccountStore.account.collectAsState()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("echo-personal", 0) }
    var nickname by rememberSaveable { mutableStateOf(prefs.getString("nickname", "Joel").orEmpty()) }
    var editing by remember { mutableStateOf(false) }
    EchoPage("Account &\nConnections", padding, onBack) {
        item { Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(68.dp).glass(CircleShape), contentAlignment = Alignment.Center) { Text(nickname.take(1).uppercase(), fontSize = 30.sp) }
            Spacer(Modifier.width(15.dp))
            Column(Modifier.weight(1f)) { Text(nickname, fontSize = 22.sp); Text("Local nickname: $nickname", fontSize = 12.sp, color = Color.White.copy(alpha = .6f)) }
            EchoIconButton(AppIcons.Edit, "Edit nickname", { editing = true })
        } }
        item { EchoMenu("YouTube Music", AppIcons.PlayCircle, account?.email ?: "Connect your music account", onSignIn) }
        item { EchoMenu("Linked devices", AppIcons.Devices, "Pair and control your devices", onDevices) }
        if (account != null) item { EchoMenu("Disconnect YouTube Music", AppIcons.Logout) { AccountStore.signOut() } }
        item { Spacer(Modifier.height(15.dp)); EchoLine("Sign-in is optional", AppIcons.Info, "Your local library works without an account.") }
    }
    if (editing) {
        var draft by remember { mutableStateOf(nickname) }
        AlertDialog(onDismissRequest = { editing = false }, title = { Text("Your nickname") },
            text = { OutlinedTextField(draft, { draft = it.take(40) }, singleLine = true) },
            confirmButton = { TextButton({ nickname = draft.trim().ifBlank { "Joel" }; prefs.edit().putString("nickname", nickname).apply(); editing = false }) { Text("Save") } },
            dismissButton = { TextButton({ editing = false }) { Text("Cancel") } })
    }
}

@Composable
fun EchoBackupScreen(padding: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var settings by rememberSaveable { mutableStateOf(true) }
    var library by rememberSaveable { mutableStateOf(true) }
    var history by rememberSaveable { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<android.net.Uri?>(null) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            message = runCatching { withContext(Dispatchers.IO) {
                val doc = buildJsonObject {
                    put("app", "ECHO"); put("version", 1)
                    if (settings) put("settings", AppSettings.exportJson())
                    if (library) put("library", LibraryStore.exportJson())
                    if (history) put("history", History.exportJson())
                }
                val out = context.contentResolver.openOutputStream(uri) ?: error("Couldn't open the backup file")
                out.use { it.write(doc.toString().toByteArray()) }
            }; "Backup saved." }.getOrElse { "Backup failed: ${it.message}" }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pending = uri }
    EchoPage("Backup", padding, onBack, "Keep your library, likes, and settings safe.") {
        item { EchoMenu("Export backup", AppIcons.Upload, "Save your data to a local file.") { exporter.launchSafely(context, "ECHO-backup.json") } }
        item { EchoMenu("Restore backup", AppIcons.Download, "Restore from a backup file.") { importer.launchSafely(context, arrayOf("application/json")) } }
        item { Spacer(Modifier.height(10.dp)); Text("Include in backup", fontSize = 18.sp) }
        item { EchoGroup {
            EchoToggle("Playlists & likes", checked = library) { library = it }; EchoDivider()
            EchoToggle("Settings", checked = settings) { settings = it }; EchoDivider()
            EchoToggle("Listening history", checked = history) { history = it }
        } }
        item { EchoLine("Local file backup", AppIcons.Folder, "You choose where the backup is saved.") }
        if (message != null) item { Text(message!!, fontSize = 14.sp) }
    }
    if (pending != null) AlertDialog(onDismissRequest = { pending = null }, title = { Text("Restore backup?") },
        text = { Text("Included settings, library and listening history will replace those on this device.") },
        confirmButton = { TextButton({ val uri = pending!!; pending = null; scope.launch {
            message = runCatching {
                val doc = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { AppSettings.json.parseToJsonElement(it.readBytes().decodeToString()) } } as? JsonObject ?: error("Invalid backup")
                require(doc["app"]?.jsonPrimitive?.content in setOf("ECHO", "NepTune", "OpenTune")) { "This isn't an ECHO backup" }
                doc["settings"]?.let(AppSettings::importJson); doc["library"]?.let(LibraryStore::importJson); doc["history"]?.let(History::importJson)
                "Backup restored."
            }.getOrElse { "Restore failed: ${it.message}" }
        } }) { Text("Restore") } }, dismissButton = { TextButton({ pending = null }) { Text("Cancel") } })
}
