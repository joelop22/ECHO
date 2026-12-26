"""Recreate ECHO from pinned GPL source and versioned, reviewable overlays."""
import json, pathlib, shutil, subprocess, sys
HERE = pathlib.Path(__file__).resolve().parents[1]
ROOT = pathlib.Path(sys.argv[1]).resolve() if len(sys.argv)>1 else HERE/'source'
PIN=json.loads((HERE/'upstream.json').read_text())
if not (ROOT/'app').is_dir():
    ROOT.mkdir(parents=True, exist_ok=True)
    subprocess.run(['git','init',str(ROOT)],check=True)
    subprocess.run(['git','-C',str(ROOT),'fetch','--depth=1',PIN['repository'],PIN['commit']],check=True)
    subprocess.run(['git','-C',str(ROOT),'checkout','--detach','FETCH_HEAD'],check=True)
head=subprocess.check_output(['git','-C',str(ROOT),'rev-parse','HEAD'],text=True).strip()
if head!=PIN['commit']: raise SystemExit('The source is not the pinned upstream revision.')
def change(path, old, new, count=-1):
    p=ROOT/path;s=p.read_text(encoding='utf-8')
    if old not in s:
        if new in s: return
        raise SystemExit(f'Patch no longer applies: {path}: {old[:70]}')
    p.write_text(s.replace(old,new,count),encoding='utf-8')
change('app/build.gradle.kts','applicationId = "com.opentune"','applicationId = "com.joel.echo"')
change('app/build.gradle.kts','versionCode = 48','versionCode = 13')
change('app/build.gradle.kts','versionName = "1.2.0"','versionName = "0.6.0"')
change('app/src/main/res/values/strings.xml','>NepTune<','>ECHO<')
change('app/build.gradle.kts','    signingConfigs {','''    signingConfigs {
        getByName("debug") {
            System.getenv("ECHO_DEBUG_KEYSTORE")?.let { storeFile = file(it) }
        }''')
# Telegram is optional in this personal debug build; missing TDLib is detected at runtime.
change('app/build.gradle.kts', 'providers.gradleProperty("requireTdlib").map { it.toBoolean() }.getOrElse(false) ||\n    providers.environmentVariable("CI").map { it == "true" }.getOrElse(false)', 'providers.gradleProperty("requireTdlib").map { it.toBoolean() }.getOrElse(false)')
p='core/src/main/java/com/opentune/data/settings/AppSettings.kt'
for old,new in [
 ('val mode: ThemeMode = ThemeMode.SYSTEM','val mode: ThemeMode = ThemeMode.DARK'),
 ('val colorFromArtwork: Boolean = true','val colorFromArtwork: Boolean = false'),
 ('val playerBackground: PlayerBackground = PlayerBackground.BLUR','val playerBackground: PlayerBackground = PlayerBackground.AMOLED'),
 ('val miniPlayerTint: Boolean = true','val miniPlayerTint: Boolean = false'),
 ('val artistPageTint: Boolean = true','val artistPageTint: Boolean = false'),
 ('val listBackground: ListBackground = ListBackground.AMBIENT','val listBackground: ListBackground = ListBackground.PLAIN'),
 ('val movingCover: Boolean = true','val movingCover: Boolean = false'),
 ('val homeMovingCovers: Boolean = true','val homeMovingCovers: Boolean = false'),
 ('val checkForUpdates: Boolean = true','val checkForUpdates: Boolean = false'),
 ('val countUsage: Boolean = true','val countUsage: Boolean = false')]: change(p,old,new)
p='core/src/main/java/com/opentune/data/Core.kt';f=ROOT/p;s=f.read_text()
for line in ['        com.opentune.data.config.RemoteConfig.init(app)\n','            com.opentune.data.UpdateCheck.init(app)\n','            com.opentune.data.UpdateCheck.schedule(app)\n','            com.opentune.data.UpdateLock.init(app)\n','            com.opentune.data.Usage.init(app)\n']: s=s.replace(line,'')
f.write_text(s)
change('core/src/main/java/com/opentune/data/UpdateCheck.kt','    suspend fun check(): Result = withContext(Dispatchers.IO) {','    suspend fun check(): Result = Result.NoReleases\n\n    private suspend fun upstreamCheck(): Result = withContext(Dispatchers.IO) {')
# ECHO versions and signing identity are independent of upstream releases. Clear
# cached offers too; disabling the network check alone still leaves them visible.
p=ROOT/'core/src/main/java/com/opentune/data/UpdateCheck.kt';s=p.read_text();a=s.index('    fun init(context: Context) {');b=s.index('\n    /**',a)
s=s[:a]+'''    fun init(context: Context) {
        context.getSharedPreferences("updates", Context.MODE_PRIVATE).edit { clear() }
        _pending.value = null
        Updater.deleteCached(context)
        schedule(context)
    }
'''+s[b:]
a=s.index('    suspend fun checkIfDue(context: Context): Release? {');b=s.index('\n    fun skip',a)
s=s[:a]+'''    suspend fun checkIfDue(context: Context): Release? {
        forget(context.getSharedPreferences("updates", Context.MODE_PRIVATE))
        return null
    }
'''+s[b:]
a=s.index('    fun schedule(context: Context) {');b=s.index('\n    private const val WORK',a)
s=s[:a]+'''    fun schedule(context: Context) {
        runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK) }
    }
'''+s[b:];p.write_text(s)
p='core/src/main/java/com/opentune/data/Updater.kt'
change(p,'    suspend fun download(context: Context, release: UpdateCheck.Release, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {','''    suspend fun download(context: Context, release: UpdateCheck.Release, onProgress: (Float) -> Unit): File =
        throw IOException("In-app updates are disabled. Install updates from your ECHO download.")

    private suspend fun upstreamDownload(context: Context, release: UpdateCheck.Release, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {''')
change(p,'    fun install(context: Context, apk: File) {','''    fun install(context: Context, apk: File): Unit =
        throw IOException("Install updates from your ECHO download using Android's installer.")

    private fun upstreamInstall(context: Context, apk: File) {''')
# Restore the cleanup entry points with the ECHO-safe implementations above.
change('core/src/main/java/com/opentune/data/Core.kt','        AppSettings.init(app)','        AppSettings.init(app)\n        com.opentune.data.UpdateLock.init(app)\n        com.opentune.data.UpdateCheck.init(app)')
p=ROOT/'app/src/main/java/com/opentune/MainActivity.kt';s=p.read_text();a=s.index('                        // More than two releases behind');b=s.index('                            // A fresh install',a)
s=s[:a]+'                        run {\n'+s[b:]
s=s.replace('        lifecycleScope.launch { com.opentune.data.UpdateLock.refresh(this@MainActivity) }','        // ECHO never compares its version against upstream releases.')
p.write_text(s)
p='app/src/main/java/com/opentune/ui/AppRoot.kt'
change(p,'    LIBRARY("library", "Library", AppIcons.LibraryMusicOutline, AppIcons.LibraryMusic),','    LIBRARY("library", "Library", AppIcons.LibraryMusicOutline, AppIcons.LibraryMusic),\n    TOGETHER("echo-together", "Together", AppIcons.Groups, AppIcons.Groups),')
change(p,'Tab.entries.filter { it != Tab.EXPLORE && (it != Tab.RADIO || radioTab) && (it != Tab.PODCASTS || podcastsTab) }','listOf(Tab.HOME, Tab.LIBRARY, Tab.TOGETHER)')
change(p,'                        BottomChrome(','                        EchoBottomChrome(')
change(p,'settings = { pages.open("settings") },\n        )','settings = { pages.open("profile") },\n        )')
change(p,'onOpenSettings = { pages.open("settings") }','onOpenSettings = { pages.open("profile") }')
change(p,'page("profile") { com.opentune.ui.library.ListeningProfileScreen(content, onBack = { nav.popBackStack() }) }','''page("profile") { EchoProfileScreen(content, onBack = { nav.popBackStack() },
                            onSettings = { pages.open("settings") }, onListening = { pages.open("listening") },
                            onDevices = { pages.open("connect") }, onImport = { pages.open("import") },
                            onTogether = { pages.open("echo-together") }, onAccount = { pages.open("settings?page=account") }) }
                        page("listening") { com.opentune.ui.library.ListeningProfileScreen(content, onBack = { nav.popBackStack() }) }
                        page("echo-together") { EchoTogetherScreen(content, onRoom = { pages.open("together") }, onDevices = { pages.open("connect") }) }''')
p='app/src/main/java/com/opentune/ui/components/AccountButton.kt'
change(p,'if (menu != null) ({ menuOpen = true }) else onClick','if (menu != null) menu.settings else onClick')
f=ROOT/p;s=f.read_text().replace('AppIcons.Settings','AppIcons.PersonOutline').replace('"Settings"','"Profile"');f.write_text(s)
change('app/src/main/java/com/opentune/ui/settings/AppIconDialog.kt','"${context.packageName}.icon.$name"','"com.opentune.icon.$name"')
p='app/src/main/java/com/opentune/ui/library/LibraryHome.kt';f=ROOT/p;s=f.read_text().replace('"Import a playlist", "From a Spotify or YouTube Music link"','"Import from Spotify", "Exportify, CSV, or a playlist link"').replace('"Import Spotify", "From a playlist link"','"Import from Spotify", "Exportify or a playlist file"');f.write_text(s)
p='app/src/main/java/com/opentune/ui/spotify/ImportScreen.kt';f=ROOT/p;s=f.read_text().replace('PageHeader("Import a playlist"','PageHeader("Import from Spotify"').replace('Text("Export from Spotify (whole playlists, Liked Songs)")','Text("Open Exportify")');f.write_text(s)
# Visible product name only. Implementation packages and wire formats stay compatible.
for directory in ['app/src/main/java','app/src/main/res','core/src/main/java','web/app/src','web/desktop/src']:
 for f in (ROOT/directory).rglob('*'):
  if f.is_file() and f.suffix in {'.kt','.java','.xml','.ts','.tsx'}:
   s=f.read_text(encoding='utf-8');new=s.replace('NepTune','ECHO')
   if new!=s:f.write_text(new,encoding='utf-8')
change('web/app/index.html','NepTune','ECHO')
# The retained release-parser tests use the fork's renamed APK label.
change('core/src/test/java/com/opentune/data/UpdateCheckTest.kt','NepTune','ECHO')
p=ROOT/'web/package.json';d=json.loads(p.read_text());d['packageManager']='pnpm@11.25.0';p.write_text(json.dumps(d,indent=2)+'\n')
p=ROOT/'web/app/package.json';d=json.loads(p.read_text());d['dependencies']['fflate']='0.8.2';d['devDependencies']['playwright']='1.57.0';p.write_text(json.dumps(d,indent=2)+'\n')
p=ROOT/'web/desktop/package.json';d=json.loads(p.read_text());d['productName']='ECHO';d['version']='0.6.0';d['description']='ECHO personal music space for Windows, macOS and Linux';d['homepage']='https://github.com/joelop22/ECHO';d['dependencies']['@noble/curves']='2.3.0';d['author']='ECHO contributors';d['build']['appId']='com.joel.echo.desktop';d['build']['productName']='ECHO';d['build']['copyright']='ECHO and upstream contributors, GPL-3.0';d['build']['artifactName']='ECHO-${version}-${os}-${arch}.${ext}';d['build']['nsis']['shortcutName']='ECHO';d['build']['win']['signExecutable']=False;p.write_text(json.dumps(d,indent=2)+'\n')
change('web/app/src/state/appearance.ts',"mode: 'system', accent: '#e53935', pureBlack: true, artworkColors: true,","mode: 'dark', accent: '#00897b', pureBlack: true, artworkColors: false,")
change('web/app/src/state/appearance.ts',"artworkColors: typeof v.artworkColors === 'boolean' ? v.artworkColors : true,","artworkColors: typeof v.artworkColors === 'boolean' ? v.artworkColors : DEFAULT_APPEARANCE.artworkColors,")
change('web/app/src/shell/Appearance.tsx',"root.dataset.appearance = settings.mode === 'system' ? (systemDark ? 'dark' : 'light') : settings.mode;","root.dataset.appearance = 'dark';")
change('web/app/src/shell/Appearance.tsx','root.dataset.black = String(settings.pureBlack);',"root.dataset.black = 'true';")
p=ROOT/'web/app/src/shell/FullScreenPlayer.tsx';s=p.read_text();start=s.find("      {appearance.playerBackground === 'mesh'");end=s.find('\n      <div className="ot-playing-from"',start)
if start<0 or end<0:raise SystemExit('Player backdrop patch failed')
s=s[:start]+'      <div className="absolute inset-0 bg-black" aria-hidden="true" />'+s[end:];p.write_text(s)
change('web/app/src/lib/usePageTint.ts',"page.style.setProperty('--page-tint', tint.background);","page.style.setProperty('--page-tint', '#000');")
change('web/app/src/lib/usePageTint.ts',"page.dataset.tint = tint.dark ? 'dark' : 'light';","page.dataset.tint = 'dark';")
change('web/app/src/data/spotify/api.ts','scored?.track ?? candidates[0] ?? null','scored?.track ?? null')
p='web/app/src/pages/SpotifyPlaylistPage.tsx';f=ROOT/p;s=f.read_text().replace("subtitle: 'Spotify Playlist'","subtitle: 'Playlist'").replace("'Imported from Spotify with ECHO'","''").replace('<p>From Spotify. Songs are matched to YouTube Music by title, artist and length.</p>','<p>Songs matched by title, artist and length.</p>');f.write_text(s)
p='web/desktop/src/main/index.ts';f=ROOT/p;s=f.read_text().replace('{ auto: true }','{ auto: false }').replace('    if (app.isPackaged) updater.start();','    // Personal ECHO builds do not install upstream releases.');f.write_text(s)
p='web/desktop/src/main/bridge.ts';f=ROOT/p;s=f.read_text().replace("'lastfm', 'desktop.update', 'telegram'","'lastfm', 'telegram'").replace('return this.deps.updater.install();',"throw coded('unsupported', 'Use ECHO releases to update this personal build.');");f.write_text(s)
p='web/app/src/shell/AppShell.tsx';change(p,"import { Sidebar } from './Sidebar';","import { Sidebar } from './Sidebar';\nimport { EchoNavigation } from './EchoNavigation';")
change(p,'<MobileDock />','<EchoNavigation />');change(p,'<MobileTopBar />','');change(p,'  useUpdateAnnouncer();','  // Personal releases are updated manually.')
change('web/app/src/styles/global.css',"@import './motion.css';","@import './motion.css';\n@import './echo.css';")
change('web/app/src/pageRegistry.tsx','export const pages: PageRoute[] = [','''export const pages: PageRoute[] = [
  { path: '/profile', load: () => import('@/pages/EchoProfilePage'), skeleton: <PlainSkeleton /> },
  { path: '/together', load: () => import('@/pages/EchoTogetherPage'), skeleton: <PlainSkeleton /> },
  { path: '/echo/library', load: () => import('@/pages/EchoLibraryPage'), skeleton: <PlainSkeleton /> },
  { path: '/echo/playlist/:id', load: () => import('@/pages/EchoLibraryPage'), skeleton: <PlainSkeleton /> },
  { path: '/echo/import', load: () => import('@/pages/EchoImportPage'), skeleton: <PlainSkeleton /> },''')
# Keep the existing regression assertion meaningful after changing defaults.
change('web/app/src/connect/sharedSettings.test.ts',"now.appearance = { ...now.appearance, mode: 'dark', pureBlack: false };","now.appearance = { ...now.appearance, mode: 'dark', pureBlack: false, accent: '#e53935', artworkColors: true };")
for f in (HERE/'overlays').rglob('*'):
 if f.is_file():
  to=ROOT/f.relative_to(HERE/'overlays');to.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(f,to)
# Only build the Android app, its core and shared code; Windows is the Electron app.
p=ROOT/'settings.gradle.kts';s=p.read_text().replace('include(":desktop")','').replace('include(":wear")','').replace('include(":tv")','');p.write_text(s)
p=ROOT/'build.gradle.kts';s=p.read_text();s='\n'.join(l for l in s.splitlines() if 'id("org.jetbrains.compose")' not in l)+'\n';p.write_text(s)
subprocess.run([sys.executable, str(HERE/'scripts/design.py'), str(ROOT)], check=True)
subprocess.run([sys.executable, str(HERE/'scripts/web_design.py'), str(ROOT)], check=True)
subprocess.run([sys.executable, str(HERE/'scripts/branding.py'), str(ROOT)], check=True)
print('ECHO source prepared at', ROOT)
subprocess.run([sys.executable, str(HERE/'scripts/cross_network.py'), str(ROOT)], check=True)
subprocess.run([sys.executable, str(HERE/'scripts/desktop_design.py'), str(ROOT)], check=True)

subprocess.run([sys.executable, str(HERE/"scripts/qr_fix.py"), str(ROOT)], check=True)

subprocess.run([sys.executable, str(HERE/"scripts/system_music.py"), str(ROOT)], check=True)

if "--tv" in sys.argv:
    subprocess.run([sys.executable, str(HERE/"scripts/tv_design.py"), str(ROOT)], check=True)

# Robolectric's default hostname can rate-limit shared CI runners. Use the
# canonical Maven Central endpoint for runtime artifacts in every native test module.
for module in ('app', 'core', 'tv'):
    change(f'{module}/build.gradle.kts', '    testOptions {', '''    testOptions {
        unitTests.all {
            it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
        }''')

subprocess.run([sys.executable, str(HERE/"scripts/ecosystem.py"), str(ROOT)], check=True)

subprocess.run([sys.executable, str(HERE/"scripts/mobile_v6.py"), str(ROOT)], check=True)

if "--tv" in sys.argv:
    subprocess.run([sys.executable, str(HERE/"scripts/tv_cinema.py"), str(ROOT)], check=True)

subprocess.run([sys.executable, str(HERE/"scripts/desktop_v6.py"), str(ROOT)], check=True)

if "--tv" in sys.argv:
    subprocess.run([sys.executable, str(HERE/"scripts/tv_stability.py"), str(ROOT)], check=True)

subprocess.run([sys.executable, str(HERE/"scripts/desktop_refine.py"), str(ROOT)], check=True)

subprocess.run([sys.executable, str(HERE/"scripts/update_features.py"), str(ROOT)], check=True)

subprocess.run([sys.executable, str(HERE/"scripts/personal_daymix.py"), str(ROOT)], check=True)
