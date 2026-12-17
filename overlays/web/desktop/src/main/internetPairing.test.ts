import { test } from 'node:test';
import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { schnorr } from '@noble/curves/secp256k1.js';
import { fromBase64Url, toBase64Url, shareKey, shareSeal, shareOpen, shareTag, SHARE_KIND } from '@opentune/shared/share';
import { InternetPairingReceiver, internetOfferLink, type RelaySocket } from './internetPairing.ts';

class Relay implements RelaySocket {
  readyState = 0;
  onopen: (() => void) | null = null;
  onmessage: ((event: {data: unknown}) => void) | null = null;
  onclose: (() => void) | null = null;
  onerror: (() => void) | null = null;
  sent: unknown[][] = [];
  send(text: string) { this.sent.push(JSON.parse(text)); }
  close() { this.readyState = 3; this.onclose?.(); }
  open() { this.readyState = 1; this.onopen?.(); }
  deliver(event: unknown) { this.onmessage?.({data: JSON.stringify(['EVENT', 'echo-sign-in', event])}); }
}
const cookie = 'SAPISID=echo-test-session; HSID=echo-test';
const pause = (ms = 10) => new Promise<void>(r => setTimeout(r, ms));
async function closed(relays: Relay[]) {
  const end = performance.now() + 1_000;
  while (relays.some(r => r.readyState !== 3) && performance.now() < end) await pause();
  assert.ok(relays.every(r => r.readyState === 3), 'acknowledgement retries must finish and close the sockets');
}
async function rig(ttl = 2_000) {
  const relays: Relay[] = [];
  const receiver = await InternetPairingReceiver.start(() => { const r = new Relay(); relays.push(r); return r; }, ['wss://phone-relay.example', 'wss://pc-relay.example'], ttl, 5);
  return {receiver, relays};
}
async function phone(link: string, value = cookie, purpose = 'extras') {
  const payload = new TextDecoder().decode(fromBase64Url(link.split('#')[1]!)).split('|');
  assert.equal(payload[0], 'w2'); assert.ok(Number(payload[1]) <= 120_000); assert.equal(payload[3], 'youtube');
  const pc = fromBase64Url(payload[2]!);
  const mine = await crypto.subtle.generateKey({name: 'ECDH', namedCurve: 'P-256'}, false, ['deriveBits']);
  const pub = new Uint8Array(await crypto.subtle.exportKey('raw', mine.publicKey));
  const key = await shareKey(mine.privateKey, pc, pc, pub);
  const packet = {k: toBase64Url(pub), s: toBase64Url(await shareSeal(key, new TextEncoder().encode(JSON.stringify({youtube: {cookie: value}})), purpose))};
  return {key, event: {kind: SHARE_KIND, tags: [['t', await shareTag(payload[2]!)]], content: JSON.stringify(packet)}};
}

test('internet handoff adopts once and returns a decryptable signed acknowledgement on all relays', async () => {
  const {receiver, relays} = await rig();
  let calls = 0;
  const done = receiver.receive(value => { assert.equal(value, cookie); calls++; return true; });
  relays.forEach(r => r.open());
  assert.ok(relays.every(r => r.sent[0]?.[0] === 'REQ'));
  const p = await phone(receiver.offer.link);
  relays.forEach(r => {r.deliver(p.event); r.deliver(p.event);});
  await done; receiver.close(); await closed(relays);
  assert.equal(calls, 1);
  for (const r of relays) {
    const frame = r.sent.find(f => f[0] === 'EVENT')!;
    const e = frame[1] as {content: string; sig: string; id: string; pubkey: string};
    assert.ok(schnorr.verify(Buffer.from(e.sig, 'hex'), Buffer.from(e.id, 'hex'), Buffer.from(e.pubkey, 'hex')));
    const answer = JSON.parse(e.content) as {a: string};
    assert.equal(new TextDecoder().decode(await shareOpen(p.key, fromBase64Url(answer.a), 'ack')), 'youtube');
    assert.equal(r.readyState, 3);
  }
});

test('another QR key, wrong purpose, malformed packets and wrong tags cannot sign in', async () => {
  const {receiver, relays} = await rig();
  const other = await rig();
  let calls = 0;
  const done = receiver.receive(() => { calls++; return true; });
  relays.forEach(r => r.open());
  const bad = await phone(other.receiver.offer.link);
  const good = await phone(receiver.offer.link);
  relays[0]!.deliver({...bad.event, tags: good.event.tags});
  relays[0]!.deliver((await phone(receiver.offer.link, cookie, 'answer')).event);
  relays[0]!.deliver({...good.event, tags: [['t','wrong']]});
  relays[0]!.deliver({...good.event, content: '{'});
  await pause(); assert.equal(calls, 0);
  relays[1]!.deliver(good.event); await done; await closed(relays);
  assert.equal(calls, 1); other.receiver.close();
});

test('expiry and cancellation close every socket and cannot accept a later packet', async () => {
  for (const cancel of [false, true]) {
    const {receiver, relays} = await rig(40);
    let calls = 0;
    const done = receiver.receive(() => { calls++; return true; });
    const checked = assert.rejects(done, {reason: cancel ? 'stopped' : 'expired'});
    relays.forEach(r => r.open());
    const p = await phone(receiver.offer.link);
    if (cancel) receiver.close();
    await checked; relays[0]!.deliver(p.event);
    assert.equal(calls, 0); assert.ok(relays.every(r => r.readyState === 3));
  }
});

test('a rejected YouTube account is not acknowledged as signed in', async () => {
  const {receiver, relays} = await rig();
  const done = receiver.receive(() => false);
  const checked = assert.rejects(done, {reason: 'bad-session'});
  relays.forEach(r => r.open()); relays[0]!.deliver((await phone(receiver.offer.link)).event);
  await checked;
  assert.ok(relays.every(r => r.sent.every(f => f[0] !== 'EVENT')));
});


test('the exact desktop QR fixture is shared with the Android parser and route tests', () => {
  const fixture = readFileSync(new URL('../../../../core/src/test/resources/echo/desktop-qr.txt', import.meta.url), 'utf8').trim();
  const pub = 'BGv4XV_oRZixDKYZnsCczX013NcZX90dx3N6DGcAbvJRuVLyXuwd7tH8oZGDiZBGY1fTFK37fpdguNmvyPOala0';
  assert.equal(internetOfferLink(pub, 120_000), fixture);
});

test('changing the PC wall clock cannot extend the receiver deadline or hide phone replies', async () => {
  const {receiver, relays} = await rig(40);
  const original = Date.now;
  const done = receiver.receive(() => true);
  const checked = assert.rejects(done, {reason: 'expired'});
  try {
    Date.now = () => original() + 86_400_000;
    relays.forEach(r => r.open());
    for (const r of relays) {
      const filter = r.sent[0]![2] as Record<string, unknown>;
      assert.equal(filter.since, undefined);
    }
    assert.equal(receiver.valid(), true);
    Date.now = () => original() - 86_400_000;
    await checked;
    assert.equal(receiver.valid(), false);
  } finally { Date.now = original; receiver.close(); }
});
