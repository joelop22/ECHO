"""ECHO's approved, encrypted YouTube Music session handoff over internet relays."""
from pathlib import Path
import sys
root=Path(sys.argv[1])
def change(path,old,new):
 p=root/path;s=p.read_text()
 if old not in s:raise SystemExit(f'Cross-network patch no longer applies: {path}: {old[:60]}')
 p.write_text(s.replace(old,new,1))
p='web/desktop/src/main/bridge.ts'
change(p,"import { PairingError, PairingReceiver, linkOf } from './pairing.ts';", "import { InternetPairingError, InternetPairingReceiver } from './internetPairing.ts';")
change(p,'private pairing: PairingReceiver | null = null','private pairing: InternetPairingReceiver | null = null;\n  private pairingEpoch = 0')
change(p, '        const pairing = this.pairing;', '        this.pairingEpoch++;\n        const pairing = this.pairing;')
f=root/p;s=f.read_text();a=s.index('  private async startPhoneSignIn():');b=s.index('\n  private async addonFetch(',a)
s=s[:a]+'''  private async startPhoneSignIn(): Promise<PhoneSignInState> {
    const epoch = ++this.pairingEpoch;
    const previous = this.pairing; this.pairing = null; previous?.close();
    let receiver: InternetPairingReceiver;
    try { receiver = await InternetPairingReceiver.start(); }
    catch { return epoch === this.pairingEpoch ? this.setPhone({ step: 'failed', reason: 'internal' }) : this.phone; }
    if (epoch !== this.pairingEpoch) { receiver.close(); return this.phone; }
    this.pairing = receiver;
    const showing = this.setPhone({ step: 'code', link: receiver.offer.link, host: 'Encrypted internet connection', expiresInMs: 120_000 });
    receiver.receive(cookie => this.deps.youtube.adopt(cookie, () => this.pairing === receiver && receiver.valid())).then(
      async () => {
        if (this.pairing !== receiver) return;
        this.pairing = null;
        this.setPhone({ step: 'done' });
        const state = await this.deps.youtube.authState(true).catch(() => null);
        if (state) this.deps.broadcast({ event: 'yt.authState', data: state });
      },
      (error: unknown) => {
        if (this.pairing !== receiver) return;
        this.pairing = null;
        this.setPhone({ step: 'failed', reason: error instanceof InternetPairingError ? error.reason : 'internal' });
      },
    );
    return showing;
  }
''' + s[b:];f.write_text(s)
p='web/desktop/src/main/youtube.ts'
change(p,'constructor(vault: Vault, prefsFile: string)', 'constructor(vault: Vault, prefsFile: string, userAgent?: string)')
change(p, '  private readonly vault: Vault;', '  private readonly vault: Vault;\n  private readonly userAgent?: string;')
change(p, '    this.vault = vault;', '    this.vault = vault;\n    this.userAgent = userAgent;')
change(p,"headers.set('Cookie', cookie);", "headers.set('Cookie', cookie);\n        if (this.userAgent) headers.set('User-Agent', this.userAgent);")
change(p,'  /** Forgets the session on this computer', '''  /** Validate with YouTube before reporting success. A cancelled or invalid
   * handoff restores the previously signed-in account instead of losing it. */
  private adoption: Promise<unknown> = Promise.resolve();
  async adopt(cookie: string, active: () => boolean = () => true): Promise<boolean> {
    const task = this.adoption.then(() => this.adoptOne(cookie, active));
    this.adoption = task.catch(() => undefined);
    return task;
  }
  private async adoptOne(cookie: string, active: () => boolean): Promise<boolean> {
    if (!active()) return false;
    const previous = this.cookie();
    const prefs = this.prefs.get().prefs;
    try {
      await this.vault.set(SESSION_KEY, cookie);
      this.prefs.set({ prefs: { connected: true, selectedChannelId: null } });
      invalidateAccounts();
      const state = await this.authState(true);
      if (!state.signedIn || !active()) throw new Error('Session was not accepted');
      return true;
    } catch {
      await this.vault.set(SESSION_KEY, previous);
      this.prefs.set({ prefs });
      invalidateAccounts();
      return false;
    }
  }

  /** Forgets the session on this computer''')
change('web/desktop/src/main/index.ts', "new YouTubeSession(vault, join(data, 'youtube.json'))", "new YouTubeSession(vault, join(data, 'youtube.json'), chromeAgent(session.getUserAgent()))")
# Android's existing P-256 + HKDF + AES-GCM protocol gains one explicitly
# selectable kind. Existing Discord/Last.fm transfers and LAN codes stay valid.
p='core/src/main/java/com/opentune/data/account/SessionPairing.kt'
change(p,'class PairingExtras(val discord: Discord? = null, val lastFm: LastFm? = null)', 'class PairingExtras(val discord: Discord? = null, val lastFm: LastFm? = null, val youtube: String? = null)')
change(p,'if (lastFm != null) add(LASTFM) }','if (lastFm != null) add(LASTFM); if (youtube != null) add(YOUTUBE) }')
change(p,'discord == null && lastFm == null','discord == null && lastFm == null && youtube == null')
change(p,'lastFm.takeIf { LASTFM in allowed })','lastFm.takeIf { LASTFM in allowed }, youtube.takeIf { YOUTUBE in allowed })')
change(p,'    fun encode(): ByteArray = buildJsonObject {','    fun encode(): ByteArray = buildJsonObject {\n        youtube?.let { putJsonObject(YOUTUBE) { put("cookie", it) } }')
change(p,'        val KINDS = setOf(DISCORD, LASTFM)','        const val YOUTUBE = "youtube"\n        val KINDS = setOf(DISCORD, LASTFM, YOUTUBE)')
change(p,'            return PairingExtras(discord, lastFm)', '''            val youtube = (o[YOUTUBE] as? JsonObject)?.text("cookie")?.takeIf {
                it.length in 1..16000 && it.none { c -> c == '\\r' || c == '\\n' || c == '\\u0000' } && AccountStore.hasSession(it)
            }
            return PairingExtras(discord, lastFm, youtube)''')
p='app/src/main/java/com/opentune/ui/account/PairingDialogs.kt'
change(p,'    val hasDiscord = discordAccount != null', '''    val youtubeName = AccountStore.account.value?.let { it.email.ifBlank { it.name } } ?: "YouTube Music"
    val hasYouTube = PairingExtras.YOUTUBE in take && Innertube.cookie?.let(AccountStore::hasSession) == true
    var youtube by mutableStateOf(hasYouTube)
    val hasDiscord = discordAccount != null''')
change(p,'val offered: Boolean get() = hasDiscord || lastFmName != null','val offered: Boolean get() = hasYouTube || hasDiscord || lastFmName != null')
change(p,'val any: Boolean get() = (discord && hasDiscord) || (lastFm && lastFmName != null)','val any: Boolean get() = (youtube && hasYouTube) || (discord && hasDiscord) || (lastFm && lastFmName != null)')
change(p,'        if (lastFm && lastFmName != null) LastFm.shared() else null,','        if (lastFm && lastFmName != null) LastFm.shared() else null,\n        if (youtube && hasYouTube) Innertube.cookie else null,')
change(p,'private fun ShareChoiceRows(choices: ShareChoices, enabled: Boolean) {','private fun ShareChoiceRows(choices: ShareChoices, enabled: Boolean) {\n    if (choices.hasYouTube) AlsoShare("YouTube Music · ${choices.youtubeName}", choices.youtube, enabled) { choices.youtube = it }')
change(p,'listOfNotNull("Discord".takeIf', 'listOfNotNull("YouTube Music".takeIf { PairingExtras.YOUTUBE in kinds }, "Discord".takeIf')
f=root/p;s=f.read_text().replace('Sign in the web player','Sign in to ECHO').replace("Share this phone's sign-ins with the ECHO web player? Approve only if you just scanned the code in your own browser.", "Sign in to ECHO on your computer using this account? Approve only if this is the code you just opened on your own computer.").replace("This phone isn't signed in to anything the web player asked for. Sign in to Discord on this phone first.", "Sign in to YouTube Music on this phone first, then scan a new code from your computer.").replace('Sealed so that only the ECHO extension in that browser can open it. The web page and the relays that carry it see none of it.', 'Encrypted for the device that made this code. Internet relays cannot read your sign-in. The devices can use different Wi-Fi or mobile networks.')
s=s.replace('The web player is signed in to {0}.', 'ECHO is signed in to {0}.')
f.write_text(s)
# Both the in-app scanner and ordinary Android deep links show the same
# account-consent sheet; scanning a link never authorizes a transfer by itself.
p='app/src/main/java/com/opentune/ui/EchoDevices.kt'
change(p, '        val code = ConnectGroup.parse(text)', '''        if (com.opentune.ui.account.PairingLinks.receive(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(text)))) return@QrScannerDialog
        val code = ConnectGroup.parse(text)''')
change(p,'        item { Spacer(Modifier.height(18.dp)); EchoMenu("Pair a device manually", AppIcons.QrCodeScanner)', '        item { EchoMenu("Sign in a computer", AppIcons.QrCodeScanner, "Scan the sign-in QR shown by ECHO on your PC") { scanning = true } }\n        item { Spacer(Modifier.height(18.dp)); EchoMenu("Pair a device manually", AppIcons.QrCodeScanner)')
print('Encrypted internet sign-in, account consent and QR routing applied')

# Ephemeral sign-in events use a unique one-time tag. A wall-clock 'since'
# filter can hide a valid phone packet when either device clock is ahead.
change('core/src/main/java/com/opentune/data/account/WebShare.kt', '            put("since", System.currentTimeMillis() / 1000 - 10)\n', '')
