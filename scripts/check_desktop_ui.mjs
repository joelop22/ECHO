import assert from 'node:assert/strict';
// Desktop layout integration check with fixture music and a mock native host. No real account credentials.
import { createRequire } from 'node:module';
import { spawn } from 'node:child_process';
import { mkdirSync } from 'node:fs';
import { resolve } from 'node:path';
const root=resolve('source/web/app');
const {chromium}=createRequire(resolve(root,'package.json'))('playwright');
const out=resolve('dist/desktop-ui');mkdirSync(out,{recursive:true});
const vite=spawn(process.execPath,['node_modules/vite/bin/vite.js','--host','127.0.0.1'],{cwd:root,env:{...process.env,OPENTUNE_WEB_BASE:'/'},stdio:'inherit'});
try {
for(let i=0;i<120;i++){try{if((await fetch('http://127.0.0.1:5173/')).ok)break;}catch{} await new Promise(r=>setTimeout(r,500));}
const browser=await chromium.launch({...(process.env.ECHO_CHROME?{executablePath:process.env.ECHO_CHROME}:{channel:'chrome'}),headless:true,args:['--no-sandbox']});
const page=await browser.newPage({viewport:{width:1280,height:800},reducedMotion:'reduce'});
const errors=[];page.on('pageerror',e=>errors.push(e.message));
await page.addInitScript(()=>{
 localStorage.setItem('echo:preferences:v1',JSON.stringify({opening:false}));
 localStorage.setItem('opentune:allow-gate-done','1');
 localStorage.setItem('echo:recent-searches',JSON.stringify(['Northline','Afterglow']));
 window.neptuneDesktop={platform:'win32',onCommand:()=>()=>{},onWindowState:fn=>{fn({focused:true,maximized:false,fullScreen:false});return()=>{}},windowControl:()=>{},subscribe:()=>()=>{},request:async q=>{
  let result=null;
  if(q.method==='ping')result={version:'0.6.0',protocol:1,browser:'chromium',capabilities:['yt','yt.auth','desktop.phone']};
  if(q.method==='yt.authState')result={browserSignedIn:false,connected:true,signedIn:false,active:null,accounts:[],problem:null};
  if(q.method==='desktop.phoneSignIn')result={step:'code',link:'opentune://pair/web#sample-public-code',host:'Encrypted internet connection',expiresInMs:120000};
  return {channel:'opentune-bridge',direction:'to-page',protocol:1,id:q.id,ok:true,result};
 }};
});
await page.goto('http://127.0.0.1:5173/#/home');
await page.waitForSelector('.echo-app-shell',{timeout:60000});
await page.evaluate(async()=>{
 const {queryClient}=await import('/src/lib/queryClient.ts');
 const {usePlayer}=await import('/src/state/player.ts');
 const {useAddons}=await import('/src/addons/client.ts');useAddons.setState({sources:[],locked:[]});
 const art=(a,b)=>'data:image/svg+xml,'+encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" width="600" height="600"><defs><linearGradient id="g" x2="1" y2="1"><stop stop-color="${a}"/><stop offset="1" stop-color="${b}"/></linearGradient></defs><rect width="600" height="600" fill="url(#g)"/><path d="M0 400 150 170 240 330 420 160 600 410 V600H0" fill="#041d25"/><path d="M0 430Q150 370 300 460T600 420V600H0" fill="#b4dfda" opacity=".3"/></svg>`);
 const tracks=['Blue Hour','Malare','Afterglow','Quiet Hours','Glass Horizon'].map((title,i)=>({kind:'track',id:'track'+i,videoId:'track'+i,title,artists:[{id:null,name:i===1?'Darshana':'Northline'}],album:null,durationSec:226,thumbnail:art(['#275665','#b3b3a0','#b3805e','#38485e'][i%4],'#091719'),explicit:false,index:null,plays:null,subtitle:'Northline'}));
 const playlist={kind:'playlist',id:'night-drive',title:'Night Drive',subtitle:'A late night soundtrack for the open road',thumbnail:art('#254b55','#768480'),artists:[]};
 queryClient.setQueryData(['music','home'],{pages:[{data:[{title:'Your playlists',items:[playlist,...tracks.slice(1,4)]},{title:'Made for your evening',items:tracks.slice(0,4)},{title:'Recently played',items:tracks.slice(1,5)}],next:null}],pageParams:[null]});
 queryClient.setQueryData(['music','library','recent'],{pages:[{data:{tracks},next:null}],pageParams:[null]});
 const {useLyricsSettings}=await import('/src/lyrics/settings.ts');
 const settings=useLyricsSettings.getState(),order=settings.order.filter(id=>!settings.disabled.includes(id)).join(',');
 const {writeTtml}=await import('/src/lyrics/ttml.ts'),{line}=await import('/src/lyrics/model.ts');
 const lines=['The fog keeps secrets','Let the city fade','Into the blue'].map((text,i)=>line(i*4000,text,{sungUntilMs:(i+1)*4000}));
 const ttml=writeTtml(lines);
 queryClient.setQueryData(['lyrics','track0','Blue Hour','Northline',null,order,settings.preferSyllables],{source:'lrclib',label:'Fixture lyrics',lines,ttml,wordSynced:false,synced:true});
 usePlayer.setState({nowPlaying:{videoId:'track0',title:'Blue Hour',artist:'Northline',artworkUrl:tracks[0].thumbnail,durationSec:226,streamInfo:null},queue:tracks.map((track,i)=>({id:'q'+i,track,tier:'context',source:{type:'home',title:'Night Drive'}})),index:0,status:'paused',error:null});
});
await page.waitForSelector('.echo-desktop-hero');
await page.waitForTimeout(600);
for(const [width,height] of [[1920,1080],[1280,800],[900,650]]){
 await page.setViewportSize({width,height});await page.waitForTimeout(100);
 const bounds=await page.evaluate(()=>{
  const r=s=>{const b=document.querySelector(s).getBoundingClientRect();return{x:b.x,y:b.y,right:b.right,bottom:b.bottom,width:b.width,height:b.height}};
  return {main:r('#scrollable-page'),footer:r('.echo-desktop-footer'),nav:r('.echo-capsule'),mini:r('.echo-mini-player'),hero:r('.echo-desktop-hero'),now:r('.echo-desktop-now'),viewport:[innerWidth,innerHeight],overflow:document.documentElement.scrollWidth>innerWidth};
 });
 assert.ok(bounds.main.bottom<=bounds.footer.y+1,JSON.stringify(bounds));
 assert.ok(bounds.mini.bottom<bounds.nav.y,JSON.stringify(bounds));
 assert.ok(bounds.nav.bottom<=height,JSON.stringify(bounds));
 assert.equal(bounds.overflow,false);assert.ok(bounds.hero.width>350);
 await page.screenshot({path:resolve(out,`home-${width}.png`)});
 console.log(`${width}x${height}: footer and player clear the feed, no page overflow`);
}
await page.setViewportSize({width:1280,height:800});
await page.getByRole('button',{name:'Open full player'}).first().click();
await page.waitForTimeout(900);
assert.ok(await page.getByRole('dialog',{name:'Now playing',exact:true}).isVisible());
assert.ok(await page.locator('.echo-player-main-nav').isVisible());
await page.screenshot({path:resolve(out,'player.png')});
await page.emulateMedia({reducedMotion:'no-preference'});
await page.getByRole('button',{name:'Night',exact:true}).click();
await page.waitForSelector('.echo-night-view[data-mode="Lyrics"]');
await page.waitForFunction(()=>document.querySelector('am-lyrics[data-night]')?.shadowRoot?.querySelectorAll('.lyrics-line').length>1);
await page.evaluate(async()=>{const el=document.querySelector('am-lyrics[data-night]');el.currentTime=4500;await el.updateComplete;});
await page.waitForFunction(()=>{const el=document.querySelector('am-lyrics[data-night]')?.shadowRoot?.querySelector('.lyrics-line.active');if(!el)return false;const b=el.getBoundingClientRect();return Math.abs((b.top+b.bottom)/2-innerHeight/2)<65;});
const blur=await page.evaluate(()=>{const el=document.querySelector('am-lyrics[data-night]');const root=el.shadowRoot;const active=root.querySelector('.lyrics-line.active');const other=root.querySelector('.lyrics-line:not(.active):not(.pre-active):not(.lyrics-gap)');return {enabled:el.hasAttribute('data-echo-blur'),active:active?getComputedStyle(active).filter:null,other:other?getComputedStyle(other).filter:null};});
assert.equal(blur.enabled,true);assert.equal(blur.active,'none');assert.notEqual(blur.other,'none');
await page.screenshot({path:resolve(out,'night-lyrics.png')});
await page.evaluate(async()=>{const {useDesktopFeatures}=await import('/src/echo/desktopV6.ts');useDesktopFeatures.getState().update({nightMode:'Artwork',nightBrightness:40});});
await page.waitForSelector('.echo-night-artwork');
assert.equal(await page.locator('.echo-night-content').evaluate(el=>getComputedStyle(el).opacity),'0.4');
await page.screenshot({path:resolve(out,'night-artwork.png')});
await page.evaluate(async()=>{const {useDesktopFeatures}=await import('/src/echo/desktopV6.ts');useDesktopFeatures.getState().update({nightMode:'Black screen',nightBrightness:100});});
await page.waitForSelector('.echo-night-view[data-mode="Black screen"]');
assert.deepEqual(await page.locator('.echo-night-view').evaluate(el=>({children:el.childElementCount,bg:getComputedStyle(el).backgroundColor,width:el.clientWidth,height:el.clientHeight})),{children:0,bg:'rgb(0, 0, 0)',width:1280,height:800});
await page.screenshot({path:resolve(out,'night-black.png')});
await page.keyboard.press('Escape');
assert.ok(await page.getByRole('dialog',{name:'Now playing',exact:true}).isVisible());
assert.equal(await page.locator('.echo-night-view').count(),0);
await page.emulateMedia({reducedMotion:'reduce'});
await page.getByRole('button',{name:'Close player',exact:true}).click();await page.waitForTimeout(400);
await page.goto('http://127.0.0.1:5173/#/search');
await page.getByRole('button',{name:'Clear all',exact:true}).click();
assert.deepEqual(await page.evaluate(()=>JSON.parse(localStorage.getItem('echo:recent-searches'))),[]);
await page.getByRole('button',{name:'Undo',exact:true}).click();
assert.ok(await page.getByRole('button',{name:'Northline',exact:true}).isVisible());
await page.screenshot({path:resolve(out,'search.png')});
await page.goto('http://127.0.0.1:5173/#/echo/appearance');
await page.getByRole('button',{name:'Artwork',exact:true}).click();
await page.locator('#echo-night-brightness').fill('35');
assert.equal(await page.evaluate(()=>JSON.parse(localStorage.getItem('echo:desktop:v6')).nightBrightness),35);
await page.screenshot({path:resolve(out,'appearance.png')});
await page.goto('http://127.0.0.1:5173/#/echo/accounts');
await page.getByRole('button',{name:'Sign in to YouTube Music',exact:true}).click();
await page.waitForSelector('.echo-auth-qr');
await page.screenshot({path:resolve(out,'sign-in.png')});
assert.ok(await page.getByText('different networks',{exact:false}).count());
console.log('Account screen opens internet QR dialog');console.log('Page errors',errors);
assert.deepEqual(errors,[]);
await browser.close();

} finally {vite.kill();}
