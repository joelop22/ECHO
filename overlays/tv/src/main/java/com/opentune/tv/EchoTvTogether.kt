package com.opentune.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.account.AccountStore
import com.opentune.data.together.Together
import com.opentune.data.together.RoomCode

@Composable
internal fun EchoTvTogether(nav:TvNav) {
    val room by Together.room.collectAsState()
    val account by AccountStore.account.collectAsState()
    var joining by rememberSaveable {mutableStateOf(false)}
    var invite by rememberSaveable {mutableStateOf(false)}
    var code by rememberSaveable {mutableStateOf("")}
    var error by remember {mutableStateOf<String?>(null)}
    val name=account?.name ?: Together.savedName.ifBlank {"TV listener"}
    BackHandler(enabled=joining || invite) {joining=false;invite=false}
    EchoTvSceneFocus("together:$joining:$invite:${room?.code?.raw}")
    val current=room
    if(invite && current!=null) {EchoTvPhoneCode("Invite friends","Scan this code in ECHO to join the room. Keep this invitation private.",current.code.appLink,CodeState.Ready,{}, {invite=false},expires=false);return}
    if(joining) {
        EchoTvSettingsPage("Join room","Your people. One soundtrack.",{joining=false}) {
            item {TvTextField(code,{code=it;error=null},"Room code",Modifier.safeSides(),editNow=true,entryFocus=true)}
            error?.let {message->item {TvNote(message)}}
            item {Row(Modifier.safeSides(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                TvPillButton("Join room",{val parsed=RoomCode.parse(code);if(parsed==null) error="Enter the complete room code shown by your friend." else {Together.join(parsed,name);joining=false}},primary=true)
                TvPillButton("Cancel",{joining=false})
            }}
        };return
    }
    if(current==null || current.phase==Together.Phase.Ended) {
        TvPage(title="Listen together",subtitle="Your people. One soundtrack.",spacing=24.dp,modifier=Modifier.testTag("echo-tv-together")) {
            item {EchoTvPanel(Modifier.safeSides().fillMaxWidth()) {Icon(Icons.Rounded.Groups,null,Modifier.size(48.dp));Text("Make room for your people.",style=TvType.Title);Text("Share a queue and listen on your own devices.",style=TvType.Meta,color=TvColors.TextDim);Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {TvPillButton("Create room",{Together.create(name)},primary=true,icon=Icons.Rounded.Add,entryFocus=true);TvPillButton("Join room",{joining=true},icon=Icons.Rounded.Link)}}}
        };return
    }
    Row(Modifier.fillMaxSize().safeSides().padding(vertical=10.dp).testTag("echo-tv-active-room"),horizontalArrangement=Arrangement.spacedBy(22.dp)) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Together Room",style=TvType.Headline)
            Text("Room code  ${current.code.pretty}",style=TvType.Meta,color=TvColors.TextDim)
            LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp)) {items(current.members,key={it.id}) {m->EchoTvPanel(Modifier.width(85.dp)) {Icon(Icons.Rounded.Person,null,Modifier.size(26.dp));Text(m.name,fontSize=13.sp,maxLines=1)}}}
            Text(if(current.phase==Together.Phase.Live) "Shared queue" else current.phase.name,style=TvType.ItemTitle)
            val queue by nav.player.queue.collectAsState()
            LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {itemsIndexed(queue,key={i,s->"$i:${s.videoId}"}) {i,s->TvSongRow(s.title,s.artist,s.durationText,s.thumbnailUrl,{nav.player.playQueueItem(i)},focusKey="room:$i")}}
        }
        EchoTvPanel(Modifier.width(240.dp).fillMaxHeight()) {
            Text("Every device",style=TvType.ItemTitle)
            Text("Everyone plays on their own device.",fontSize=14.sp,color=TvColors.TextDim)
            TvPillButton("Invite friends",{invite=true},icon=Icons.Rounded.Link,entryFocus=true)
            if(current.hosting) TvToggleRow("Guest controls",current.open,Together::setOpen,subtitle="Allow members to control playback")
            Spacer(Modifier.weight(1f))
            TvPillButton(if(current.hosting) "End room" else "Leave room",Together::leave)
        }
    }
}
