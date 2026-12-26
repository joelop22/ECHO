package com.opentune.tv
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.opentune.data.account.AccountStore
import com.opentune.data.profile.EchoProfiles
@Composable
internal fun EchoTvWelcome(){
 val signed by AccountStore.signedIn.collectAsState()
 var signing by remember {mutableStateOf(false)}
 var name by remember {mutableStateOf(EchoProfiles.state.value.nickname)}
 LaunchedEffect(signed){if(signed)EchoProfiles.finishWelcome()}
 BackHandler(enabled=signing){signing=false}
 if(signing){EchoTvSignInPanel {signing=false};return}
 EchoTvSceneFocus("welcome")
 Column(Modifier.fillMaxSize().safeSides().padding(vertical=28.dp),verticalArrangement=Arrangement.spacedBy(18.dp,Alignment.CenterVertically),horizontalAlignment=Alignment.CenterHorizontally){
  EchoTvBrand(showWordmark=true)
  Text("Your sound. Your space.",style=TvType.Display)
  Text("Sign in to bring your YouTube Music library to this TV.",style=TvType.Title,color=TvColors.TextDim)
  TvTextField(name,{name=it.take(40)},"Your name (optional)",Modifier.widthIn(max=420.dp))
  TvPillButton("Sign in",{EchoProfiles.nickname(name);signing=true},primary=true,entryFocus=true)
  TvPillButton("Continue without an account",{EchoProfiles.nickname(name);EchoProfiles.finishWelcome()})
 }
}
