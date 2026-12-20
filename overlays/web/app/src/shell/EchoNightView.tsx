import { useEffect, useRef, useState } from 'react';
import { EchoArtwork } from '@/echo/design';
import { useDesktopFeatures, type NightMode } from '@/echo/desktopV6';
import { useShownNowPlaying } from '@/connect/shown';
import { useLyrics } from '@/lyrics/useLyrics';
import { getAudio } from '@/state/player';
import { useControlling } from '@/connect/connect';
import { positionAt } from '@/connect/session';
import { nightLineIndex } from '@/echo/desktopV6';
export function EchoNightSettings(){const p=useDesktopFeatures();return <fieldset className="echo-night-settings"><legend>Night mode</legend><p className="echo-footnote">Open Night from the player. Click the view or press Escape to return.</p><div className="echo-chips">{(['Lyrics','Artwork','Black screen'] as NightMode[]).map(mode=><button type="button" key={mode} aria-pressed={p.nightMode===mode} className={p.nightMode===mode?'active':''} onClick={()=>p.update({nightMode:mode})}>{mode}</button>)}</div><label className="echo-setting" htmlFor="echo-night-brightness"><span>Night brightness</span><span>{p.nightBrightness}%</span></label><input id="echo-night-brightness" className="echo-range" type="range" min="5" max="100" value={p.nightBrightness} onChange={e=>p.update({nightBrightness:e.currentTarget.valueAsNumber})}/><p className="echo-footnote">Applies to Lyrics and Artwork. Black screen remains completely black.</p></fieldset>;}
export function EchoNightView({onClose}:{onClose:()=>void}){
 const now=useShownNowPlaying(),p=useDesktopFeatures(),ref=useRef<HTMLDivElement>(null);
 useEffect(()=>{ref.current?.focus();},[]);
 return <div ref={ref} tabIndex={0} className="echo-night-view" data-mode={p.nightMode} aria-label={`${p.nightMode} Night view. Click or press Escape to return.`} onClick={onClose} onKeyDown={e=>{if(e.key==='Escape'){e.preventDefault();e.stopPropagation();onClose();}}}>
 {p.nightMode!=='Black screen'&&<div className="echo-night-content" style={{opacity:p.nightBrightness/100}}>{p.nightMode==='Artwork'?<div className="echo-night-artwork"><EchoArtwork src={now?.artworkUrl}/><h1>{now?.title??'Nothing playing'}</h1><p>{now?.artist}</p></div>:<><div className="echo-night-track"><EchoArtwork src={now?.artworkUrl}/><div><strong>{now?.title}</strong><small>{now?.artist}</small></div></div><div className="echo-night-lyrics"><EchoNightLyrics/></div></>}</div>}
 </div>;
}

function EchoNightLyrics(){
 const lyrics=useLyrics(),remote=useControlling(),now=useShownNowPlaying(),blur=useDesktopFeatures(s=>s.lyricBlur);
 const [index,setIndex]=useState(0),result=lyrics.data;
 useEffect(()=>{const update=()=>{const ms=remote?positionAt(remote,Date.now()):(getAudio()?.currentTime??0)*1000;setIndex(nightLineIndex(result?.lines??[],result?.synced??true,ms,(now?.durationSec??0)*1000));};update();const timer=setInterval(update,200);return()=>clearInterval(timer);},[result,remote,now?.videoId,now?.durationSec]);
 if(!result)return <div className="echo-night-lines" role="status"><p className="active">{lyrics.isFetching?'Loading lyrics…':'No lyrics available'}</p></div>;
 return <div className="echo-night-lines" data-blur={blur}>{[-1,0,1].map(offset=><p key={index+offset} dir="auto" className={offset===0?'active':''}>{result.lines[index+offset]?.text||(offset===0?'♪':' ')}</p>)}</div>;
}
