package com.opentune.data.profile

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.opentune.data.account.AccountStore
import com.opentune.data.history.History
import com.opentune.data.library.LibraryStore
import com.opentune.data.settings.AppSettings
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EchoProfile(val key:String="guest",val nickname:String="",val welcomed:Boolean=false)

/** Account ownership is local and independent of release versions or display names. */
object EchoProfiles {
 private var app:Context?=null
 private var prefs:SharedPreferences?=null
 private var activeKey:String?=null
 private val _state=MutableStateFlow(EchoProfile())
 val state=_state.asStateFlow()
 val initialized:Boolean get()=app!=null
 private fun token(value:String)=MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString(""){"%02x".format(it)}
 @Synchronized fun init(context:Context){
  if(app!=null)return
  app=context.applicationContext;prefs=context.getSharedPreferences("echo-profiles",0)
  val existed=AccountStore.signedIn.value||History.records.value.isNotEmpty()||LibraryStore.liked.value.isNotEmpty()||LibraryStore.playlists.value.isNotEmpty()
  if(existed&&!prefs!!.contains("welcomed"))prefs!!.edit().putBoolean("welcomed",true).commit()
  val a=AccountStore.accounts.value.firstOrNull{it.active}
  activate(a?.id,a?.email,AccountStore.sessionIdentity.value?.split('|')?.getOrNull(1))
 }
 @Synchronized fun activate(id:String?,email:String?=null,channel:String?=null){
  val context=app?:return;val p=prefs?:return
  val identity=if(id==null)"guest" else "$id|${channel.orEmpty()}"
  var key=if(id==null)"guest" else token(identity)
  if(!email.isNullOrBlank()){
   val alias="email:"+token(email.trim().lowercase()+"|"+channel.orEmpty())
   key=p.getString(alias,null)?:key
   p.edit().putString(alias,key).commit()
  }
  if(activeKey==key)return
  History.saveProfileNow();LibraryStore.saveProfileNow();AppSettings.flush()
  val scoped=ProfileContext(context,key)
  // The existing library belongs to exactly one profile; retain the original files as a backup.
  if(!p.getBoolean("legacyClaimed",false)){
   try {
   scoped.filesDir.mkdirs()
   listOf("history.json","library.json").forEach{name->val old=File(context.filesDir,name);if(old.isFile&&!File(scoped.filesDir,name).exists())old.copyTo(File(scoped.filesDir,name))}
   val old=context.getSharedPreferences("settings",0)
   val edit=scoped.getSharedPreferences("settings",0).edit()
   old.all.forEach{(k,v)->when(v){is String->edit.putString(k,v);is Boolean->edit.putBoolean(k,v);is Int->edit.putInt(k,v);is Long->edit.putLong(k,v);is Float->edit.putFloat(k,v)}};edit.commit()
   val nick=context.getSharedPreferences("echo-personal",0).getString("nickname",null)
   if(!nick.isNullOrBlank())p.edit().putString("nickname:$key",nick.take(40)).commit()
   check(p.edit().putBoolean("legacyClaimed",true).commit())
   }catch(e:Exception){com.opentune.data.DebugLog.w("EchoProfiles","Could not migrate the existing profile; keeping its original library",e);return}
  }
  History.init(scoped);LibraryStore.init(scoped);AppSettings.init(scoped);activeKey=key
  if(p.getBoolean("welcomed",false))AppSettings.updateUi{it.copy(welcome=com.opentune.data.settings.WelcomeState.SEEN)}
  p.edit().putString("active",key).commit()
  _state.value=EchoProfile(key,p.getString("nickname:$key","").orEmpty(),p.getBoolean("welcomed",false))
 }
 fun nickname(value:String){val p=prefs?:return;val clean=value.trim().take(40);p.edit().putString("nickname:${_state.value.key}",clean).apply();_state.value=_state.value.copy(nickname=clean)}
 fun finishWelcome(){prefs?.edit()?.putBoolean("welcomed",true)?.apply();_state.value=_state.value.copy(welcomed=true)}
 fun name(accountName:String?)=_state.value.nickname.ifBlank{accountName?.takeIf{it.isNotBlank()}?:"Your ECHO"}
 private class ProfileContext(base:Context,private val owner:String):ContextWrapper(base){
  override fun getFilesDir()=File(baseContext.filesDir,"echo-profiles/$owner").apply{mkdirs()}
  override fun getSharedPreferences(name:String,mode:Int):SharedPreferences=baseContext.getSharedPreferences("echo-profile-$owner-$name",mode)
 }
}
