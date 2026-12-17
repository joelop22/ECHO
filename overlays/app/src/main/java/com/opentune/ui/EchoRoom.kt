package com.opentune.ui

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.together.RoomCode
import com.opentune.data.together.Together
import com.opentune.ui.components.glass
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Text

/** ECHO's room page, using the retained encrypted room and playback session. */
@Composable
fun EchoRoomScreen(padding: PaddingValues, vm: PlayerViewModel, code: String?, onBack: () -> Unit, onDevices: () -> Unit, onSearch: () -> Unit) {
    val context = LocalContext.current
    val room by Together.room.collectAsState()
    val queue by vm.player.queue.collectAsState()
    val current by vm.player.currentIndex.collectAsState()
    var name by rememberSaveable { mutableStateOf(Together.savedName.ifBlank { "Joel" }) }
    var joining by rememberSaveable { mutableStateOf(code != null) }
    var entered by rememberSaveable { mutableStateOf(code?.takeUnless { it == "join" }.orEmpty()) }
    var message by rememberSaveable { mutableStateOf("") }
    val parsed = RoomCode.parse(entered)
    val r = room
    EchoPage(if (r == null) "Listen together" else "Together Room", padding, onBack,
        if (r == null) "Your people. One soundtrack." else "Room code  ${r.code.pretty}") {
        if (r == null) {
            item { EchoChips(listOf("Create room", "Join room"), if (joining) "Join room" else "Create room") { joining = it == "Join room" } }
            item { OutlinedTextField(name, { name = it.take(40) }, label = { Text("Your name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            if (joining) item { OutlinedTextField(entered, { entered = it }, label = { Text("Room code or invite link") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { EchoPill(if (joining) "Join room" else "Create room", if (joining) AppIcons.Link else AppIcons.Groups,
                primary = true, modifier = Modifier.fillMaxWidth(), enabled = name.isNotBlank() && (!joining || parsed != null)) {
                if (joining) parsed?.let { Together.join(it, name) } else Together.create(name)
            } }
        } else {
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(r.members) { member -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(44.dp).glass(CircleShape), contentAlignment = Alignment.Center) { Text(member.name.take(1).uppercase(), fontSize = 18.sp) }
                    Text(member.name, fontSize = 11.sp)
                } }
            } }
            r.track?.let { track -> item { EchoCard(track.title, track.artist, track.thumb, Modifier.fillMaxWidth().height(155.dp)) { vm.togglePlayPause() } } }
            item { EchoChips(listOf("Every device", "One device"), "Every device") { if (it == "One device") onDevices() } }
            item { Text("Everyone plays on their own device.", fontSize = 12.sp, color = Color.White.copy(alpha = .6f)) }
            item { EchoGroup {
                if (r.hosting) EchoToggle("Host controls", "Allow listeners to control playback.", r.open, Together::setOpen)
                EchoLine("Add to queue", AppIcons.QueueMusic, onClick = onSearch)
            } }
            if (r.requests.isNotEmpty() && r.hosting) item { EchoGroup { r.requests.forEach { guest ->
                EchoLine(guest.name, detail = "Wants to join", trailing = { Row {
                    EchoIconButton(AppIcons.Check, "Approve ${guest.name}", { Together.approve(guest.id) })
                    EchoIconButton(AppIcons.Close, "Reject ${guest.name}", { Together.reject(guest.id) })
                } })
            } } }
            item { Text(if (r.hosting) "Shared queue" else "Room playback", fontSize = 18.sp) }
            if (r.hosting) items(queue.drop((current + 1).coerceAtLeast(0)).take(12)) { song ->
                EchoTrack(song, { vm.play(song, "Together") })
            } else item { Text("The host keeps the queue. Add a song from Search to suggest it.", fontSize = 13.sp, color = Color.White.copy(alpha = .6f)) }
            item { EchoPill("Invite friends", AppIcons.Link, modifier = Modifier.fillMaxWidth()) {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Listen with me on ECHO. ${r.code.pretty}\n${r.code.link}"), "Invite friends"))
            } }
            item { Text(when (r.phase) { Together.Phase.Live -> "Connected"; Together.Phase.Waiting -> "Waiting for the host to let you in"; Together.Phase.Ended -> r.endedReason ?: "Room ended"; else -> "Connecting to your room…" }, fontSize = 12.sp, color = Color.White.copy(alpha = .6f)) }
            if (r.chat.isNotEmpty()) item { EchoGroup { r.chat.takeLast(12).forEach { line ->
                EchoLine(line.name, detail = if (line.voice != null) "Voice message" else line.text, onClick = line.voice?.let { clip -> { Together.playClip(clip) } })
            } } }
            item { Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(message, { message = it.take(300) }, label = { Text("Message the room") }, modifier = Modifier.weight(1f))
                EchoIconButton(AppIcons.Send, "Send message", { if (message.isNotBlank()) { Together.say(message); message = "" } })
            } }
            item { EchoPill("Leave room", AppIcons.Logout, modifier = Modifier.fillMaxWidth()) { Together.leave() } }
        }
    }
}
