"""Account-based discovery across ECHO phone, TV and desktop; keep Connect wire compatibility."""
from pathlib import Path
import sys
root=Path(sys.argv[1])
def patch(path,old,new):
 p=root/path;s=p.read_text()
 if old not in s: raise SystemExit(f'Ecosystem patch missing: {path}: {old[:65]}')
 p.write_text(s.replace(old,new,1))
p='core/src/main/java/com/opentune/data/account/AccountStore.kt'
patch(p,'    private val _signedIn = MutableStateFlow(false)', '''    private val _sessionIdentity = MutableStateFlow<String?>(null)
    /** Local account/profile identity; never a credential and never sent to relays. */
    val sessionIdentity: StateFlow<String?> = _sessionIdentity.asStateFlow()

    private val _signedIn = MutableStateFlow(false)''')
patch(p,'            _signedIn.value = false','            _sessionIdentity.value = null\n            _signedIn.value = false')
patch(p,'        _account.value = if (a.name.isNotBlank()) Account(a.name, a.email, a.photo) else null','''        _account.value = if (a.name.isNotBlank()) Account(a.name, a.email, a.photo) else null
        _sessionIdentity.value = "${a.id}|${a.pageId.orEmpty()}|${a.dataSyncId.orEmpty()}"''')
p='core/src/main/java/com/opentune/data/connect/Connect.kt'
patch(p,'    private val _sendPicks = MutableStateFlow(false)','    private val _sendPicks = MutableStateFlow(true)')
patch(p,'    private val _keepInBackground = MutableStateFlow(false)','    private val _keepInBackground = MutableStateFlow(true)')
patch(p,'        // Asked for, never assumed ("account_sync" was a default-on switch before).\n        _accountSync.value = if (p.contains("account_consent")) p.getBoolean("account_consent", false) else null', '''        // One-time migration to the account ecosystem requested for ECHO 0.5.1.
        // A later explicit opt-out remains respected on future starts.
        if (!p.getBoolean("echo_account_devices_v1", false)) p.edit {
            putBoolean("echo_account_devices_v1", true)
            putBoolean("account_consent", true)
            putBoolean("send_picks", true)
            putBoolean("keep_in_background", true)
        }
        _accountSync.value = p.getBoolean("account_consent", true)''')
patch(p,'p.getBoolean("send_picks", false)','p.getBoolean("send_picks", true)')
patch(p,'p.getBoolean("keep_in_background", false)','p.getBoolean("keep_in_background", true)')
patch(p,'        if (!had) restart()', '''        observeAccount(com.opentune.data.account.AccountStore.sessionIdentity.value)
        if (!had) restart()''')
patch(p,'com.opentune.playback.AppOnScreen.shown.collect { if (it) session?.wake() }','com.opentune.playback.AppOnScreen.shown.collect { if (it) { session?.wake(); syncAccount() } }')
patch(p,'if (accountWatch == null) accountWatch = main.launch { com.opentune.data.account.AccountStore.signedIn.collect { if (it) syncAccount() } }','if (accountWatch == null) accountWatch = main.launch { com.opentune.data.account.AccountStore.sessionIdentity.collect { observeAccount(it) } }')
patch(p,'        restart()\n    }\n\n    fun setSyncPlays','        restart()\n        observeAccount(com.opentune.data.account.AccountStore.sessionIdentity.value)\n    }\n\n    fun setSyncPlays')
a=(root/p).read_text().index('    fun setAccountSync(on: Boolean) {')
b=(root/p).read_text().index('\n    /**\n     * Adds a watch',a)
s=(root/p).read_text();s=s[:a]+'''    private val discovery by lazy { AccountDeviceDiscovery(
        main,
        current = { _group.value?.encoded },
        fresh = { ConnectGroup.generate().encoded },
        read = { withContext(Dispatchers.IO) { ConnectAccountSync.read()?.encoded } },
        write = { group, replace -> withContext(Dispatchers.IO) {
            ConnectAccountSync.write(ConnectGroup.parse(group)!!, replace)
        } },
        adopt = { group, owner ->
            ConnectGroup.parse(group)?.let {
                // Never merge the former account's or manually paired group's devices.
                join(it, bring = false, remember = false)
                prefs?.edit { putString("account_owner", owner) }
            }
        },
    ) }
    val discoveryStatus: StateFlow<String> get() = discovery.status

    private fun observeAccount(identity: String?) {
        val owned = prefs?.getString("account_owner", null)
        val allowed = _enabled.value && _accountSync.value == true
        if (owned != null && (owned != identity || !allowed)) {
            leave()
            prefs?.edit { remove("account_owner") }
        }
        discovery.start(identity.takeIf { allowed }, when {
            !_enabled.value -> "Device connections are off."
            _accountSync.value != true -> "Automatic account discovery is off."
            else -> "Sign in to the same YouTube Music account on your devices."
        })
    }

    fun setAccountSync(on: Boolean) {
        _accountSync.value = on
        prefs?.edit { putBoolean("account_consent", on) }
        observeAccount(com.opentune.data.account.AccountStore.sessionIdentity.value)
    }

    /** Retry now; sign-in, account changes and foregrounding also discover automatically. */
    fun syncAccount(push: Boolean = false) {
        observeAccount(com.opentune.data.account.AccountStore.sessionIdentity.value)
        discovery.refresh(push)
    }
''' +s[b:];(root/p).write_text(s)
p='core/src/main/java/com/opentune/data/connect/ConnectAccountSync.kt'
patch(p,'playlists.firstOrNull { isConnectPlaylist(it) && it.browseId != null }','playlists.filter { isConnectPlaylist(it) && it.browseId != null }.minByOrNull { it.browseId!!.removePrefix("VL") }')
patch(p,'suspend fun write(group: ConnectGroup) {','suspend fun write(group: ConnectGroup, replace: Boolean = true) {')
patch(p,'        else Innertube.setPlaylistDescription(playlist.browseId!!, description(group))','''        else {
            // Another device may have created the record since our first read.
            val id = playlist.browseId!!.let { if (it.startsWith("VL")) it else "VL$it" }
            if (!replace && secretIn(Innertube.browse(id).toString()) != null) return
            Innertube.setPlaylistDescription(playlist.browseId!!, description(group))
        }''')
# Existing test fixture was still named for upstream's prior product name.
p='core/src/test/java/com/opentune/data/connect/ConnectAccountSyncTest.kt'
patch(p,'ShelfItem("NepTune Connect"','ShelfItem("ECHO Connect"')
# No consent prompt for the explicitly requested default-on account ecosystem.
p='app/src/main/java/com/opentune/ui/connect/ConnectUi.kt'
# Default-on migration means this legacy consent sheet has nothing pending.
p='web/app/src/connect/connect.ts'
patch(p,"import { create } from 'zustand';", """import { create } from 'zustand';
import { queryClient } from '@/lib/queryClient';
import { identityOf, ytAuthSnapshot } from '@/extension/useYtAuth';
import { AccountDeviceDiscovery } from './accountDiscovery';""")
patch(p,'  accountSync: boolean | null;', '  accountSync: boolean | null;\n  accountOwner: string | null;\n  automaticVersion: number;')
patch(p,'    // Asked for, never assumed (`accountSync` was a default-on switch before).\n    accountSync: saved.consent ?? null,', '''    accountSync: saved.automaticVersion === 1 ? saved.consent ?? true : true,
    accountOwner: saved.accountOwner ?? null,
    automaticVersion: 1,''')
patch(p,'  offer: SettingsOffer | null;','  offer: SettingsOffer | null;\n  discoveryStatus: string;')
patch(p,'offer: null }));', "offer: null, discoveryStatus: 'Sign in to the same YouTube Music account on your devices.' }));")
patch(p,'  void syncAccount();\n}', '''  observeAccount();
  queryClient.getQueryCache().subscribe(() => observeAccount());
  addEventListener('online', () => { void syncAccount(); });
  addEventListener('focus', () => { void syncAccount(); });
  document.addEventListener('visibilitychange', () => { if (!document.hidden) void syncAccount(); });
}''')
patch(p,'  update({ enabled: on });\n  restart();','  update({ enabled: on });\n  restart();\n  observeAccount();')
a=(root/p).read_text().index('export function setAccountSync(on: boolean): void {')
b=(root/p).read_text().index('\n/** The group, made now if this browser has none yet. */',a)
s=(root/p).read_text();s=s[:a]+'''const discovery = new AccountDeviceDiscovery({
  current: () => useConnect.getState().saved.secret,
  fresh: async () => (await ConnectGroup.generate()).encoded,
  read: async () => (await import('./accountSync')).readSecret(),
  write: async (group, replace) => {
    const value = await ConnectGroup.fromText(group);
    if (!value) throw new Error('Invalid device group');
    await (await import('./accountSync')).write(value, replace);
  },
  adopt: (group, identity) => {
    // Account changes never merge or invite devices from the former account.
    if (group !== useConnect.getState().saved.secret) {
      update({ secret: group, former: [], accountOwner: identity });
      restart();
    } else update({ accountOwner: identity });
  },
  status: (discoveryStatus) => useConnect.setState({ discoveryStatus }),
});
let observedIdentity: string | null | undefined;
function observeAccount(): void {
  const auth = ytAuthSnapshot();
  const identity = auth.signedIn && auth.active ? identityOf(auth) : null;
  const saved = useConnect.getState().saved;
  const allowed = saved.enabled && saved.accountSync === true;
  if (saved.accountOwner && (saved.accountOwner !== identity || !allowed)) {
    stop();
    update({ secret: null, former: [], accountOwner: null });
  }
  if (observedIdentity !== identity) {
    observedIdentity = identity;
    restart();
  }
  discovery.start(allowed ? identity : null, !saved.enabled ? 'Device connections are off.' :
    saved.accountSync !== true ? 'Automatic account discovery is off.' :
    'Sign in to the same YouTube Music account on your devices.');
}
export function setAccountSync(on: boolean): void {
  update({ accountSync: on });
  observeAccount();
}
/** Sign-in and auth/profile changes are observed, even when auth arrives after app startup. */
export async function syncAccount(push = false): Promise<void> {
  observeAccount();
  await discovery.refresh(push);
}
''' +s[b:];(root/p).write_text(s)
# Account records are chosen consistently regardless of library order, including duplicate first logins.
p='web/app/src/connect/accountSync.ts'
patch(p,"import { ConnectGroup } from './group';", "import { ConnectGroup } from './group';\nimport { identityOf, ytAuthSnapshot } from '@/extension/useYtAuth';")
patch(p,'export function pick(page: unknown): string | null {','function idsIn(page: unknown): string[] {\n  const found: string[] = [];')
patch(p,'      if (id) return id;', '      if (id) found.push(id);')
patch(p,'  return null;\n}\n\nasync function find()', '''  return found;
}
export function pick(page: unknown): string | null {
  return idsIn(page).sort((a, b) => a.replace(/^VL/, '') < b.replace(/^VL/, '') ? -1 : a.replace(/^VL/, '') > b.replace(/^VL/, '') ? 1 : 0)[0] ?? null;
}
function continuationOf(page: unknown): string | null {
  const stack: unknown[] = [page];
  while (stack.length) {
    const node = stack.pop();
    if (!node || typeof node !== 'object') continue;
    const o = node as Json;
    const command = o.continuationCommand as { token?: string } | undefined;
    const next = o.nextContinuationData as { continuation?: string } | undefined;
    if (command?.token) return command.token;
    if (next?.continuation) return next.continuation;
    Object.values(o).forEach((v) => { if (v && typeof v === 'object') stack.push(v); });
  }
  return null;
}
function account(): string {
  const auth = ytAuthSnapshot();
  if (!auth.signedIn || !auth.active) throw new Error('Sign in to YouTube Music');
  return identityOf(auth);
}
function checkAccount(identity: string): void {
  if (account() !== identity) throw new Error('The account changed');
}
async function find()''')
a=(root/p).read_text().index('async function find():')
b=(root/p).read_text().index('\n/** The group kept',a)
s=(root/p).read_text();s=s[:a]+'''async function find(identity: string): Promise<string | null> {
  const yt = await getSignedInnertube();
  checkAccount(identity);
  let page = await yt.actions.execute('/browse', { browseId: 'FEmusic_liked_playlists', client: 'YTMUSIC' });
  const ids: string[] = [];
  const seen = new Set<string>();
  for (let count = 0; count < 100; count++) {
    checkAccount(identity);
    ids.push(...idsIn(page.data));
    const continuation = continuationOf(page.data);
    if (!continuation || seen.has(continuation)) break;
    seen.add(continuation);
    checkAccount(identity);
    page = await yt.actions.execute('/browse', { continuation, client: 'YTMUSIC' });
  }
  return [...new Set(ids)].sort((a, b) => a.replace(/^VL/, '') < b.replace(/^VL/, '') ? -1 : a.replace(/^VL/, '') > b.replace(/^VL/, '') ? 1 : 0)[0] ?? null;
}
''' +s[b:];(root/p).write_text(s)
patch(p,'  const id = await find();','  const identity = account();\n  const id = await find(identity);')
patch(p,"  const page = await yt.actions.execute('/browse', { browseId: id.startsWith('VL') ? id : `VL${id}`, client: 'YTMUSIC' });\n  return secretIn", "  checkAccount(identity);\n  const page = await yt.actions.execute('/browse', { browseId: id.startsWith('VL') ? id : `VL${id}`, client: 'YTMUSIC' });\n  checkAccount(identity);\n  return secretIn")
patch(p,'export async function write(group: ConnectGroup): Promise<void> {\n  const id = await find();','export async function write(group: ConnectGroup, replace = true): Promise<void> {\n  const identity = account();\n  const id = await find(identity);\n  checkAccount(identity);')
patch(p,"  await yt.actions.execute('/browse/edit_playlist', {", """  if (!replace) {
    checkAccount(identity);
    const page = await yt.actions.execute('/browse', { browseId: id.startsWith('VL') ? id : `VL${id}`, client: 'YTMUSIC' });
    checkAccount(identity);
    if (secretIn(JSON.stringify(page.data))) return;
  }
  checkAccount(identity);
  await yt.actions.execute('/browse/edit_playlist', {""")
# Do not adopt an old response or write with a newly selected account mid-request.
p='core/src/main/java/com/opentune/data/connect/ConnectAccountSync.kt'
patch(p,'    suspend fun read(): ConnectGroup? {\n        val playlist', '''    private fun identity() = com.opentune.data.account.AccountStore.sessionIdentity.value
    private fun checkIdentity(expected: String?) { check(expected != null && identity() == expected) { "Account changed" } }
    suspend fun read(): ConnectGroup? {
        val owner = identity()
        checkIdentity(owner)
        val playlist''')
patch(p,'        return secretIn(Innertube.browse(browseId).toString())','''        checkIdentity(owner)
        val page = Innertube.browse(browseId)
        checkIdentity(owner)
        return secretIn(page.toString())''')
patch(p,'    suspend fun write(group: ConnectGroup, replace: Boolean = true) {\n        val playlist', '''    suspend fun write(group: ConnectGroup, replace: Boolean = true) {
        val owner = identity()
        checkIdentity(owner)
        val playlist''')
patch(p,'        if (playlist == null) Innertube.createPlaylist', '        checkIdentity(owner)\n        if (playlist == null) Innertube.createPlaylist')
patch(p,'            Innertube.setPlaylistDescription', '            checkIdentity(owner)\n            Innertube.setPlaylistDescription')
# Pairing remains an optional route; account discovery is the primary entry point.
p='tv/src/test/java/com/opentune/tv/EchoTvRedesignTest.kt'
patch(p,'        compose.onNodeWithText("Pair a device").assertIsDisplayed()', '''        compose.onNodeWithText("Refresh devices").assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Pair a device"))
        compose.onNodeWithText("Pair a device").assertIsDisplayed()''')

# A restart queued before sign-out must not reconnect the previous account after an await.
p='web/app/src/connect/connect.ts'
patch(p,'    const former = (await Promise.all(saved.former.map',
    '    if (saved.secret !== useConnect.getState().saved.secret || saved.accountOwner !== useConnect.getState().saved.accountOwner) return;\n    const former = (await Promise.all(saved.former.map')
# Choosing a device before the first song must retain that output selection.
# This is local routing state, so older Connect peers need no protocol change.
p='core/src/main/java/com/opentune/data/connect/ConnectSession.kt'
patch(p,'    private var mine: Snapshot? = null','    private var selectedIdle: String? = null\n    private var mine: Snapshot? = null')
patch(p,'    fun transferTo(deviceId: String) {\n        val activeId', '''    fun transferTo(deviceId: String) {
        if (!has(mine) && devices.values.none { it.hasSomething }) {
            if (deviceId == myId || devices.containsKey(deviceId)) {
                selectedIdle = deviceId
                refresh()
            }
            return
        }
        selectedIdle = null
        val activeId''')
patch(p,'        val meHas = has(m)\n        val meMeant', '''        val meHas = has(m)
        if (meHas || others.any { it.hasSomething }) selectedIdle = null
        val meMeant''')
patch(p,'            newest != null -> newest.id\n            else -> null','            newest != null -> newest.id\n            else -> selectedIdle?.takeIf { it == myId || devices.containsKey(it) }')
p='web/app/src/connect/session.ts'
patch(p,'  private mine: Snapshot | null = null;','  private selectedIdle: string | null = null;\n  private mine: Snapshot | null = null;')
patch(p,'  transferTo(deviceId: string): void {\n    const activeId', '''  transferTo(deviceId: string): void {
    if (!has(this.mine) && ![...this.devices.values()].some(hasSomething)) {
      if (deviceId === this.myId || this.devices.has(deviceId)) {
        this.selectedIdle = deviceId;
        this.refresh();
      }
      return;
    }
    this.selectedIdle = null;
    const activeId''')
patch(p,'    const meHas = has(m);\n    const newest', '''    const meHas = has(m);
    if (meHas || others.some(hasSomething)) this.selectedIdle = null;
    const newest''')
patch(p,'    return latest?.id ?? null;', '    return latest?.id ?? (this.selectedIdle && (this.selectedIdle === this.myId || this.devices.has(this.selectedIdle)) ? this.selectedIdle : null);')
p='core/src/test/java/com/opentune/data/connect/ConnectSessionTest.kt'
patch(p,'    @Test fun devicesFindEachOtherAndForgetOnesThatGo() {', '''    @Test fun idleOutputCanBeSelectedBeforeChoosingTheFirstSong() {
        val phone = Dev("phone", "Phone").start()
        val tv = Dev("tv", "TV").start()
        eventually("same-account devices are visible") { phone.others() == setOf("tv") }
        onLoop { phone.session.transferTo("tv") }
        assertEquals("tv", onLoop { phone.view.value.activeId })
        assertEquals("tv", onLoop { phone.view.value.controlling?.id })
        onLoop { phone.session.transferTo("phone") }
        assertEquals("phone", onLoop { phone.view.value.activeId })
        onLoop { phone.session.transferTo("tv"); phone.session.playOn("tv", listOf(track('x'), track('y')), 0) }
        eventually("the selected TV plays the first pick") { tv.player.track == track('x') && tv.player.playing }
        assertTrue(phone.player.calls.isEmpty())
        onLoop { phone.session.intercept("next") }
        eventually("the phone controls TV playback") { tv.player.track == track('y') }
        onLoop { phone.session.stop(); tv.session.stop() }
    }

    @Test fun devicesFindEachOtherAndForgetOnesThatGo() {''')
p='web/app/src/connect/connect.test.ts'
patch(p,"describe('sessions', () => {", """describe('sessions', () => {
  it('selects an idle TV before the first song and controls it without local playback', async () => {
    const [phone, tv] = await devices(['phone', 'Phone'], ['tv', 'TV']);
    try {
      await eventually('visible', () => phone!.view?.devices.length === 1);
      phone!.session.transferTo('tv');
      expect(phone!.view?.activeId).toBe('tv');
      phone!.session.transferTo('phone');
      expect(phone!.view?.activeId).toBe('phone');
      phone!.session.transferTo('tv');
      phone!.session.playOn('tv', [track('x'), track('y')], 0);
      await eventually('TV plays the first pick', () => tv!.s.track?.id === track('x').id && tv!.s.playing);
      expect(phone!.s.track).toBeNull();
      phone!.session.intercept('pause');
      await eventually('phone controls TV', () => !tv!.s.playing);
    } finally { phone!.session.stop(); tv!.session.stop(); }
  });""")

# Carry the requesting identity across dispatcher/import boundaries too: a stale
# write must not silently capture the next account when it finally starts.
p='core/src/main/java/com/opentune/data/connect/Connect.kt'
patch(p,'read = { withContext(Dispatchers.IO) { ConnectAccountSync.read()?.encoded } }', 'read = { owner -> withContext(Dispatchers.IO) { ConnectAccountSync.read(owner)?.encoded } }')
patch(p,'write = { group, replace -> withContext(Dispatchers.IO) {', 'write = { group, replace, owner -> withContext(Dispatchers.IO) {')
patch(p,'ConnectAccountSync.write(ConnectGroup.parse(group)!!, replace)', 'ConnectAccountSync.write(ConnectGroup.parse(group)!!, replace, owner)')
p='core/src/main/java/com/opentune/data/connect/ConnectAccountSync.kt'
patch(p,'suspend fun read(): ConnectGroup? {\n        val owner = identity()', 'suspend fun read(owner: String? = identity()): ConnectGroup? {')
patch(p,'suspend fun write(group: ConnectGroup, replace: Boolean = true) {\n        val owner = identity()', 'suspend fun write(group: ConnectGroup, replace: Boolean = true, owner: String? = identity()) {')
p='web/app/src/connect/connect.ts'
patch(p,"read: async () => (await import('./accountSync')).readSecret()", "read: async (owner) => (await import('./accountSync')).readSecret(owner)")
patch(p,'write: async (group, replace) => {', 'write: async (group, replace, owner) => {')
patch(p,"(await import('./accountSync')).write(value, replace)", "(await import('./accountSync')).write(value, replace, owner)")
p='web/app/src/connect/accountSync.ts'
patch(p,'export async function readSecret(): Promise<string | null> {\n  const identity = account();', 'export async function readSecret(identity: string = account()): Promise<string | null> {\n  checkAccount(identity);')
patch(p,'export async function write(group: ConnectGroup, replace = true): Promise<void> {\n  const identity = account();', 'export async function write(group: ConnectGroup, replace = true, identity: string = account()): Promise<void> {\n  checkAccount(identity);')
