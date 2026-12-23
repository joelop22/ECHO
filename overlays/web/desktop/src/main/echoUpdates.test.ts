import assert from 'node:assert/strict';
import {test} from 'node:test';
import {createHash,generateKeyPairSync,sign} from 'node:crypto';
import {mkdtempSync,readFileSync,writeFileSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {Updater,LATEST_RELEASE,pickAsset} from './updates.ts';
function fixture(corrupt=false){
 const key=generateKeyPairSync('ed25519'),body=Buffer.from('checked ECHO installer');
 const name='ECHO-Setup-0.7.2-x64.exe',sumsName='ECHO-desktop-v0.7.2-SHA256SUMS.txt';
 const sums=Buffer.from(`${createHash('sha256').update(body).digest('hex')}  ${name}\n`);
 const files=new Map([[name,corrupt?Buffer.from('damaged ECHO installer'):body],[sumsName,sums],[sumsName+'.sig',Buffer.from(sign(null,sums,key.privateKey).toString('base64'))]]);
 const base='https://github.com/joelop22/ECHO/releases/download/v0.7.2/';
 let installed=0;const saved:{auto:boolean;wifiOnly?:boolean;downloadAuto?:boolean;installOnQuit?:boolean}={auto:true};
 const updater=new Updater({version:'0.7.1',host:{platform:'win32',arch:'x64',execPath:'C:\\ECHO\\ECHO.exe'},publicKey:key.publicKey.export({type:'spki',format:'pem'}).toString(),downloadDir:mkdtempSync(join(tmpdir(),'echo-update-')),settings:{get:()=>saved,set:change=>Object.assign(saved,change)},changed:()=>{},install:async()=>{installed++;return 'Installed';},fetch:(async(input)=>{
  const url=String(input);
  if(url===LATEST_RELEASE)return new Response(JSON.stringify({tag_name:'v0.7.2',html_url:'https://github.com/joelop22/ECHO/releases/tag/v0.7.2',assets:[...files].map(([name,bytes])=>({name,size:bytes.length,browser_download_url:base+name}))}));
  const data=files.get(url.slice(base.length));return data?new Response(data):new Response('',{status:404});
 }) as typeof fetch});
 return {updater,saved,installed:()=>installed};
}
test('new Windows installer is selected ahead of APKs and checksum files',()=>{const name='ECHO-Setup-0.7.2-x64.exe';assert.equal(pickAsset([{name,url:'https://x',size:2},{name:'ECHO-TV-0.7.2.apk',url:'https://x',size:2}],{platform:'win32',arch:'x64',execPath:''})?.asset.name,name)});
test('download stages without closing ECHO, then explicit apply installs checked bytes',async()=>{const f=fixture();await f.updater.check();const state=await f.updater.downloadUpdate();assert.equal(state.step,'ready');assert.equal(f.installed(),0);assert.equal((await f.updater.install()).step,'opened');assert.equal(f.installed(),1)});
test('a damaged signed download cannot become ready or execute',async()=>{const f=fixture(true);await f.updater.check();assert.equal((await f.updater.downloadUpdate()).step,'available');assert.equal(f.installed(),0)});
test('update options persist without changing automatic checks',()=>{const f=fixture();f.updater.setOptions({wifiOnly:false,installOnQuit:false,downloadAuto:false});assert.equal(f.saved.auto,true);assert.equal(f.updater.current.wifiOnly,false);assert.equal(f.saved.installOnQuit,false)});
