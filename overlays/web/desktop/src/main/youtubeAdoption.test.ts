import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import type { YtAuthState } from '@opentune/shared/bridge';
import type { Vault } from './vault.ts';
import { YouTubeSession } from './youtube.ts';

const signedOut: YtAuthState = {browserSignedIn: false, connected: true, signedIn: false, accounts: [], active: null, problem: null};
const signedIn = {...signedOut, browserSignedIn: true, signedIn: true};
function rig() {
 const dir = mkdtempSync(join(tmpdir(), 'echo-adoption-'));
 const values = new Map<string,string>([['yt.session','SAPISID=old-account']]);
 const vault = {get: (key: string) => values.get(key) ?? null, set: async (key: string, value: string | null) => {if(value === null)values.delete(key);else values.set(key,value);}} as unknown as Vault;
 const session = new YouTubeSession(vault, join(dir,'youtube.json'));
 return {session, values, dir, clean: () => rmSync(dir,{recursive:true,force:true})};
}
test('an invalid account restores the previous saved session and keeps cookies out of preferences',async()=>{
 const {session,values,dir,clean}=rig();
 try {
  session.authState=async()=>signedOut;
  assert.equal(await session.adopt('SAPISID=rejected'),false);
  assert.equal(values.get('yt.session'),'SAPISID=old-account');
  assert.ok(!readFileSync(join(dir,'youtube.json'),'utf8').includes('SAPISID'));
 } finally {clean();}
});
test('cancellation during validation rolls back; the next QR is serialized and can succeed',async()=>{
 const {session,values,clean}=rig();
 try {
  let active=true,finish: (()=>void)|undefined;
  session.authState=async()=>{await new Promise<void>(r=>{finish=r;});return signedIn;};
  const first=session.adopt('SAPISID=cancelled',()=>active);
  while(!finish)await new Promise(r=>setTimeout(r,1));
  const second=session.adopt('SAPISID=accepted');
  active=false;session.authState=async()=>signedIn;finish();
  assert.equal(await first,false);assert.equal(await second,true);
  assert.equal(values.get('yt.session'),'SAPISID=accepted');
 } finally {clean();}
});
test('a code cancelled before its validation turn cannot touch the vault',async()=>{
 const {session,values,clean}=rig();
 try {assert.equal(await session.adopt('SAPISID=cancelled',()=>false),false);assert.equal(values.get('yt.session'),'SAPISID=old-account');}
 finally {clean();}
});
