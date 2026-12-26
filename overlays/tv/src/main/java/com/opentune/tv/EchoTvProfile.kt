package com.opentune.tv

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.account.AccountStore
import com.opentune.data.connect.Connect
import com.opentune.data.library.LibraryStore
import com.opentune.data.settings.AppSettings
import com.opentune.data.settings.AudioQuality
import kotlinx.coroutines.delay

@Composable
internal fun EchoTvProfile(nav:TvNav) {
    var page by rememberSaveable {mutableStateOf("Profile")}
    EchoTvSceneFocus("profile:$page")
    BackHandler(enabled=page!="Profile") {page="Profile"}
    when(page) {
        "Edit profile" -> {EchoTvEditProfile {page="Profile"};return}
        "Sign in" -> {EchoTvSignInPanel {page="Accounts"};return}
        "Pair" -> {PairWithPhonePanel(nav.remote) {page="Devices"};return}
        "Import" -> {EchoTvAddPlaylist(nav) {page="Accounts"};return}
        "Sleep timer" -> {EchoTvSleepScreen {page="Playback"};return}
        "Appearance" -> {EchoTvAppearanceScreen {page="Profile"};return}
        "Night mode" -> {EchoTvNightSettings {page="Profile"};return}
        "Playback" -> {EchoTvPlaybackScreen({page="Profile"}) {page="Sleep timer"};return}
        "Accounts" -> {EchoTvAccountScreen({page="Profile"},{page="Sign in"},{page="Import"},{page="Devices"});return}
        "Devices" -> {
            Column(Modifier.fillMaxSize()) {
                EchoTvSectionHeader("Your devices","Choose where the music plays.") {page="Profile"}
                Box(Modifier.weight(1f)) {EchoTvDeviceList(Modifier.safeSides().fillMaxSize(),remote=nav.remote) {page="Pair"}}
            };return
        }
        "Downloads" -> {EchoTvOfflineScreen(nav) {page="Profile"};return}
        "About","Licenses","Privacy","Diagnostics" -> {EchoTvAbout(page,{page="Profile"}) {page=it};return}
    }
    val account by AccountStore.account.collectAsState()
    val profile by com.opentune.data.profile.EchoProfiles.state.collectAsState()
    val liked by LibraryStore.liked.collectAsState()
    val lists by LibraryStore.playlists.collectAsState()
    Row(Modifier.fillMaxSize().safeSides().padding(top=10.dp,bottom=14.dp).testTag("echo-tv-profile-page"),horizontalArrangement=Arrangement.spacedBy(28.dp)) {
        EchoTvPanel(Modifier.width(250.dp).fillMaxHeight()) {
            Cover(account?.thumbnailUrl,Modifier.size(84.dp),TvShapes.Round)
            Text(com.opentune.data.profile.EchoProfiles.name(account?.name),style=TvType.Headline,maxLines=2)
            TvPillButton("Edit profile",{page="Edit profile"})
            Text("Listening with ECHO",fontSize=15.sp,color=TvColors.TextDim)
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Column {Text(liked.size.toString(),style=TvType.Title);Text("Liked songs",fontSize=12.sp,color=TvColors.TextDim)}
                Column {Text(lists.size.toString(),style=TvType.Title);Text("Playlists",fontSize=12.sp,color=TvColors.TextDim)}
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(8.dp)) {
            item {Text("Profile & settings",style=TvType.Headline,modifier=Modifier.padding(bottom=12.dp))}
            val destinations=listOf("Appearance" to Icons.Rounded.Palette,"Playback" to Icons.Rounded.PlayCircle,"Night mode" to Icons.Rounded.NightsStay,"Accounts" to Icons.Rounded.Person,"Devices" to Icons.Rounded.Devices,"Downloads" to Icons.Rounded.Download,"About" to Icons.Rounded.Info)
            items(destinations,key={it.first}) {(title,icon)->TvRowButton(title,{page=title},icon=icon,value="›",entryFocus=title=="Appearance",focusKey="profile:$title")}
        }
    }
}

@Composable
internal fun EchoTvSettingsPage(title:String,subtitle:String,onBack:()->Unit,content:LazyListScope.()->Unit) {
    Column(Modifier.fillMaxSize()) {
        EchoTvSectionHeader(title,subtitle,onBack)
        Box(Modifier.weight(1f)) {TvPage(spacing=12.dp,content=content)}
    }
}

@Composable
private fun EchoTvSectionHeader(title:String,subtitle:String,onBack:()->Unit) {
    Row(Modifier.safeSides().fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        TvIconButton(Icons.Rounded.ArrowBack,"Back",onBack,size=36.dp)
        Column {Text(title,style=TvType.Headline);Text(subtitle,fontSize=15.sp,color=TvColors.TextDim)}
    }
}

@Composable
internal fun EchoTvAppearanceScreen(onBack:()->Unit) {
    val prefs by EchoTvPreferences.state.collectAsState()
    EchoTvSettingsPage("Appearance","Choose the look and feel of ECHO.",onBack) {
        item {Row(Modifier.safeSides().fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)) {listOf("Liquid","Frosted","Minimal").forEach {style->
            TvSurface({EchoTvPreferences.update {it.copy(glass=style)}},Modifier.weight(1f).height(136.dp),shape=TvShapes.Card,entryFocus=style==prefs.glass,focusKey="glass:$style") {_ ->
                Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {Text(style,style=TvType.ItemTitle);Text(when(style) {"Liquid"->"Curved rims. Deeper reflections.";"Frosted"->"Soft glass. A calm finish.";else->"Simple surfaces. Less detail."},fontSize=13.sp,color=TvColors.TextDim,maxLines=2)}
                if(style==prefs.glass) Icon(Icons.Rounded.CheckCircle,null,Modifier.align(Alignment.TopEnd).padding(14.dp).size(22.dp))
            }
        }}}
        item {TvToggleRow("Reduce motion",prefs.reduceMotion,{on->EchoTvPreferences.update {it.copy(reduceMotion=on)}},Modifier.safeSides(),subtitle="Shorter transitions and opening reveal")}
        item {TvNote("Pure black background · Artwork stays inside covers")}
    }
}

@Composable
internal fun EchoTvNightSettings(onBack:()->Unit) {
    val prefs by EchoTvPreferences.state.collectAsState()
    EchoTvSettingsPage("Night mode","A calmer, low-glare way to listen.",onBack) {
        item {TvToggleRow("Night listening",prefs.night,{on->EchoTvPreferences.update {it.copy(night=on)}},Modifier.safeSides(),entryFocus=true)}
        item {Row(Modifier.safeSides().fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(20.dp)) {
            EchoTvPanel(Modifier.weight(1f)) {listOf("Dim player","Lyrics","Dark screen").forEach {mode->TvRowButton(mode,{EchoTvPreferences.update {it.copy(nightView=mode)}},value=if(prefs.nightView==mode) "✓" else "○",focusKey="night:$mode")}}
            EchoTvPanel(Modifier.weight(1f)) {
                TvRowButton("App dimming",{EchoTvPreferences.update {it.copy(dim=if(it.dim>=80) 20 else it.dim+10)}},value="${prefs.dim}%")
                TvToggleRow("Schedule",prefs.scheduled,{on->EchoTvPreferences.update {it.copy(scheduled=on)}},subtitle="10 PM – 6 AM, this TV's local time")
                Text("Dark screen starts after 30 seconds without remote input. Press a direction key to wake the controls.",fontSize=14.sp,color=TvColors.TextDim)
            }
        }}
        item {TvNote("Dims ECHO's display; the TV's physical backlight remains a system setting.")}
    }
}

@Composable
internal fun EchoTvPlaybackScreen(onBack:()->Unit,onTimer:()->Unit) {
    val p by AppSettings.playback.collectAsState()
    EchoTvSettingsPage("Playback","Make the music feel right.",onBack) {
        item {TvRowButton("Streaming quality",{val all=AudioQuality.entries;val next=all[(all.indexOf(p.wifiQuality)+1)%all.size];AppSettings.updatePlayback {it.copy(wifiQuality=next,mobileQuality=next)}},Modifier.safeSides(),value=p.wifiQuality.label,icon=Icons.Rounded.HighQuality,entryFocus=true)}
        item {TvToggleRow("Lossless streaming",p.losslessStreaming,{v->AppSettings.updatePlayback {it.copy(losslessStreaming=v)}},Modifier.safeSides(),subtitle="Where a connected source provides it")}
        item {TvToggleRow("Even loudness",p.loudnessNormalization,{v->AppSettings.updatePlayback {it.copy(loudnessNormalization=v)}},Modifier.safeSides())}
        item {TvToggleRow("Autoplay",p.autoplay,{v->AppSettings.updatePlayback {it.copy(autoplay=v)}},Modifier.safeSides())}
        item {TvToggleRow("Automix",p.automix,{v->AppSettings.updatePlayback {it.copy(automix=v)}},Modifier.safeSides())}
        item {TvToggleRow("Pause when leaving ECHO",p.pauseWhenLeaving,{v->AppSettings.updatePlayback {it.copy(pauseWhenLeaving=v)}},Modifier.safeSides())}
        item {TvRowButton("Sleep timer",onTimer,Modifier.safeSides(),icon=Icons.Rounded.Bedtime,value="›")}
    }
}

@Composable
private fun EchoTvAccountScreen(onBack:()->Unit,onSignIn:()->Unit,onImport:()->Unit,onDevices:()->Unit) {
    val signed by AccountStore.signedIn.collectAsState();val account by AccountStore.account.collectAsState()
    var signout by remember {mutableStateOf(false)}
    EchoTvSettingsPage("Account & connections","Your music, across your devices.",onBack) {
        item {TvRowButton("YouTube Music",if(signed) ({signout=true}) else onSignIn,Modifier.safeSides(),subtitle=account?.name ?: "Use your phone to bring your YouTube Music account here",value=if(signed) "Connected" else "Sign in",icon=Icons.Rounded.PlayCircle,entryFocus=true)}
        item {TvRowButton("Spotify playlists",onImport,Modifier.safeSides(),subtitle="Import a playlist export and match songs",value="Import",icon=Icons.Rounded.LibraryMusic)}
        item {TvRowButton("Your devices",onDevices,Modifier.safeSides(),icon=Icons.Rounded.Devices,value="›")}
        if(signout) item {EchoTvPanel(Modifier.safeSides().fillMaxWidth()) {Text("Sign out of YouTube Music?",style=TvType.ItemTitle);Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {TvPillButton("Sign out",{AccountStore.signOut();signout=false});TvPillButton("Cancel",{signout=false},primary=true)}}}
    }
}

@Composable
internal fun EchoTvDeviceList(modifier:Modifier=Modifier,remote:TvRemote?=null,entry:androidx.compose.ui.focus.FocusRequester?=null,onPair:()->Unit) {
    val view by Connect.view.collectAsState()
    val enabled by Connect.enabled.collectAsState()
    val automatic by Connect.accountSync.collectAsState()
    val status by Connect.discoveryStatus.collectAsState()
    val account by AccountStore.account.collectAsState()
    val phones=remote?.phones?.phones?.collectAsState()?.value.orEmpty()
    LaunchedEffect(Unit) {Connect.syncAccount()}
    LazyColumn(modifier.fillMaxWidth().heightIn(max=360.dp),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(8.dp)) {
        item {Text(account?.name?.let {"Devices for $it"} ?: "Your account's devices",fontSize=17.sp)}
        item {Text(status,fontSize=13.sp,color=TvColors.TextDim)}
        if(view?.relays==0) item {Text("Connecting to the device network…",fontSize=13.sp,color=TvColors.TextDim)}
        item {TvRowButton("Refresh devices",{Connect.setEnabled(true);Connect.syncAccount()},icon=Icons.Rounded.Refresh,entryFocus=true,focusKey="device:refresh",focusRequester=entry,subtitle="Same YouTube Music profile · no pairing needed")}
        item {TvRowButton("This TV",{Connect.transferTo(Connect.myId)},icon=Icons.Rounded.Tv,value=if(view?.activeId==null || view?.activeId==view?.myId) "Playing here" else null)}
        items(view?.devices.orEmpty(),key={it.id}) {device->TvRowButton(device.name,{Connect.transferTo(device.id)},subtitle=doing(device),icon=formIcon(device.form),value=if(view?.activeId==device.id) "Playing here" else null)}
        if(view?.devices.isNullOrEmpty()) item {Text("Open ECHO on another device signed into the same YouTube Music profile. Devices can use different networks.",fontSize=13.sp,color=TvColors.TextDim)}
        item {TvToggleRow("Automatic account discovery",automatic==true,Connect::setAccountSync,subtitle="Find your phone, TV and computer after sign-in")}
        if(!enabled) item {TvRowButton("Enable device connections",{Connect.setEnabled(true)},icon=Icons.Rounded.Cast)}
        item {TvRowButton("Pair a device",onPair,icon=Icons.Rounded.QrCode2,focusKey="device:pair",subtitle="Optional manual connection")}
        items(phones,key={"phone:${it.id}"}) {phone->TvRowButton(phone.name,{remote?.forget(phone)},subtitle="Paired phone remote",value="Remove",icon=Icons.Rounded.Smartphone)}
    }
}

@Composable
internal fun EchoTvPhoneCode(title:String,message:String,link:String?,state:CodeState,onNewCode:()->Unit,onClose:()->Unit,expires:Boolean=true) {
    BackHandler(onBack=onClose)
    val first=remember {androidx.compose.ui.focus.FocusRequester()}
    LaunchedEffect(state) {androidx.compose.runtime.withFrameNanos { };runCatching {first.requestFocus()}}
    var seconds by remember(link,state) {mutableIntStateOf(120)}
    LaunchedEffect(link,state) {if(expires && state==CodeState.Ready) while(seconds>0) {delay(1000);seconds--}}
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).safeSides().padding(vertical=14.dp)) {
        val side=minOf(266.dp,maxHeight-40.dp)
        Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(30.dp)) {
            Box(Modifier.size(side).background(Color.White,TvShapes.Card).padding(22.dp),contentAlignment=Alignment.Center) {
                if(state==CodeState.Ready && link!=null) QrCode(link,Modifier.fillMaxSize())
                else Icon(if(state==CodeState.Done) Icons.Rounded.CheckCircle else Icons.Rounded.QrCode2,null,Modifier.size(side*.5f),tint=Color(0xFF333333))
            }
            EchoTvPanel(Modifier.weight(1f).fillMaxHeight()) {
                Text(title,style=TvType.Headline,maxLines=2)
                Text(message,Modifier.weight(1f),fontSize=16.sp,lineHeight=23.sp,color=TvColors.TextDim,maxLines=6,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                if(expires && state==CodeState.Ready) Text("Code expires in ${seconds/60}:${(seconds%60).toString().padStart(2,'0')}",fontSize=14.sp,color=TvColors.TextDim)
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    if(state==CodeState.Expired) TvPillButton("New code",onNewCode,primary=true,entryFocus=true,focusRequester=first)
                    TvPillButton(if(state==CodeState.Done) "Done" else "Cancel",onClose,entryFocus=state!=CodeState.Expired,primary=state==CodeState.Done,focusRequester=if(state!=CodeState.Expired) first else null)
                }
            }
        }
    }
}

@Composable
private fun EchoTvAbout(page:String,onBack:()->Unit,open:(String)->Unit) {
    val context=LocalContext.current
    val version=remember {runCatching {context.packageManager.getPackageInfo(context.packageName,0).versionName}.getOrNull() ?: "0.5.0"}
    val report by produceState<List<String>>(emptyList(),page) {
        if(page=="Diagnostics") value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {echoTvDiagnostics(context)}
    }
    fun browser(url:String) {try {context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))} catch(_:Exception) {android.widget.Toast.makeText(context,"No browser is installed on this TV",android.widget.Toast.LENGTH_SHORT).show()}}
    EchoTvSettingsPage(if(page=="About") "About ECHO" else page,"Your sound. Your space.",onBack) {
        if(page=="About") {
            item {EchoTvPanel(Modifier.safeSides().fillMaxWidth()) {EchoTvBrand();Text("E C H O",fontSize=36.sp,letterSpacing=8.sp);Text("Version $version",style=TvType.Meta,color=TvColors.TextDim)}}
            listOf("Licenses","Privacy","Diagnostics").forEach {name->item {TvRowButton(name,{open(name)},Modifier.safeSides(),value="›")}}
            item {TvRowButton("Source code",{browser("https://github.com/joelop22/ECHO")},Modifier.safeSides(),value="↗")}
        } else if(page=="Licenses") {
            item {EchoTvPanel(Modifier.safeSides().fillMaxWidth()) {Text("GNU General Public License v3",style=TvType.Title);Text("ECHO is based on Opentune by justshivv and contributors. Original copyright and third-party notices are retained.",style=TvType.Body);TvPillButton("View license",{browser("https://github.com/joelop22/ECHO/blob/main/LICENSE")});TvPillButton("Upstream source",{browser("https://github.com/justshivv/Opentune")})}}
        } else if(page=="Privacy") item {EchoTvPanel(Modifier.safeSides().fillMaxWidth()) {Text("Your library and settings are stored on this device. Music streaming and connected-device features contact their respective services. Account handoff requires your approval.",style=TvType.Body)}}
        else {
            item {EchoTvPanel(Modifier.safeSides().fillMaxWidth()) {
                Text("ECHO TV $version",style=TvType.Title)
                Text("Android ${android.os.Build.VERSION.RELEASE} · ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",style=TvType.Body)
            }}
            itemsIndexed(report.flatMap {it.lines()}) {index,line->
                TvSurface({},Modifier.safeSides().fillMaxWidth(),focusKey="diagnostic:$index") {_ ->
                    Text(line,style=TvType.Meta,color=TvColors.TextDim,modifier=Modifier.padding(12.dp))
                }
            }
            item {TvNote("Photograph the report if playback stops or the app closes again.")}
        }
    }
}

@Composable
internal fun EchoTvEditProfile(onBack:()->Unit) {
    val profile by com.opentune.data.profile.EchoProfiles.state.collectAsState()
    var name by remember(profile.key){mutableStateOf(profile.nickname)}
    BackHandler(onBack=onBack)
    EchoTvSettingsPage("Your profile","Leave the nickname blank to use your account name.",onBack) {
        item {TvTextField(name,{name=it.take(40)},"Nickname",Modifier.safeSides(),editNow=true,entryFocus=true)}
        item {TvPillButton("Save",{com.opentune.data.profile.EchoProfiles.nickname(name);onBack()},primary=true)}
    }
}
