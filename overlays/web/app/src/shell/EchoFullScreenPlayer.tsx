import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router';
import { Home, Search, Library, Users, ChevronDown, ListMusic, Maximize2, Mic2, Minus, MonitorSmartphone, Moon, X } from 'lucide-react';
import { EchoArtwork, EchoGlass, EchoHeart } from '@/echo/design';
import { useShownNowPlaying } from '@/connect/shown';
import { useControlling } from '@/connect/connect';
import { RemoteUpNext } from '@/connect/RemoteUpNext';
import { useUi } from '@/state/ui';
import { EchoSeek, EchoSleepTimer, EchoTransport, useEchoTrack } from './EchoPlayerBar';
import { EchoNightView } from './EchoNightView';
import { LyricsPanel } from './LyricsPanel';
import { UpNext } from './UpNext';
import { titleBar, windowControl } from '@/desktop/desktop';

export function FullScreenPlayer({closing=false,onClosed}:{closing?:boolean;onClosed?:()=>void}){
  const ref=useRef<HTMLDialogElement>(null),now=useShownNowPlaying(),track=useEchoTrack(),remote=useControlling();
  const [night,setNight]=useState(false);
  const [pane,setPane]=useState<'cover'|'lyrics'|'queue'>('cover'),[timer,setTimer]=useState(false);
  const close=()=>useUi.getState().setFullScreen(false);
  useEffect(()=>{const dialog=ref.current;if(dialog&&!dialog.open)dialog.showModal();return()=>dialog?.close();},[]);
  useEffect(()=>{if(closing)onClosed?.();},[closing,onClosed]);
  if(closing)return null;
  return <dialog ref={ref} className={`echo-full-player${night?' echo-night-player':''}`} aria-label="Now playing" onCancel={e=>{e.preventDefault();if(night)setNight(false);else close();}}>{night?<EchoNightView onClose={()=>setNight(false)}/>:<>{titleBar&&<div className="echo-player-window-bar">{titleBar==='drawn'&&<div><button aria-label="Minimise window" onClick={()=>windowControl('minimize')}><Minus size={15}/></button><button aria-label="Maximize window" onClick={()=>windowControl('zoom')}><Maximize2 size={14}/></button><button aria-label="Close window" onClick={()=>windowControl('close')}><X size={16}/></button></div>}</div>}<header><button className="echo-icon" aria-label="Close player" onClick={close}><ChevronDown size={25}/></button><span>NOW PLAYING</span><button className="echo-icon" aria-label="Sleep timer" onClick={()=>setTimer(true)}><Moon size={21}/></button></header>{now?<><div className="echo-player-main" data-pane={pane}><div className="echo-player-cover"><EchoArtwork src={now.artworkUrl} alt={`${now.title} cover`}/><div className="echo-player-title"><div><h1>{now.title}</h1><p>{now.artist}</p></div><EchoHeart track={track}/></div></div><div className="echo-player-panel echo-glass">{pane==='queue'?(remote?<RemoteUpNext device={remote}/>:<UpNext/>):<LyricsPanel variant="full"/>}</div></div><EchoGlass className="echo-player-controls"><EchoSeek/><EchoTransport/></EchoGlass><nav className="echo-player-tabs echo-glass" aria-label="Player panels"><button onClick={()=>setNight(true)}><Moon size={18}/>Night</button><button aria-pressed={pane==='lyrics'} onClick={()=>setPane(pane==='lyrics'?'cover':'lyrics')}><Mic2 size={18}/>Lyrics</button><Link to="/settings/devices" aria-label="Choose playback device" onClick={close}><MonitorSmartphone size={20}/></Link><button aria-pressed={pane==='queue'} onClick={()=>setPane(pane==='queue'?'cover':'queue')}><ListMusic size={19}/>Queue</button></nav><nav className="echo-player-main-nav echo-glass" aria-label="Main navigation">{([[Home,"/home","Home"],[Search,"/search","Search"],[Library,"/echo/library","Library"],[Users,"/together","Together"]] as const).map(([Icon,path,label])=><Link key={path as string} to={path as string} onClick={close}>{typeof Icon!=="string"&&<Icon size={17}/>}<span>{label as string}</span></Link>)}</nav></>:<p className="echo-footnote">Choose a song to start listening.</p>}{timer&&<EchoSleepTimer onClose={()=>setTimer(false)}/>}</>}</dialog>;
}
