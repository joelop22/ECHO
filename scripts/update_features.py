"""ECHO release feed, automatic downloads and native install handoff for all three editions."""
from pathlib import Path
import json,os,subprocess,sys
r=Path(sys.argv[1]);here=Path(__file__).resolve().parents[1]
version=os.environ.get('ECHO_VERSION','0.7.0');code=int(os.environ.get('ECHO_VERSION_CODE','1000'))
assert __import__('re').fullmatch(r'\d+\.\d+\.\d+',version) and 20<=code<2100000000

def edit(path,old,new):
 p=r/path;s=p.read_text();assert old in s,(path,old[:70]);p.write_text(s.replace(old,new,1))
def original(path):
 return subprocess.check_output(['git','-C',str(r),'show',f'af9ea0b06671903f01df0b51da3c4b432fc756fd:{path}'],text=True).replace('NepTune','ECHO')
# Restore the existing downloader/installer; replace its upstream feed and require APK verification.
p='core/src/main/java/com/opentune/data/UpdateCheck.kt';s=original(p).replace('justshivv/Opentune','joelop22/ECHO')
s=s.replace('    private const val AUTO_EVERY_MS', '    internal var television = false\n    private const val AUTO_EVERY_MS',1)
s=s.replace('        val abis = Build.SUPPORTED_ABIS.toList()', '        val abis = Build.SUPPORTED_ABIS.toList()',1)
s=s.replace('        if (isNewer(release.version, BuildConfig.VERSION_NAME))', '        if (release.apk == null || release.sums == null) Result.NoReleases else if (isNewer(release.version, BuildConfig.VERSION_NAME))',1)
s=s.replace('        val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)', '''        television = context.packageName.endsWith(".tv")
        val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("echoFeedV1", false)) { prefs.edit { clear(); putBoolean("echoFeedV1", true) }; Updater.deleteCached(context) }''',1)
s=s.replace('        val name = "ECHO-v$version-$abi.apk"', '        if (!finalUrl.startsWith("$RELEASES_PAGE/tag/")) return null\n        val name = if (television) "ECHO-TV-$version.apk" else "ECHO-$version-android.apk"',1)
s=s.replace('        val apks = assets.filter { it.name.endsWith(".apk") }\n        val apk = abis.firstNotNullOfOrNull { abi -> apks.firstOrNull { it.name.endsWith("-$abi.apk") } }\n            ?: apks.firstOrNull { it.name.endsWith("-universal.apk") }', '''        if (!Regex("[0-9]+[.][0-9]+[.][0-9]+").matches(tag)) return null
        val expected = if (television) "ECHO-TV-$tag.apk" else "ECHO-$tag-android.apk"
        val apk = assets.firstOrNull { it.name == expected && it.url.startsWith("$DOWNLOADS/v$tag/") }''',1)
s=s.replace('sums = assets.firstOrNull { it.name.startsWith("SHA256SUMS") }','sums = assets.firstOrNull { it.name == "SHA256SUMS.txt" && it.url.startsWith("$DOWNLOADS/v$tag/") }',1)
s=s.replace('        val request = PeriodicWorkRequestBuilder<Worker>(12, TimeUnit.HOURS)', '        val request = PeriodicWorkRequestBuilder<Worker>(6, TimeUnit.HOURS)',1)
s=s.replace('.setInitialDelay(2, TimeUnit.HOURS)', '.setInitialDelay(15, TimeUnit.MINUTES)',1)
s=s.replace('        work.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)', '''        work.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        val first = androidx.work.OneTimeWorkRequestBuilder<Worker>()
            .setInitialDelay(20, TimeUnit.SECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        work.enqueueUniqueWork("echo-update-start", androidx.work.ExistingWorkPolicy.KEEP, first)''',1)
s=s.replace('            if (release.version != before) {', '''            try { EchoAutoUpdate.prepare(applicationContext, release) }
            catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
            catch (_: Exception) { return androidx.work.ListenableWorker.Result.retry() }
            if (release.version != before) {''',1)
(r/p).write_text(s)
p='core/src/main/java/com/opentune/data/Updater.kt';s=original(p)
a=s.index('    private val VERSION_IN_NAME');b=s.index('\n\n',a)
s=s[:a]+'''    private val VERSION_IN_NAME = Regex("""^ECHO-(?:TV-)?([0-9]+\\.[0-9]+\\.[0-9]+)(?:-android)?\\.apk$""")'''+s[b:]
s=s.replace('        val apk = release.apk ?: throw IOException("This release has no APK for this phone")', '''        val apk = release.apk ?: throw IOException("This ECHO release has no APK for this device")
        if (!apk.url.startsWith("https://github.com/joelop22/ECHO/releases/download/v${release.version}/") || versionOf(apk.name) != release.version || release.sums == null) throw IOException("This is not a verified ECHO update")
        val expectedName = if(context.packageName.endsWith(".tv")) "ECHO-TV-${release.version}.apk" else "ECHO-${release.version}-android.apk"
        if (apk.name != expectedName) throw IOException("This ECHO update is for another edition")''',1)
s=s.replace('            if (listed == null || listed.equals(sha256(target), ignoreCase = true)) {', '            if (listed != null && listed.equals(sha256(target), ignoreCase = true)) {\n                verifyPackage(context, target)',1)
s=s.replace('            if (listed != null && !listed.equals(actual, ignoreCase = true)) {', '            if (listed == null || !listed.equals(actual, ignoreCase = true)) {',1)
s=s.replace('        if (!part.renameTo(target))', '        verifyPackage(context, part)\n        if (!part.renameTo(target))',1)
s=s.replace('    fun install(context: Context, apk: File) {', '''    @Suppress("DEPRECATION")
    internal fun verifyPackage(context: Context, apk: File) {
        val pm = context.packageManager
        val flags = if(Build.VERSION.SDK_INT >= 28) android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES else android.content.pm.PackageManager.GET_SIGNATURES
        val archive = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: throw IOException("Invalid ECHO APK")
        val installed = pm.getPackageInfo(context.packageName, flags)
        if(archive.packageName != context.packageName) throw IOException("Update belongs to another app")
        val next = if(Build.VERSION.SDK_INT >= 28) archive.longVersionCode else archive.versionCode.toLong()
        val current = if(Build.VERSION.SDK_INT >= 28) installed.longVersionCode else installed.versionCode.toLong()
        if(next <= current) throw IOException("Update is not newer than installed ECHO")
        val a = if(Build.VERSION.SDK_INT >= 28) archive.signingInfo?.apkContentsSigners else archive.signatures
        val b = if(Build.VERSION.SDK_INT >= 28) installed.signingInfo?.apkContentsSigners else installed.signatures
        if(a.isNullOrEmpty() || b.isNullOrEmpty() || a.toSet() != b.toSet()) throw IOException("The update signing key does not match ECHO. Keep the installed app; do not uninstall it.")
    }

    fun install(context: Context, apk: File) {
        verifyPackage(context, apk)''',1)
s=s.replace('"This update is signed differently from the installed app. Uninstall ECHO, then install the update."','"This update cannot replace the installed ECHO. Keep your app and data and try a compatible release."')
(r/p).write_text(s)
edit('core/src/main/java/com/opentune/data/Core.kt','        com.opentune.data.UpdateCheck.init(app)','        com.opentune.data.EchoAutoUpdate.init(app)\n        com.opentune.data.UpdateCheck.init(app)\n        com.opentune.data.UpdateCheck.schedule(app)')
edit('core/src/main/java/com/opentune/playback/PlayerConnection.kt','class PlayerConnection(private val context: Context) {','class PlayerConnection(private val context: Context) {\n    init { com.opentune.data.EchoAutoUpdate.playbackBusy = { isPlaying.value } }')
# Both editions need the install receiver and the standard Android self-update permissions.
for module in ('app','tv'):
 p=r/f'{module}/src/main/AndroidManifest.xml';s=p.read_text()
 for perm in ('REQUEST_INSTALL_PACKAGES','UPDATE_PACKAGES_WITHOUT_USER_ACTION'):
  if f'android.permission.{perm}' not in s:s=s.replace('    <application',f'    <uses-permission android:name="android.permission.{perm}" />\n    <application',1)
 if '.data.Updater$StatusReceiver' not in s:s=s.replace('</application>','<receiver android:name="com.opentune.data.Updater$StatusReceiver" android:exported="false" />\n    </application>')
 p.write_text(s)
# Preferences alongside the existing phone update controls.
p=r/'app/src/main/java/com/opentune/ui/settings/SettingsScreen.kt';s=p.read_text();s=s.replace('    val pendingUpdate by UpdateCheck.pending.collectAsState()', '    val pendingUpdate by UpdateCheck.pending.collectAsState()\n    val echoUpdates by com.opentune.data.EchoAutoUpdate.options.collectAsState()\n    val echoUpdateStatus by com.opentune.data.EchoAutoUpdate.status.collectAsState()',1)
a='                Entry("Count this phone in usage numbers",';assert a in s
s=s.replace(a,'''                Entry("Download updates automatically", "updates background download") {
                    ToggleRow("Download updates automatically", echoUpdates.download, { v -> com.opentune.data.EchoAutoUpdate.update(context) { it.copy(download = v) } }, summary = echoUpdateStatus, icon = ImageVector.vectorResource(AppIcons.Update))
                },
                Entry("Wi-Fi only updates", "updates wifi unmetered") {
                    ToggleRow("Wi-Fi / unmetered updates only", echoUpdates.wifiOnly, { v -> com.opentune.data.EchoAutoUpdate.update(context) { it.copy(wifiOnly = v) } }, summary = "Automatic downloads wait for Wi-Fi or unmetered Ethernet", icon = ImageVector.vectorResource(AppIcons.Autorenew))
                },
                Entry("Install updates while idle", "updates automatic install") {
                    ToggleRow("Install updates while idle", echoUpdates.installIdle, { v -> com.opentune.data.EchoAutoUpdate.update(context) { it.copy(installIdle = v) } }, summary = "Only while ECHO is open and music has stopped. Android may ask for confirmation.", icon = ImageVector.vectorResource(AppIcons.Update))
                },
'''+a,1);p.write_text(s)
# Runtime versions are shared by all build targets in one release.
for module in ('app','tv'):
 p=r/f'{module}/build.gradle.kts';s=p.read_text();s=__import__('re').sub(r'(?m)^(        )versionCode = \d+',rf'\1versionCode = {code}',s,count=1);s=__import__('re').sub(r'(?m)^(        )versionName = "[^"]+"',rf'\1versionName = "{version}"',s,count=1);p.write_text(s)
p=r/'web/desktop/package.json';d=json.loads(p.read_text());d['version']=version;p.write_text(json.dumps(d,indent=2)+'\n')
p=r/'web/app/src/pages/EchoSettingsPage.tsx';s=p.read_text().replace('Version 0.6.3',f'Version {version}');s=s.replace('<EchoHeader title="About ECHO" back/>','<EchoHeader title="About ECHO" back/><EchoUpdateSettings/>',1);s="import { EchoUpdateSettings } from '@/echo/EchoUpdateSettings';\n"+s;p.write_text(s)
# TV profile uses the same preferences/downloads as phone, with D-pad controls.
p=r/'tv/src/main/java/com/opentune/tv/EchoTvProfile.kt';s=p.read_text();s=s.replace('    when(page) {','    when(page) {\n        "Updates" -> { EchoTvUpdates {page="Profile"};return }',1);s=s.replace('"About" to Icons.Rounded.Info','"Updates" to Icons.Rounded.SystemUpdate,"About" to Icons.Rounded.Info',1);p.write_text(s)
# Re-enable the existing signature-verified desktop updater for ECHO assets only.
p='web/desktop/src/main/updates.ts';s=(r/p).read_text().replace('justshivv/Opentune','joelop22/ECHO')
s=s.replace("return pick(`-win-${host.arch}.exe`, 'run');", "return pick(`-${host.arch}.exe`, 'run') ?? pick(`-win-${host.arch}.exe`, 'run');",1)
s=s.replace("import { createWriteStream,","import { createReadStream, createWriteStream,",1)
s=s.replace("private ready: Ready | null = null;", "private ready: Ready | null = null;\n  private staged: string | null = null;")
s=s.replace("get(): { auto: boolean }; set(change: { auto: boolean })", "get(): { auto: boolean; downloadAuto?: boolean; wifiOnly?: boolean; installOnQuit?: boolean }; set(change: Partial<{auto:boolean;downloadAuto:boolean;wifiOnly:boolean;installOnQuit:boolean}>)")
s=s.replace('  now?: () => number;', '  now?: () => number;\n  canAutoDownload?: () => Promise<boolean>;')
s=s.replace("this.state = { current: deps.version, auto: deps.settings.get().auto, step: 'idle' };", "this.state = { current: deps.version, ...{downloadAuto:true,wifiOnly:true,installOnQuit:true,...deps.settings.get()}, step: 'idle' };")
s=s.replace('      void this.check().finally(() => this.schedule(AUTO_EVERY_MS));', '''      void this.check().then(async state=>{
        if(state.step==='available' && state.installable && state.downloadAuto) {
          if(state.wifiOnly && !(await this.deps.canAutoDownload?.())) {this.set({note:'Update ready to download; waiting for an unmetered connection.'});return;}
          await this.downloadUpdate();
        }
      }).catch(()=>{}).finally(() => this.schedule(AUTO_EVERY_MS));''',1)
s=s.replace('    const base = { current: this.state.current, auto: this.state.auto };', '    const base = { current: this.state.current, auto: this.state.auto, downloadAuto:this.state.downloadAuto, wifiOnly:this.state.wifiOnly, installOnQuit:this.state.installOnQuit };',1)
s=s.replace('  stop(): void {', '''  setOptions(change: Partial<{downloadAuto:boolean;wifiOnly:boolean;installOnQuit:boolean}>): DesktopUpdateState {
    this.deps.settings.set(change);return this.set(change);
  }
  downloadUpdate(): Promise<DesktopUpdateState> {
    if(this.busy)return this.busy;
    this.busy=this.fetchAndInstall(false).finally(()=>{this.busy=null;});return this.busy;
  }
  stop(): void {''',1)
s=s.replace('    this.set({ step: \'checking\' });', '    if(previous.step===\'ready\' || previous.step===\'downloading\')return previous;\n    this.set({ step: \'checking\' });',1)
s=s.replace('  private async fetchAndInstall(): Promise<DesktopUpdateState> {','''  private async fetchAndInstall(apply=true): Promise<DesktopUpdateState> {''',1)
s=s.replace("    if (!ready || this.state.step !== 'available' || !this.state.installable)","    if (!ready || !['available','ready'].includes(this.state.step) || !this.state.installable)",1)
s=s.replace("    const offer = this.state;\n    this.set({ step: 'downloading'", """    const offer = this.state;
    if(apply && this.staged){
      try {
      const digest=createHash('sha256');
      for await(const chunk of createReadStream(this.staged))digest.update(chunk);
      const hash=digest.digest('hex');
      if(hash!==ready.sha256){this.staged=null;return this.set({...offer,step:'available',note:'The staged update changed; download it again.'});}
      const note=await this.deps.install(this.staged,ready.kind);this.staged=null;
      return this.set({...offer,step:'opened',note},true);
      } catch(error) {this.staged=null;return this.set({...offer,step:'available',note:error instanceof Error?error.message:'Download the update again.'},true);}
    }
    this.set({ step: 'downloading'""",1)
s=s.replace('      const note = await this.deps.install(file, ready.kind);', "      if(!apply){this.staged=file;return this.set({...offer,step:'ready',received:undefined,note:'Downloaded and verified. Installs when ECHO closes.'},true);}\n      const note = await this.deps.install(file, ready.kind);",1)
s=s.replace("    if (!picked) throw new Error(","    if (picked && !picked.asset.name.includes(latest)) throw new Error('The installer version does not match this release.');\n    if (!picked) throw new Error(",1)
s=s.replace('    out.end();\n    await done;', "    out.end();\n    await done;\n    if(asset.size>0 && received!==asset.size)throw new Error('The update download was incomplete');",1)
(r/p).write_text(s)
p='web/shared/src/bridge/protocol.ts';s=(r/p).read_text();s=s.replace("step: 'idle' | 'checking' | 'current' | 'available' | 'downloading' | 'opened' | 'failed';", "step: 'idle' | 'checking' | 'current' | 'available' | 'downloading' | 'ready' | 'opened' | 'failed';\n  downloadAuto?: boolean;wifiOnly?: boolean;installOnQuit?: boolean;",1)
s=s.replace("  'desktop.setAutoUpdate':", "  'desktop.downloadUpdate': { params: Record<string, never>; result: DesktopUpdateState };\n  'desktop.updateOptions': {params: Partial<{downloadAuto:boolean;wifiOnly:boolean;installOnQuit:boolean}>;result:DesktopUpdateState};\n  'desktop.setAutoUpdate':",1);(r/p).write_text(s)
p='web/desktop/src/main/bridge.ts';s=(r/p).read_text().replace("'lastfm', 'telegram'","'lastfm', 'desktop.update', 'telegram'")
s=s.replace("throw coded('unsupported', 'Use ECHO releases to update this personal build.');",'return this.deps.updater.install();',1)
s=s.replace("      case 'desktop.update':", """      case 'desktop.downloadUpdate': return this.deps.updater.downloadUpdate();
      case 'desktop.updateOptions': {
        const update: Partial<{downloadAuto:boolean;wifiOnly:boolean;installOnQuit:boolean}>={};
        for(const key of ['downloadAuto','wifiOnly','installOnQuit'] as const){if(typeof params[key]==='boolean')update[key]=params[key];}
        return this.deps.updater.setOptions(update);
      }
      case 'desktop.update':""",1);(r/p).write_text(s)
p='web/desktop/src/main/index.ts';s=(r/p).read_text();s="import { unmeteredNetwork } from './updateNetwork.ts';\n"+s
s=s.replace("new JsonStore(join(data, 'updates.json'), { auto: false })", "new JsonStore(join(data, 'echo-updates-v1.json'), {auto:true,downloadAuto:true,wifiOnly:true,installOnQuit:true})",1)
s=s.replace('      install: installUpdate,', '      install: installUpdate,\n      canAutoDownload: unmeteredNetwork,',1)
s=s.replace('    // Personal ECHO builds do not install upstream releases.', '''    if(app.isPackaged)updater.start();
    let applyingUpdate=false;
    app.on('before-quit',event=>{
      if(applyingUpdate || updater.current.step!=='ready' || !updater.current.installOnQuit)return;
      event.preventDefault();applyingUpdate=true;
      void updater.install().catch(()=>{}).finally(()=>app.quit());
    });''',1)
s=s.replace("spawn(file, [], { detached: true, stdio: 'ignore' })", "spawn(file, ['/S','--updated',...(quitting?[]:['--force-run'])], { detached: true, stdio: 'ignore' })",1);(r/p).write_text(s)
p='web/app/src/desktop/updates.ts';s=(r/p).read_text();s=s.replace("type UpdateCall = ","type UpdateCall = {method:'desktop.downloadUpdate'} | {method:'desktop.updateOptions';downloadAuto?:boolean;wifiOnly?:boolean;installOnQuit?:boolean} | ",1)
s=s.replace("return call.method === 'desktop.setAutoUpdate' ?", "return call.method==='desktop.updateOptions' ? bridge.call(call.method,{downloadAuto:call.downloadAuto,wifiOnly:call.wifiOnly,installOnQuit:call.installOnQuit}) : call.method === 'desktop.setAutoUpdate' ?",1)
s=s.replace("    case 'opened':", "    case 'ready': return 'Update downloaded — ready to install';\n    case 'opened':",1);(r/p).write_text(s)
p='web/app/src/shell/AppShell.tsx';s=(r/p).read_text().replace('  // Personal releases are updated manually.','  useUpdateAnnouncer();',1);(r/p).write_text(s)
p=r/'web/app/src/styles/echo-refined.css';p.write_text(p.read_text()+'\n.echo-update-settings {padding:24px;border-radius:24px;margin:20px 0}.echo-update-settings>p {font-size:13px;color:#a6babe;margin-top:12px}\n')
print(f'ECHO {version}: signed desktop releases, phone/TV updates and local download preferences prepared')

# Standalone builds also use the committed ECHO public verification key.
p=here/'keys/echo-update-ed25519.pem'
if p.exists():
 target=r/'keys/desktop-update-ed25519.pem';target.parent.mkdir(exist_ok=True);target.write_text(p.read_text())

# Update tests keep their existing fixtures while accepting partial preference writes.
p=r/'web/desktop/src/main/updates.test.ts';s=p.read_text().replace('set: (c) => (auto = c.auto)', 'set: (c) => {if(c.auto!==undefined)auto=c.auto;}');p.write_text(s)

p=r/'web/extension/lib/validate.ts';s=p.read_text();s=s.replace("    case 'desktop.installUpdate':", "    case 'desktop.downloadUpdate':\n    case 'desktop.installUpdate':",1);s=s.replace("    case 'desktop.setAutoUpdate':", "    case 'desktop.updateOptions':\n      for(const key of ['downloadAuto','wifiOnly','installOnQuit'])optionalBoolean(params[key],key);\n      return;\n    case 'desktop.setAutoUpdate':",1);p.write_text(s)
# Download progress is event-driven; a slow connection must not hit the bridge's 30s default.
p=r/'web/app/src/desktop/updates.ts';s=p.read_text();needle='bridge.call(call.method, {});';assert needle in s;s=s.replace(needle,'bridge.call(call.method, {}, {timeoutMs:30*60*1000});',1);p.write_text(s)
