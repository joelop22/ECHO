package com.opentune.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.Welcome
import com.opentune.data.history.History
import com.opentune.data.library.LibraryStore
import com.opentune.data.settings.AppSettings
import com.opentune.ui.components.markPath
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject

/** The first frame of a fresh install belongs to ECHO, too. */
@Composable
fun EchoWelcomeScreen(onDone: () -> Unit) {
    val signedIn by com.opentune.data.account.AccountStore.signedIn.collectAsState()
    var nickname by remember {mutableStateOf(com.opentune.data.profile.EchoProfiles.state.value.nickname)}
    LaunchedEffect(signedIn) {if(signedIn){Welcome.finish();onDone()}}
    var advanced by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    if (advanced) {
        com.opentune.ui.welcome.WelcomeScreen(onDone)
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val path = remember { markPath() }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true; message = null
            try {
                val doc = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val read = stream.read(buffer)
                            if (read < 0) break
                            require(output.size() + read <= 20 * 1024 * 1024) { "Choose a backup smaller than 20 MB" }
                            output.write(buffer, 0, read)
                        }
                        output.toByteArray()
                    } ?: error("Could not read this file")
                    require(bytes.size <= 20 * 1024 * 1024) { "Choose a backup smaller than 20 MB" }
                    AppSettings.json.parseToJsonElement(bytes.decodeToString()) as? JsonObject ?: error("Choose an Android ECHO backup")
                }
                require(doc["settings"] is JsonObject && doc["library"] is JsonObject) { "Choose an Android ECHO backup exported from Settings" }
                doc["settings"]?.let(AppSettings::importJson)
                doc["history"]?.let(History::importJson)
                doc["library"]?.let(LibraryStore::importJson)
                Welcome.finish(); onDone()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { message = e.message ?: "Could not restore this backup" }
            finally { busy = false }
        }
    }
    Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding().padding(30.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1.3f))
        Canvas(Modifier.size(170.dp)) { scale(size.minDimension / 108f, pivot = Offset.Zero) { drawPath(path, Color.White) } }
        Text("E C H O", fontSize = 32.sp)
        Spacer(Modifier.height(20.dp))
        Text("Your sound. Your space.", color = Color.White.copy(alpha = .75f), fontSize = 16.sp)
        Spacer(Modifier.weight(1f))
        if (message != null) Text(message!!, color = Color(0xFFFFB4A8), fontSize = 13.sp)
        androidx.compose.material3.OutlinedTextField(value=nickname,onValueChange={nickname=it.take(40)},singleLine=true,label={Text("Your name (optional)")},modifier=Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        EchoPill("Sign in with YouTube Music", AppIcons.PersonOutline, primary=true, modifier=Modifier.fillMaxWidth(),enabled=!busy) {
            com.opentune.data.profile.EchoProfiles.nickname(nickname)
            context.startActivity(com.opentune.ui.account.SignInActivity.intent(context))
        }
        TextButton(enabled=!busy,onClick={com.opentune.data.profile.EchoProfiles.nickname(nickname);Welcome.finish();onDone()}) {Text("Continue without an account",fontSize=14.sp)}
        TextButton(enabled = !busy, onClick = { importer.launch(arrayOf("application/json")) }) { Text(if (busy) "Restoring…" else "Restore backup", fontSize = 14.sp) }
        TextButton(enabled = !busy, onClick = { advanced = true }) { Text("Language & music preferences", color = Color.White.copy(alpha = .55f), fontSize = 12.sp) }
    }
}
