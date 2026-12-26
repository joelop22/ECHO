#!/usr/bin/env python3
"""The final overlay: account ownership, welcome and time-of-day Home playlists."""
from pathlib import Path
import sys
root=Path(sys.argv[1])
def edit(path,old,new):
 p=root/path;s=p.read_text()
 if new in s:return
 if old not in s:
  raise SystemExit(f'Personal Daymix anchor missing: {path}: {old[:90]}')
 p.write_text(s.replace(old,new,1))
def append(path,text):
 p=root/path;s=p.read_text()
 if text.strip() not in s:p.write_text(s+'\n'+text)
# Save collectors are replaced, never accumulated, when a profile changes.
for path,anchor in [('core/src/main/java/com/opentune/data/history/History.kt','        val f = File(context.filesDir, "history.json")'),('core/src/main/java/com/opentune/data/library/LibraryStore.kt','        val f = com.opentune.data.SavedFile(File(context.filesDir, "library.json"), "LibraryStore").also { saved = it }')]:
 edit(path,'    @OptIn(FlowPreview::class)\n    fun init(context: Context) {','    private var profileSaveJob: kotlinx.coroutines.Job? = null\n    @Synchronized\n    @OptIn(FlowPreview::class)\n    fun init(context: Context) {\n        profileSaveJob?.cancel()\n        flush()')
 edit(path,'        scope.launch {\n            '+('_records' if '/history/' in path else 'doc')+'.drop(1)', '        profileSaveJob = scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {\n            '+('_records' if '/history/' in path else 'doc')+'.drop(1)')
for anchor in ['    fun init(context: Context) {','    private fun persistNow() {','    fun flush() {']:
 edit('core/src/main/java/com/opentune/data/settings/AppSettings.kt',anchor,'    @Synchronized\n'+anchor)
edit('core/src/main/java/com/opentune/data/Core.kt','        AccountStore.init(app, KeystoreSealer("opentune.account.session"))','        AccountStore.init(app, KeystoreSealer("opentune.account.session"))\n        com.opentune.data.profile.EchoProfiles.init(app)')
account='core/src/main/java/com/opentune/data/account/AccountStore.kt'
edit(account,'        val id = UUID.randomUUID().toString()','        val id = UUID.randomUUID().toString()\n        com.opentune.data.profile.EchoProfiles.activate(id)')
edit(account,'        val a = saved.firstOrNull { it.id == activeId && hasSession(it.cookie) }','        val a = saved.firstOrNull { it.id == activeId && hasSession(it.cookie) }\n        com.opentune.data.profile.EchoProfiles.activate(a?.id,a?.email,a?.pageId)')
edit(account,'                    _account.value = a','                    val stored=saved.firstOrNull {it.id==target}\n                    com.opentune.data.profile.EchoProfiles.activate(target,a.email,stored?.pageId)\n                    _account.value = a')
edit('core/src/main/java/com/opentune/data/Welcome.kt','    fun finish() = AppSettings.updateUi { it.copy(welcome = WelcomeState.SEEN) }','    fun finish() { com.opentune.data.profile.EchoProfiles.finishWelcome(); AppSettings.updateUi { it.copy(welcome = WelcomeState.SEEN) } }')
# Phone: keep the same card shape; only replace the selected contents and explicit Play action.
phone='app/src/main/java/com/opentune/ui/EchoHome.kt'
edit(phone,'    val account by AccountStore.account.collectAsState()','    val account by AccountStore.account.collectAsState()\n    val echoProfile by com.opentune.data.profile.EchoProfiles.state.collectAsState()\n    val liked by LibraryStore.liked.collectAsState()\n    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }\n    LaunchedEffect(Unit) { while(true) {clock=System.currentTimeMillis();kotlinx.coroutines.delay(15_000)} }\n    val period=com.opentune.data.daymix.DaymixEngine.period(clock)')
edit(phone,'    val hero=EchoHomeChoices.pick(candidates,selected,seed)\n    LaunchedEffect(hero?.id) {selected=hero?.id}', '''    var sourceSongs by remember(accountKey,period.stamp) {mutableStateOf(emptyList<com.opentune.data.model.Song>())}
    val sourceChoice=EchoHomeChoices.pick(candidates,null,(echoProfile.key+period.stamp).hashCode().toLong())
    LaunchedEffect(accountKey,period.stamp,sourceChoice?.id) {
        sourceSongs=sourceChoice?.songs.orEmpty()
        if(sourceSongs.isEmpty()) sourceChoice?.item?.browseId?.let {id->
            try { sourceSongs=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {MusicRepository.daymixSongs(id)} }
            catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){}
        }
    }
    val nativeMix=remember(echoProfile.key,period.stamp,liked,playlists,records,sourceSongs,sourceChoice?.title) {
        com.opentune.data.daymix.NativeDaymix.build(liked,playlists,records,sourceSongs,echoProfile.key,clock,sourceChoice?.title.orEmpty())
    }
    val refreshAt=remember(period.stamp){java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(period.nextAt))}
    val hero=EchoHomeChoice("daymix:${period.stamp}",nativeMix.mix.title,nativeMix.mix.subtitle+" · Refreshes $refreshAt",nativeMix.songs.firstOrNull()?.thumbnailUrl,songs=nativeMix.songs)
''')
edit(phone,'    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)','    val hour = java.util.Calendar.getInstance().apply {timeInMillis=clock}.get(java.util.Calendar.HOUR_OF_DAY)')
edit(phone,'${account?.name?.substringBefore(\' \')?.takeIf { it.isNotBlank() } ?: "your space"}','${com.opentune.data.profile.EchoProfiles.name(account?.name).let {if(it=="Your ECHO") "your space" else it.substringBefore(\' \')}}')
edit(phone,'if(accountKey!=previousAccount) {previousAccount=accountKey;MusicRepository.refreshHomeRecommendations();loader.reload(keepContent=true)}','if(accountKey!=previousAccount) {previousAccount=accountKey;MusicRepository.refreshHomeRecommendations();loader.reload(keepContent=false)}')
edit(account,'        _listeningAs.value = null\n        // Verdicts', '        _listeningAs.value = null\n        _sessionIdentity.value = "$id||"\n        // Verdicts')
# Desktop source hooks are supplied by the profile and daymix modules.
edit('web/app/src/extension/useYtAuth.ts',"import { useMutation, useQuery } from '@tanstack/react-query';","import { activateProfile } from '@/echo/profileRuntime';\nimport { useMutation, useQuery } from '@tanstack/react-query';")
edit('web/app/src/extension/useYtAuth.ts','function adopt(state: YtAuthState): void {','function adopt(state: YtAuthState): void {\n  activateProfile(identityOf(state));')
edit('web/app/src/shell/AppShell.tsx',"import { EchoLiquidFeel } from '@/echo/design';","import { EchoLiquidFeel } from '@/echo/design';\nimport { EchoWelcome } from '@/echo/Welcome';")
edit('web/app/src/shell/AppShell.tsx','        <EchoLiquidFeel />','        <EchoLiquidFeel /><EchoWelcome />')
if (root/'tv/src/main/java/com/opentune/tv/TvRoot.kt').exists():
 edit('tv/src/main/java/com/opentune/tv/TvRoot.kt','    val stack = remember { mutableStateListOf<Dest>(Dest.Home) }','    val profile by com.opentune.data.profile.EchoProfiles.state.collectAsState()\n    if(com.opentune.data.profile.EchoProfiles.initialized && !profile.welcomed) {EchoTvWelcome();return}\n    val stack = remember { mutableStateListOf<Dest>(Dest.Home) }')
# Profile-owned browser stores and recommendation caches; no playback action runs here.
for path in ['web/app/src/state/appearance.ts']:
 edit(path,"import { create } from 'zustand';","import { create } from 'zustand';\nimport {profileKey,onProfileChange} from '@/echo/profileStorage';")
 edit(path,'localStorage.getItem(KEY)','localStorage.getItem(profileKey(KEY))')
 edit(path,'localStorage.setItem(KEY,','localStorage.setItem(profileKey(KEY),')
 append(path,'onProfileChange(()=>useAppearance.setState(read()));')
edit('web/app/src/reco/storage.ts','export function readStored(key: string): unknown {',"import {profileKey} from '@/echo/profileStorage';\nexport function readStored(key: string): unknown {")
edit('web/app/src/reco/storage.ts','localStorage.getItem(`opentune:reco:${key}`)','localStorage.getItem(profileKey(`opentune:reco:${key}`))')
edit('web/app/src/reco/storage.ts','localStorage.setItem(`opentune:reco:${key}`,','localStorage.setItem(profileKey(`opentune:reco:${key}`),')
for path in ['listenLog','habits','tasteModel','traits','playlistListens','session']:
 p='web/app/src/reco/'+path+'.ts'
 if "from '@/echo/profileStorage'" not in (root/p).read_text():
  (root/p).write_text("import {beforeProfileChange,onProfileChange} from '@/echo/profileStorage';\n"+(root/p).read_text())
 if path=='listenLog':append(p,"beforeProfileChange(()=>{ListenLog.flush();if(liked)writeStored(LIKED_KEY,Object.fromEntries(liked));});\nonProfileChange(()=>{records=null;liked=null;likedView=null;});")
 elif path=='habits':append(p,'onProfileChange(()=>{rates=null;});')
 elif path=='tasteModel':append(p,'onProfileChange(()=>{weights=null;});')
 elif path=='traits':append(p,'onProfileChange(()=>{loaded=null;SongTraitStore.version++;});')
 elif path=='playlistListens':append(p,'onProfileChange(()=>{lists=null;});')
 else:append(p,'onProfileChange(()=>ListeningSession.clear());')
edit('web/app/src/playback/listens.ts',"import type { InfiniteData } from '@tanstack/react-query';","import {beforeProfileChange,profileOwner} from '@/echo/profileStorage';\nimport type { InfiniteData } from '@tanstack/react-query';")
edit('web/app/src/playback/listens.ts','  const leave = () => {','  const stopProfileListen=beforeProfileChange(()=>{const heard=clock.finish();if(heard&&heard.heardMs>=1000&&!inParty())ListenLog.add(recordOf(heard));ListenLog.flush();});\n  const leave = () => {')
edit('web/app/src/playback/listens.ts','    offPlayer();','    stopProfileListen();\n    offPlayer();')

for path,doc in [('core/src/main/java/com/opentune/data/history/History.kt','json.encodeToString(serializer, _records.value)'),('core/src/main/java/com/opentune/data/library/LibraryStore.kt','json.encodeToString(LibraryDocument.serializer(), doc.value)')]:
 append(path,'') if False else None
 edit(path,'    fun flush() { saved?.flushIfDirty { '+doc+' } }','    fun flush() { saved?.flushIfDirty { '+doc+' } }\n    fun saveProfileNow() { saved?.dirty=true; flush() }')

edit('web/app/src/playback/listens.ts','    if (finished && !inParty()) setTimeout(() => learn(finished), 0);','    const owner=profileOwner();\n    if (finished && !inParty()) setTimeout(() => {if(owner===profileOwner())learn(finished);}, 0);')

# A Home recommendation must never page through a multi-thousand-song library.
edit('core/src/main/java/com/opentune/data/MusicRepository.kt','    suspend fun collection(browseId: String, onPage: ((Collection) -> Unit)? = null): Collection = io {','''    /** The first page only, for Home's small recommendation pool; no continuations or library writes. */
    suspend fun daymixSongs(browseId: String): List<Song> = io {
        val response = try { Innertube.browse(browseId) }
        catch(e: kotlinx.coroutines.CancellationException) { throw e }
        catch(e: Exception) {
            val mixId=browseId.removePrefix("VL").takeIf {it.startsWith("RD")}
            if(mixId!=null) return@io mixCollection(browseId,mixId)?.songs?.take(100).orEmpty()
            throw e
        }
        val header=InnertubeParser.parseBrowseHeader(response)
        val page=InnertubeParser.parsePlaylistShelf(response)
        val tracks=page?.songs?.takeIf {it.isNotEmpty()} ?: InnertubeParser.collectSongsDeep(response)
        ContentFilter.songs(tracks.distinctBy {it.videoId}.take(100).map {song->
            if(song.thumbnailUrl==null) song.copy(thumbnailUrl=header?.thumbnailUrl) else song
        })
    }

    suspend fun collection(browseId: String, onPage: ((Collection) -> Unit)? = null): Collection = io {''')
edit('web/scripts/prepare-fixtures.mjs',''' const response=await fetch(upstream+entry.path,{signal:AbortSignal.timeout(30000)});
 if(!response.ok)throw new Error('Could not fetch pinned test fixture '+entry.path);''',''' let response;
 for(let attempt=0;attempt<4;attempt++){
  try {response=await fetch(upstream+entry.path,{signal:AbortSignal.timeout(30000)});if(response.ok)break;}
  catch(error){if(attempt===3)throw error;}
  if(attempt<3)await new Promise(resolve=>setTimeout(resolve,500*2**attempt));
 }
 if(!response?.ok)throw new Error('Could not fetch pinned test fixture '+entry.path);''')
