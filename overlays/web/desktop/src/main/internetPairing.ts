import { createHash, randomBytes } from 'node:crypto';
import { schnorr } from '@noble/curves/secp256k1.js';
import { fromBase64Url, shareKey, shareOpen, sharePacketOf, shareSeal, shareTag, toBase64Url, SHARE_KIND, SHARE_TTL_MS } from '@opentune/shared/share';
import { isSession } from './pairing.ts';

/** No device wall clock is embedded in v2; the receiver owns the deadline. */
export function internetOfferLink(publicKey: string, lifetimeMs: number): string {
  const ttl = Math.max(1_000, Math.min(SHARE_TTL_MS, lifetimeMs));
  return `opentune://pair/web#${toBase64Url(new TextEncoder().encode(`w2|${ttl}|${publicKey}|youtube`))}`;
}

export const AUTH_RELAYS = ['wss://relay.damus.io', 'wss://nos.lol', 'wss://relay.nostr.net', 'wss://relay.primal.net', 'wss://nostr.mom'];
export interface RelaySocket {
  readyState: number;
  onopen: (() => void) | null;
  onmessage: ((event: { data: unknown }) => void) | null;
  onclose: (() => void) | null;
  onerror: (() => void) | null;
  send(data: string): void;
  close(): void;
}
export type RelayFactory = (url: string) => RelaySocket;
const socket: RelayFactory = url => new WebSocket(url) as unknown as RelaySocket;
export class InternetPairingError extends Error {
  readonly reason: 'expired' | 'stopped' | 'bad-session' | 'internal';
  constructor(reason: 'expired' | 'stopped' | 'bad-session' | 'internal') { super(`Phone sign-in: ${reason}`); this.reason = reason; }
}

/** The private key and plaintext session stay in Electron's main process. */
export class InternetPairingReceiver {
  readonly offer: { link: string; expires: number };
  private readonly mine: CryptoKeyPair;
  private readonly publicBytes: Uint8Array;
  private readonly tag: string;
  private readonly factory: RelayFactory;
  private readonly urls: readonly string[];
  private readonly sockets = new Set<RelaySocket>();
  private readonly timers = new Set<ReturnType<typeof setTimeout>>();
  private end: ((error: InternetPairingError) => void) | null = null;
  private stopped = false;
  private used = false;
  private waiting = false;
  private accepted = false;
  private answerEveryMs = 1_000;
  private readonly deadline: number;
  private constructor(mine: CryptoKeyPair, bytes: Uint8Array, tag: string, expires: number, lifetimeMs: number, factory: RelayFactory, urls: readonly string[]) {
    this.mine = mine; this.publicBytes = bytes; this.tag = tag; this.factory = factory; this.urls = urls;
    this.deadline = performance.now() + lifetimeMs;
    this.offer = { link: internetOfferLink(toBase64Url(bytes), lifetimeMs), expires };
  }
  static async start(factory: RelayFactory = socket, urls: readonly string[] = AUTH_RELAYS, lifetimeMs = SHARE_TTL_MS, answerEveryMs = 1_000): Promise<InternetPairingReceiver> {
    const mine = await crypto.subtle.generateKey({ name: 'ECDH', namedCurve: 'P-256' }, false, ['deriveBits']);
    const bytes = new Uint8Array(await crypto.subtle.exportKey('raw', mine.publicKey));
    const receiver = new InternetPairingReceiver(mine, bytes, await shareTag(toBase64Url(bytes)), Date.now() + lifetimeMs, lifetimeMs, factory, urls);
    receiver.answerEveryMs = answerEveryMs;
    return receiver;
  }
  valid(): boolean { return !this.stopped && performance.now() < this.deadline; }
  private later(ms: number, action: () => void): void {
    const timer = setTimeout(() => { this.timers.delete(timer); action(); }, Math.max(0, ms));
    this.timers.add(timer);
  }
  private destroy(): void {
    this.stopped = true;
    this.timers.forEach(clearTimeout); this.timers.clear();
    for (const ws of this.sockets) { ws.onclose = null; ws.onerror = null; ws.onmessage = null; ws.onopen = null; ws.close(); }
    this.sockets.clear(); this.end = null;
  }
  close(): void {
    // Done dismisses the dialog before the phone hears the answer. Finish
    // the bounded acknowledgement retries before disposing those sockets.
    if (this.accepted) return;
    this.end?.(new InternetPairingError('stopped')); this.destroy();
  }
  receive(adopt: (cookie: string) => boolean | Promise<boolean>): Promise<void> {
    if (this.waiting || this.stopped) return Promise.reject(new InternetPairingError('stopped'));
    this.waiting = true;
    return new Promise<void>((resolve, reject) => {
      this.end = reject;
      let queue = Promise.resolve();
      let answerFrame: string | null = null;
      const fail = (reason: 'expired' | 'bad-session' | 'internal') => {
        if (this.accepted || this.stopped) return;
        reject(new InternetPairingError(reason)); this.destroy();
      };
      const publish = (frame: string) => { for (const ws of this.sockets) if (ws.readyState === 1) ws.send(frame); };
      const handle = async (data: unknown) => {
        if (this.stopped || this.used || typeof data !== 'string' || data.length > 48_000 || !this.valid()) return;
        let parsed: unknown; try { parsed = JSON.parse(data); } catch { return; }
        if (!Array.isArray(parsed) || parsed[0] !== 'EVENT') return;
        const event = parsed[2] as { kind?: number; content?: string; tags?: unknown[] } | undefined;
        if (event?.kind !== SHARE_KIND || typeof event.content !== 'string' || !event.tags?.some(t => Array.isArray(t) && t[0] === 't' && t[1] === this.tag)) return;
        const packet = sharePacketOf(event.content); if (!packet) return;
        let key: CryptoKey;
        let cookie: unknown;
        try {
          const phone = fromBase64Url(packet.k);
          key = await shareKey(this.mine.privateKey, phone, this.publicBytes, phone);
          const plain = await shareOpen(key, fromBase64Url(packet.s), 'extras');
          try { cookie = (JSON.parse(new TextDecoder().decode(plain)) as { youtube?: { cookie?: unknown } }).youtube?.cookie; }
          finally { plain.fill(0); }
        } catch { return; } // not authenticated for this code: keep waiting
        if (!this.valid() || this.stopped) return;
        if (typeof cookie !== 'string' || !isSession(cookie)) return fail('bad-session');
        this.used = true;
        try { if (!await adopt(cookie)) { this.used = false; return fail('bad-session'); } }
        catch { this.used = false; return fail('internal'); }
        if (this.stopped) return;
        const answer = toBase64Url(await shareSeal(key, new TextEncoder().encode('youtube'), 'ack'));
        const unsigned = { pubkey: '', created_at: Math.floor(Date.now() / 1000), kind: SHARE_KIND, tags: [['t', this.tag]], content: JSON.stringify({ a: answer }) };
        const secret = randomBytes(32); unsigned.pubkey = Buffer.from(schnorr.getPublicKey(secret)).toString('hex');
        const id = createHash('sha256').update(JSON.stringify([0, unsigned.pubkey, unsigned.created_at, unsigned.kind, unsigned.tags, unsigned.content])).digest();
        const signed = { ...unsigned, id: id.toString('hex'), sig: Buffer.from(schnorr.sign(id, secret)).toString('hex') }; secret.fill(0);
        this.accepted = true;
        const frame = JSON.stringify(['EVENT', signed]); answerFrame = frame;
        const answerAgain = (left: number) => { publish(frame); if (left > 1) this.later(this.answerEveryMs, () => answerAgain(left - 1)); else this.destroy(); };
        answerAgain(5); resolve();
      };
      const connect = (url: string, delay = 1_000) => {
        if (this.stopped || (!this.accepted && !this.valid())) return;
        let ws: RelaySocket;
        try { ws = this.factory(url); } catch { this.later(delay, () => connect(url, Math.min(delay * 2, 10_000))); return; }
        this.sockets.add(ws);
        ws.onopen = () => { if (this.stopped) return ws.close(); if (answerFrame) { ws.send(answerFrame); return; } ws.send(JSON.stringify(['REQ', 'echo-sign-in', { kinds: [SHARE_KIND], '#t': [this.tag] }])); };
        ws.onmessage = event => { queue = queue.then(() => handle(event.data)).catch(() => { fail('internal'); }); };
        ws.onerror = () => { ws.close(); };
        ws.onclose = () => { this.sockets.delete(ws); if (!this.stopped) this.later(delay, () => connect(url, Math.min(delay * 2, 10_000))); };
      };
      this.later(this.deadline - performance.now(), () => fail('expired'));
      for (const url of this.urls) connect(url);
    });
  }
}
