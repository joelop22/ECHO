package com.opentune.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.account.AccountStore

@Composable
internal fun Modifier.cinemaBackground():Modifier {
    val p by EchoTvPreferences.state.collectAsState()
    val lift=(p.gradient/100f).coerceIn(0f,1f)
    return background(Brush.linearGradient(listOf(Color(0xFF07090B),Color(0xFF07090B).copy(red=.028f+.055f*lift,green=.035f+.055f*lift,blue=.043f+.06f*lift),Color(0xFF0A0C0F))))
}
internal class CinemaRailFocus {
    val requesters=mutableMapOf<String,FocusRequester>()
    var selected="Home"
    fun selectedFocus() {runCatching {requesters[selected]?.requestFocus()}}
}
private data class CinemaDestination(val name:String,val icon:ImageVector,val dest:Dest)
@Composable
internal fun EchoCinemaRail(nav:TvNav,current:Dest,focus:CinemaRailFocus,onFocused:()->Unit) {
    var expanded by remember {mutableStateOf(false)}
    val destinations=listOf(
        CinemaDestination("Search",Icons.Rounded.Search,Dest.Search),
        CinemaDestination("Home",Icons.Rounded.Home,Dest.Home),
        CinemaDestination("Explore",Icons.Rounded.Explore,Dest.Explore),
        CinemaDestination("Library",Icons.Rounded.LibraryMusic,Dest.Library),
        CinemaDestination("Together",Icons.Rounded.Groups,Dest.Together),
        CinemaDestination("Devices",Icons.Rounded.Devices,Dest.Personal("Devices")),
        CinemaDestination("Settings",Icons.Rounded.Settings,Dest.Personal("Settings")),
    )
    val root=nav.stack.first()
    val selected=destinations.firstOrNull {it.dest==root}?.name ?: if(root==Dest.Settings) "Profile" else "Home"
    focus.selected=selected
    val account by AccountStore.account.collectAsState()
    BoxWithConstraints(Modifier.fillMaxHeight().testTag("echo-tv-navigation")) {
    val compact=maxHeight<440.dp
    Column(Modifier.width(if(expanded) 166.dp else 78.dp).fillMaxHeight().padding(start=18.dp,end=8.dp,top=if(compact) 18.dp else 25.dp,bottom=if(compact) 8.dp else 12.dp)
        .onFocusChanged {expanded=it.hasFocus}.focusGroup(),verticalArrangement=Arrangement.spacedBy(if(compact) 3.dp else 5.dp)) {
        EchoTvBrand(Modifier.padding(start=8.dp,bottom=if(compact) 10.dp else 14.dp).testTag("echo-tv-brand"),showWordmark=expanded)
        destinations.forEach {d->
            val requester=remember(d.name) {FocusRequester()}
            SideEffect {focus.requesters[d.name]=requester}
            val active=d.name==selected
            TvSurface({nav.goTab(d.dest)},Modifier.fillMaxWidth().height(if(compact) 32.dp else 40.dp).semantics {contentDescription=d.name;this.selected=active},
                shape=RoundedCornerShape(8.dp),container=Color.Transparent,focusedContainer=Color(0xFF252A2E),focusRequester=requester,onFocused=onFocused) {lit->
                Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) {
                    Box(Modifier.width(3.dp).height(22.dp).background(if(active) Color.White else Color.Transparent))
                    Icon(d.icon,null,Modifier.size(22.dp),tint=if(active||lit) Color.White else TvColors.TextDim)
                    // Keep labels in semantics while collapsed for accessibility and remote navigation.
                    Text(d.name,fontSize=14.sp,color=if(expanded) {if(active||lit) Color.White else TvColors.TextDim} else Color.Transparent,maxLines=1,modifier=Modifier.width(if(expanded) 100.dp else 0.dp))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        val profile=remember {FocusRequester()};SideEffect {focus.requesters["Profile"]=profile}
        TvSurface({nav.goTab(Dest.Settings)},Modifier.fillMaxWidth().height(if(compact) 30.dp else 36.dp).testTag("echo-tv-profile").semantics {contentDescription="Profile"},
            shape=TvShapes.Small,container=Color.Transparent,focusedContainer=TvColors.SurfaceHigh,focusRequester=profile,onFocused=onFocused) {_ ->
            Row(Modifier.align(Alignment.CenterStart).padding(start=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.AccountCircle,null,Modifier.size(24.dp))
                if(expanded) Text(account?.name?.substringBefore(' ') ?: "Profile",fontSize=14.sp,maxLines=1)
            }
        }
    }
    }
}

@Composable
internal fun EchoCinemaSettings(nav:TvNav,onBack:()->Unit,open:(String)->Unit) {
    EchoTvSettingsPage("Settings","Make this space yours.",onBack) {
        val rows=listOf("Appearance" to Icons.Rounded.Palette,"Playback" to Icons.Rounded.PlayCircle,"Night mode" to Icons.Rounded.NightsStay,"Devices" to Icons.Rounded.Devices,"Accounts" to Icons.Rounded.Person,"Downloads" to Icons.Rounded.Download,"About" to Icons.Rounded.Info)
        rows.forEach {(name,icon)->item {TvRowButton(name,{open(name)},Modifier.safeSides(),icon=icon,value="›",entryFocus=name=="Appearance",focusKey="settings:$name")}}
    }
}
