import assert from 'node:assert/strict';
// Desktop layout integration check with fixture music and a mock native host. No real account credentials.
import { createRequire } from 'node:module';
import { spawn } from 'node:child_process';
import { mkdirSync } from 'node:fs';
import { resolve } from 'node:path';
const root=resolve('source/web/app');
const {chromium}=createRequire(resolve(root,'package.json'))('playwright');
const buildVersion=process.env.ECHO_VERSION||'0.7.0';
const out=resolve('dist/desktop-ui');mkdirSync(out,{recursive:true});
const vite=spawn(process.execPath,['node_modules/vite/bin/vite.js','--host','127.0.0.1'],{cwd:root,env:{...process.env,OPENTUNE_WEB_BASE:'/'},stdio:'inherit'});
try {
for(let i=0;i<120;i++){try{if((await fetch('http://127.0.0.1:5173/')).ok)break;}catch{} await new Promise(r=>setTimeout(r,500));}
const browser=await chromium.launch({...(process.env.ECHO_CHROME?{executablePath:process.env.ECHO_CHROME}:{channel:'chrome'}),headless:true,args:['--no-sandbox']});
const page=await browser.newPage({viewport:{width:1280,height:800},reducedMotion:'reduce'});
const errors=[];page.on('pageerror',e=>errors.push(e.message));
await page.addInitScript(()=>{
 let update={current:'0.7.0',step:'idle',auto:true,downloadAuto:true,wifiOnly:true,installOnQuit:true};
 localStorage.setItem('echo:preferences:v1',JSON.stringify({opening:false}));
 localStorage.setItem('opentune:allow-gate-done','1');
 localStorage.setItem('echo:recent-searches',JSON.stringify(['Northline','Afterglow']));
 window.neptuneDesktop={platform:'win32',onCommand:()=>()=>{},onWindowState:fn=>{fn({focused:true,maximized:false,fullScreen:false});return()=>{}},windowControl:()=>{},subscribe:()=>()=>{},request:async q=>{
  let result=null;
  if(q.method==='ping')result={version:'0.6.3',protocol:1,browser:'chromium',capabilities:['yt','yt.auth','desktop.phone','desktop.update']};
  if(q.method==='desktop.update')result=update;
  if(q.method==='desktop.checkUpdate')result=update={...update,step:'current'};
  if(q.method==='desktop.setAutoUpdate')result=update={...update,auto:q.params.enabled};
  if(q.method==='desktop.updateOptions')result=update={...update,...q.params};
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
if(await page.getByRole('button',{name:'Continue without an account',exact:true}).isVisible())await page.getByRole('button',{name:'Continue without an account',exact:true}).click();
await page.waitForSelector('.echo-desktop-hero');
await page.waitForTimeout(600);
const currentQueue=()=>page.evaluate(async()=>{const {usePlayer}=await import('/src/state/player.ts');const s=usePlayer.getState();return {track:s.nowPlaying?.videoId,queue:s.queue.map(e=>e.track.videoId),index:s.index};});
// A full mix exercises row alignment, long labels, missing covers and scrolling.
const originalHistory=await page.evaluate(async()=>{
 const {queryClient}=await import('/src/lib/queryClient.ts');
 const key=['music','library','recent'],history=queryClient.getQueryData(key);
 const sample=history.pages[0].data.tracks[0];
 const extra=Array.from({length:36},(_,i)=>({...sample,id:'mix-fixture-'+i,videoId:'mix-fixture-'+i,title:`Fixture ${i+1}: ${'Long recording title with additional performers and details '.repeat(4)}`,artists:[{id:null,name:'Fixture artist '+i}],thumbnail:i%2?null:sample.thumbnail}));
 queryClient.setQueryData(key,{...history,pages:[{...history.pages[0],data:{...history.pages[0].data,tracks:[...history.pages[0].data.tracks,...extra]}}]});
 return history;
});
await page.waitForFunction(()=>document.querySelector('.echo-desktop-hero-copy p')?.textContent.includes('30 songs'));
const beforeMix=await currentQueue();
await page.locator('.echo-daymix-open').click();
const mixDialog=page.locator('dialog.echo-daymix-dialog[open]');
await mixDialog.waitFor();
assert.deepEqual(await currentQueue(),beforeMix,'Opening a daymix must not start playback or replace the queue');
assert.equal(await mixDialog.locator('.echo-daymix-track').count(),30);
for(const [width,height] of [[1920,1080],[1366,768],[900,650],[540,480]]){
 await page.setViewportSize({width,height});
 // Chromium can report the old dynamic-viewport units for a frame after resizing.
 // Wait for the dialog to settle at the new viewport, not just for setViewportSize.
 await page.waitForFunction(([w,h])=>{
  const d=document.querySelector('dialog.echo-daymix-dialog[open]'),b=d?.getBoundingClientRect();
  return innerWidth===w&&innerHeight===h&&b&&b.top>=0&&b.bottom<=h+1&&b.left>=0&&b.right<=w+1;
 },[width,height],{timeout:5000});
 await page.evaluate(()=>new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(resolve))));
 const geometry=await mixDialog.evaluate(dialog=>{
  const list=dialog.querySelector('.echo-daymix-tracks'),rows=[...list.querySelectorAll('.echo-daymix-track')];
  list.scrollTop=0;
  const r=el=>el.getBoundingClientRect(),head=dialog.querySelector('.echo-collection-header'),close=dialog.querySelector('.echo-daymix-close');
  const top=r(head).top,closeY=r(close).top;
  const aligned=rows.every(row=>{
   const [index,cover,copy,play]=[...row.children].map(r),b=r(row);
   const centered=x=>Math.abs((x.top+x.bottom-b.top-b.bottom)/2)<2;
   return b.height>=56&&b.height<=72&&index.right<=cover.left&&cover.right<=copy.left&&copy.right<=play.left&&play.right<=b.right&&[index,cover,copy,play].every(centered)&&Math.abs(cover.width-cover.height)<1;
  });
  const noOverflow=list.scrollWidth<=list.clientWidth+1;
  const visibleRows=rows.filter(row=>r(row).bottom<=r(list).bottom&&r(row).top>=r(list).top).length;
  list.scrollTop=list.scrollHeight;
  const lastVisible=r(rows.at(-1)).bottom<=r(list).bottom+1;
  const headerFixed=Math.abs(r(head).top-top)<1&&Math.abs(r(close).top-closeY)<1;
  const fits=r(dialog).top>=-1&&r(dialog).bottom<=innerHeight+1&&r(dialog).left>=-1&&r(dialog).right<=innerWidth+1;
  const scrollable=list.scrollHeight>list.clientHeight&&list.scrollTop>0;
  list.scrollTop=0;
  return {aligned,noOverflow,visibleRows,lastVisible,headerFixed,fits,scrollable,hasEllipsis:rows.some(row=>{const el=row.querySelector('strong');return el.scrollWidth>el.clientWidth;})};
 });
 assert.ok(geometry.aligned&&geometry.noOverflow&&geometry.visibleRows>=3&&geometry.lastVisible&&geometry.headerFixed&&geometry.fits&&geometry.scrollable&&geometry.hasEllipsis,JSON.stringify({width,height,...geometry}));
 await page.screenshot({path:resolve(out,`daymix-${width}.png`)});
 console.log(`${width}x${height}: Daymix shows horizontal song rows; header stays visible; all 30 tracks can be reached`);
}
await page.getByRole('button',{name:'Close playlist',exact:true}).click();
await page.locator('dialog.echo-daymix-dialog').waitFor({state:'detached'});
assert.deepEqual(await currentQueue(),beforeMix);
await page.setViewportSize({width:1280,height:800});
await page.evaluate(async history=>{const {queryClient}=await import('/src/lib/queryClient.ts');queryClient.setQueryData(['music','library','recent'],history);},originalHistory);
console.log('Daymix cover opens a playlist without starting playback');
for(const [width,height] of [[1920,1080],[1366,768],[1280,800],[900,650]]){
 await page.setViewportSize({width,height});
 await page.waitForFunction(h=>Math.abs(document.querySelector('#scrollable-page').getBoundingClientRect().bottom-h)<2,height);
 const bounds=await page.evaluate(()=>{
  const r=s=>{const b=document.querySelector(s).getBoundingClientRect();return{x:b.x,y:b.y,right:b.right,bottom:b.bottom,width:b.width,height:b.height}};
  return {main:r('#scrollable-page'),footer:r('.echo-desktop-footer'),nav:r('.echo-capsule'),mini:r('.echo-mini-player'),hero:r('.echo-desktop-hero'),now:r('.echo-desktop-now'),viewport:[innerWidth,innerHeight],overflow:document.documentElement.scrollWidth>innerWidth};
 });
 assert.ok(Math.abs(bounds.main.bottom-height)<2 && bounds.main.bottom>bounds.footer.y+100,JSON.stringify(bounds));
 assert.ok(bounds.mini.bottom<bounds.nav.y,JSON.stringify(bounds));
 assert.ok(bounds.nav.bottom<=height,JSON.stringify(bounds));
 assert.equal(bounds.overflow,false);assert.ok(bounds.hero.width>350);
 const alignment=await page.evaluate(()=>{
  const r=s=>document.querySelector(s).getBoundingClientRect();
  const mini=r('.echo-mini-player'),center=r('.echo-mini-center .echo-transport'),caption=r('.echo-tile-copy'),art=r('.echo-tile-art');
  return {centerError:Math.abs((center.left+center.right)/2-(mini.left+mini.right)/2),captionBelow:caption.top>=art.bottom-1};
 });
 assert.ok(alignment.centerError<42,JSON.stringify(alignment));assert.equal(alignment.captionBelow,true);
 await page.screenshot({path:resolve(out,`home-${width}.png`)});
 const end=await page.evaluate(()=>{
  const scroll=document.querySelector('#scrollable-page');scroll.scrollTop=scroll.scrollHeight;
  const last=document.querySelector('.echo-home-main')??document.querySelector('.echo-desktop-home-grid>div');
  return {content:last.getBoundingClientRect().bottom,footer:document.querySelector('.echo-desktop-footer').getBoundingClientRect().top};
 });
 assert.ok(end.content<end.footer,JSON.stringify(end));
 await page.evaluate(()=>document.querySelector('#scrollable-page').scrollTop=0);

 console.log(`${width}x${height}: page extends behind the floating footer, no page overflow`);
}
// Real pointer and keyboard navigation; no forced clicks or direct account hash navigation.
for(const [width,height] of [[1920,1080],[1366,768],[900,650]]){
 await page.setViewportSize({width,height});
 await page.evaluate(()=>document.querySelector('#scrollable-page').scrollTop=100);
 const target=await page.getByRole('link',{name:'Open profile',exact:true}).evaluate(el=>{
  const b=el.getBoundingClientRect(),hit=document.elementFromPoint(b.x+b.width/2,b.y+b.height/2);
  return {receivesClick:el===hit||el.contains(hit),pointer:getComputedStyle(el).pointerEvents,top:b.top,titlebar:document.querySelector('.echo-window-bar').getBoundingClientRect().bottom};
 });
 assert.equal(target.receivesClick,true,JSON.stringify(target));assert.equal(target.pointer,'auto');assert.ok(target.top>=target.titlebar);
 await page.getByRole('link',{name:'Open profile',exact:true}).click();
 await page.getByRole('heading',{name:'Profile',exact:true}).waitFor();
 await page.getByRole('link',{name:'Account & connections',exact:true}).click();
 await page.getByRole('heading',{name:'Account & connections',exact:true}).waitFor();
 assert.ok(await page.getByRole('button',{name:'Sign in to YouTube Music',exact:true}).isVisible());
 await page.screenshot({path:resolve(out,`account-${width}.png`)});
 await page.getByRole('link',{name:'Home',exact:true}).click();
 await page.waitForSelector('.echo-desktop-hero');
 // Footer gaps pass through to content; only the visible controls capture clicks.
 assert.equal(await page.locator('.echo-desktop-footer').evaluate(el=>getComputedStyle(el).pointerEvents),'none');
 console.log(`${width}x${height}: top-right profile click opens Profile and Account & connections`);
}
await page.getByRole('link',{name:'Open profile',exact:true}).focus();
await page.keyboard.press('Enter');
await page.getByRole('heading',{name:'Profile',exact:true}).waitFor();
await page.getByRole('link',{name:'Home',exact:true}).click();
await page.waitForSelector('.echo-desktop-hero');
await page.setViewportSize({width:1280,height:800});
await page.getByRole('button',{name:'Open queue',exact:true}).click();
await page.waitForSelector('.echo-side-panel');
const panel=await page.evaluate(()=>{const a=document.querySelector('.echo-side-panel').getBoundingClientRect(),b=document.querySelector('.echo-desktop-footer').getBoundingClientRect();return {bottom:a.bottom,footer:b.top};});
assert.ok(panel.bottom<=panel.footer-8,JSON.stringify(panel));
await page.getByRole('button',{name:'Open queue',exact:true}).click();
await page.getByRole('button',{name:'Open full player'}).first().click();
await page.waitForTimeout(900);
assert.ok(await page.getByRole('dialog',{name:'Now playing',exact:true}).isVisible());
assert.equal(await page.locator('.echo-player-main-nav').count(),0);
assert.ok(await page.getByRole('button',{name:'Close player',exact:true}).isVisible());
await page.waitForSelector('am-lyrics');
// Exercise the real renderer with wrapped non-Latin text and first/middle/last rows.
await page.evaluate(async()=>{
 const el=document.querySelector('am-lyrics');
 const {writeTtml}=await import('/src/lyrics/ttml.ts'),{line}=await import('/src/lyrics/model.ts');
 const wrapped=['पवनज स्तुति पात्र पावन चरित्र','रवि सोम वर नेत्र रमणीय गात्र पवनज स्तुति पात्र पावन चरित्र','Into the blue'].map((text,i)=>line(i*4000,text,{sungUntilMs:(i+1)*4000}));
 el.ttml=writeTtml(wrapped);
 const {usePlayer}=await import('/src/state/player.ts'),{queryClient}=await import('/src/lib/queryClient.ts');
 const old=queryClient.getQueriesData({queryKey:['lyrics','track0','Blue Hour']})[0];
 const title='Walk of the Bride - Sita Kalyana Vaibhogame (feat. Harish Sivaramakrishnan, Swamy Seetharaman & TPK)';
 const key=[...old[0]];key[2]=title;queryClient.setQueryData(key,{...old[1],lines:wrapped,ttml:writeTtml(wrapped)});
 usePlayer.setState({nowPlaying:{...usePlayer.getState().nowPlaying,title}});

});
for(const [width,height] of [[1920,1080],[1366,768],[900,650]]){
 await page.setViewportSize({width,height});
 for(const ms of [1000,5000,9000]){
  await page.locator('am-lyrics').evaluate((el,ms)=>{el.currentTime=ms;el._onTimeChanged?.(ms-1000,ms);},ms);
  await page.waitForTimeout(1600);
  const lyric=await page.evaluate(()=>{
   const panel=document.querySelector('.echo-player-panel').getBoundingClientRect(),el=document.querySelector('am-lyrics');
   const line=el.shadowRoot.querySelector('.lyrics-activest'),b=line?.getBoundingClientRect();
   const cover=document.querySelector('.echo-player-cover>.echo-art').getBoundingClientRect(),title=document.querySelector('.echo-player-title').getBoundingClientRect(),main=document.querySelector('.echo-player-main').getBoundingClientRect();
   return {text:line?.textContent,centerError:b?Math.abs((b.top+b.bottom-panel.top-panel.bottom)/2):999,cover:[cover.width,cover.height],titleBottom:title.bottom,mainBottom:main.bottom};
  });
  if(ms<8000)assert.ok(lyric.text.includes('पवन'),JSON.stringify(lyric));
  assert.ok(lyric.centerError<10,JSON.stringify({width,height,ms,...lyric}));
  assert.ok(Math.abs(lyric.cover[0]-lyric.cover[1])<2,JSON.stringify(lyric));
  assert.ok(lyric.titleBottom<=lyric.mainBottom+2,JSON.stringify(lyric));
  if(ms===5000)await page.screenshot({path:resolve(out,`lyrics-wrapped-${width}.png`)});
 }
 await page.screenshot({path:resolve(out,`player-${width}.png`)});
 console.log(`${width}x${height}: wrapped lyrics centered; long title and square artwork fit; no main navigation`);
}
await page.setViewportSize({width:1280,height:800});
await page.screenshot({path:resolve(out,'player.png')});
await page.emulateMedia({reducedMotion:'no-preference'});
await page.getByRole('button',{name:'Night',exact:true}).click();
await page.waitForSelector('.echo-night-view[data-mode="Lyrics"]');
await page.waitForSelector('.echo-night-lines .active');
await page.waitForTimeout(300);
const blur=await page.evaluate(()=>{const root=document.querySelector('.echo-night-lines');const active=root.querySelector('.active');const other=root.querySelector('p:not(.active)');const b=active.getBoundingClientRect();return {visible:active.textContent.trim().length>0,center:(b.top+b.bottom)/2,active:getComputedStyle(active).filter,other:getComputedStyle(other).filter};});
assert.equal(blur.visible,true);assert.equal(blur.active,'none');assert.notEqual(blur.other,'none');assert.ok(Math.abs(blur.center-400)<35,JSON.stringify(blur));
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
assert.deepEqual(await page.evaluate(async()=>{const {readRecent}=await import('/src/echo/desktopV6.ts');return readRecent();}),[]);
await page.getByRole('button',{name:'Undo',exact:true}).click();
assert.ok(await page.getByRole('button',{name:'Northline',exact:true}).isVisible());
await page.screenshot({path:resolve(out,'search.png')});
await page.goto('http://127.0.0.1:5173/#/echo/appearance');
await page.getByRole('button',{name:'Artwork',exact:true}).click();
await page.locator('#echo-night-brightness').fill('35');
assert.equal(await page.evaluate(async()=>{const {profileKey}=await import('/src/echo/profileStorage.ts');return JSON.parse(localStorage.getItem(profileKey('echo:desktop:v6'))).nightBrightness;}),35);
await page.screenshot({path:resolve(out,'appearance.png')});
await page.goto('http://127.0.0.1:5173/#/settings/devices');
await page.waitForSelector('.echo-device-layout');
await page.waitForTimeout(100);
assert.ok(await page.locator('.echo-device-page .echo-header').evaluate(el=>el.getBoundingClientRect().top>=document.querySelector('#scrollable-page').getBoundingClientRect().top), 'A new device page must start at its heading');
await page.evaluate(async()=>{
 const {useConnect}=await import('/src/connect/connect.ts');
 const saved=useConnect.getState().saved;
 useConnect.setState({saved:{...saved,name:'Studio PC',enabled:true,accountSync:true},discoveryStatus:'Your account is connected.',view:{myId:saved.id,myName:'Studio PC',relays:2,activeId:saved.id,pending:[],devices:[{id:'phone-fixture',name:'Joel’s phone',form:'phone',lastSeen:Date.now(),receivedAt:Date.now(),since:0,state:null}]}});
});
await page.waitForSelector('.echo-device-card.is-playing');
for(const [width,height] of [[1920,1080],[1366,768],[1280,800],[900,650]]) {
 await page.setViewportSize({width,height});await page.evaluate(()=>document.querySelector('#scrollable-page').scrollTop=0);await page.waitForTimeout(80);
 const device=await page.evaluate(()=>{
  const list=document.querySelector('.echo-device-list').getBoundingClientRect(),prefs=document.querySelector('.echo-device-preferences').getBoundingClientRect();
  const card=document.querySelector('.echo-device-card');const b=card.getBoundingClientRect();
  return {overlap:list.left<prefs.right&&list.right>prefs.left&&list.top<prefs.bottom&&list.bottom>prefs.top,radius:parseFloat(getComputedStyle(card).borderTopLeftRadius),cardWidth:b.width,overflow:document.documentElement.scrollWidth>innerWidth,activeTabs:document.querySelectorAll('.echo-capsule a[aria-current="page"]').length};
 });
 assert.equal(device.overlap,false,JSON.stringify(device));assert.equal(device.overflow,false);assert.ok(device.radius>=18);assert.equal(device.activeTabs,0);
 await page.screenshot({path:resolve(out,`devices-${width}.png`)});
}
await page.getByRole('textbox',{name:'Device name',exact:true}).fill('Listening room PC');await page.getByRole('textbox',{name:'Device name',exact:true}).press('Enter');
assert.equal(await page.evaluate(async()=>{const {useConnect}=await import('/src/connect/connect.ts');return useConnect.getState().saved.name;}),'Listening room PC');
await page.getByText('Connect with a link',{exact:true}).click();await page.getByRole('textbox',{name:'Device link',exact:true}).fill('invalid fixture');await page.getByRole('button',{name:'Connect',exact:true}).click();
assert.ok(await page.getByRole('alert').filter({hasText:'That is not a device link.'}).isVisible());
await page.getByRole('switch',{name:'Device connections',exact:true}).uncheck();
assert.equal(await page.evaluate(async()=>{const {useConnect}=await import('/src/connect/connect.ts');return useConnect.getState().saved.enabled;}),false);
await page.setViewportSize({width:1280,height:800});
await page.goto('http://127.0.0.1:5173/#/echo/about');
await page.getByText(`Version ${buildVersion}`,{exact:true}).waitFor({state:'visible'});
await page.getByRole('checkbox',{name:'Unmetered networks only',exact:true}).click();
await page.waitForFunction(()=>document.querySelector('input[aria-label="Unmetered networks only"]').checked===false);
assert.equal(await page.getByRole('checkbox',{name:'Unmetered networks only',exact:true}).isChecked(),false);
await page.getByRole('button',{name:'Check for updates',exact:true}).click();
await page.getByRole('status').filter({hasText:'Up to date'}).waitFor();
await page.goto('http://127.0.0.1:5173/#/echo/accounts');
await page.getByRole('button',{name:'Sign in to YouTube Music',exact:true}).click();
await page.waitForSelector('.echo-auth-qr');
await page.screenshot({path:resolve(out,'sign-in.png')});
assert.ok(await page.getByText('different networks',{exact:false}).count());
console.log('Account screen opens internet QR dialog');console.log('Page errors',errors);
assert.deepEqual(errors,[]);
await browser.close();

} finally {vite.kill();}
