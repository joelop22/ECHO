import { useEffect, useRef, useState, type CSSProperties } from 'react';
import { Link } from 'react-router';
import { ListMusic, Mic2, MonitorSmartphone, Moon, Pause, Play, Repeat2, Shuffle, SkipBack, SkipForward, Volume2, X } from 'lucide-react';
import { EchoArtwork, EchoDialog, EchoGlass, EchoHeart, useEchoGlass } from '@/echo/design';
import { useShownNowPlaying } from '@/connect/shown';
import { useControlling } from '@/connect/connect';
import { meant, positionAt } from '@/connect/session';
import { getAudio, resumePosition, usePlayer } from '@/state/player';
import { useUi } from '@/state/ui';
import { useSleepTimer, sleepLabel } from '@/state/sleepTimer';
import type { Track } from '@/data/music/types';
import { clock } from './useScrubber';

export function useEchoTrack():Track|null{
  const now=useShownNowPlaying(),entry=usePlayer(s=>s.queue[s.index]?.track);
  if(!now)return null;if(entry?.videoId===now.videoId)return entry;
  return {videoId:now.videoId,title:now.title,artists:[{name:now.artist,id:null}],album:null,durationSec:now.durationSec,thumbnail:now.artworkUrl,explicit:false,index:null,plays:null};
}
export function EchoSeek({compact=false}:{compact?:boolean}){
  const now=useShownNowPlaying(),far=useControlling(),farRef=useRef(far);farRef.current=far;
  const [time,setTime]=useState(0),[length,setLength]=useState(0),[draft,setDraft]=useState<number|null>(null);
  useEffect(()=>{const update=()=>{const audio=getAudio(),remote=farRef.current;const duration=remote?(now?.durationSec??0):(audio&&Number.isFinite(audio.duration)?audio.duration:now?.durationSec??0);setLength(duration);setTime(Math.min(duration,remote?positionAt(remote,Date.now())/1000:audio?.currentTime??resumePosition()));};update();const timer=setInterval(update,300);return()=>clearInterval(timer);},[now?.videoId,now?.durationSec,far?.id]);
  useEffect(()=>setDraft(null),[now?.videoId]);
  const commit=()=>{if(draft!==null){usePlayer.getState().seek(draft);setTime(draft);setDraft(null);}};
  return <div className={`echo-seek ${compact?'compact':''}`}><input aria-label="Playback position" aria-valuetext={`${clock(draft??time)} of ${clock(length)}`} style={{'--echo-progress':`${Math.max(0,Math.min(100,(draft??time)/(length||1)*100))}%`} as CSSProperties} type="range" min="0" max={length||1} step=".1" value={draft??Math.min(time,length||1)} disabled={!length} onChange={e=>setDraft(e.currentTarget.valueAsNumber)} onPointerUp={commit} onKeyUp={commit} onBlur={commit}/><div><span>{clock(draft??time)}</span><span>{clock(length)}</span></div></div>;
}
export function EchoTransport({compact=false}:{compact?:boolean}){
  const remote=useControlling(),now=useShownNowPlaying(),local=usePlayer(s=>s.status),shuffle=usePlayer(s=>s.shuffle),repeat=usePlayer(s=>s.repeat);
  const playing=remote?meant(remote.state):local==='playing'||local==='buffering'||local==='loading';
  const p=usePlayer.getState();
  const lens=useEchoGlass<HTMLButtonElement>();
  return <div className={`echo-transport ${compact?'compact':''}`}><button className="echo-icon echo-extra-transport" aria-label="Shuffle" aria-pressed={remote?!!remote.state?.shuffle:shuffle} disabled={!now} onClick={p.toggleShuffle}><Shuffle size={21}/></button><button className="echo-icon" aria-label="Previous track" disabled={!now} onClick={p.previous}><SkipBack size={compact?20:27}/></button><button ref={lens} className="echo-play echo-glass" aria-label={playing?'Pause':'Play'} disabled={!now} onClick={p.togglePlay}>{playing?<Pause size={compact?22:30}/>:<Play size={compact?22:30}/>}</button><button className="echo-icon" aria-label="Next track" disabled={!now} onClick={p.next}><SkipForward size={compact?20:27}/></button><button className="echo-icon echo-extra-transport" aria-label="Repeat" aria-pressed={repeat!=='off'} disabled={!now} onClick={p.cycleRepeat}><Repeat2 size={21}/>{repeat==='one'&&<small>1</small>}</button></div>;
}
export function EchoSleepTimer({onClose}:{onClose:()=>void}){
  const sleep=useSleepTimer(),[choice,setChoice]=useState<number|'end'>(30);
  return <EchoDialog title="Sleep timer" onClose={onClose}><p>Pause playback after a set time.</p><div className="echo-timer-choices">{([15,30,45,60,'end'] as const).map(x=><button key={x} className={choice===x?'active':''} onClick={()=>setChoice(x)}>{x==='end'?'End of song':`${x} min`}{choice===x&&<span>✓</span>}</button>)}</div>{sleepLabel(sleep.endsAt,sleep.endOfSong)&&<p>{sleepLabel(sleep.endsAt,sleep.endOfSong)}</p>}<button className="echo-button" onClick={()=>{sleep.set(choice);onClose();}}>Start timer</button>{(sleep.endsAt||sleep.endOfSong)&&<button className="echo-button secondary" onClick={()=>{sleep.set(null);onClose();}}>Cancel timer</button>}</EchoDialog>;
}
export function EchoPlayerBar(){
  const now=useShownNowPlaying(),ref=useEchoGlass<HTMLDivElement>(),volume=usePlayer(s=>s.volume),panel=useUi(s=>s.sidePanel),[timer,setTimer]=useState(false),error=usePlayer(s=>s.error);
  if(!now)return null;
  return <><div ref={ref} className="echo-mini-player echo-glass" data-morph-mini>
    <button className="echo-mini-info" aria-label="Open full player" onClick={()=>useUi.getState().setFullScreen(true)}><EchoArtwork src={now.artworkUrl}/><span>{now.title}<small>{now.artist}</small></span></button>
    <div className="echo-mini-center"><EchoTransport compact/><div className="echo-mini-seek"><EchoSeek compact/></div></div>
    <div className="echo-mini-tools"><Link className="echo-icon" to="/settings/devices" aria-label="Choose playback device" title="Play on another device"><MonitorSmartphone size={19}/></Link><button className="echo-icon" aria-label="Open queue" aria-pressed={panel==='up-next'} title="Queue" onClick={()=>useUi.getState().toggleSidePanel('up-next')}><ListMusic size={19}/></button><label className="echo-mini-volume"><Volume2 size={18}/><input aria-label="Volume" type="range" min="0" max="1" step=".01" value={volume} style={{'--echo-progress':`${volume*100}%`} as CSSProperties} onChange={e=>usePlayer.getState().setVolume(e.currentTarget.valueAsNumber)}/></label><button className="echo-icon echo-mini-timer" aria-label="Sleep timer" title="Sleep timer" onClick={()=>setTimer(true)}><Moon size={18}/></button></div>
    {error&&<span className="echo-player-error" role="alert">{error}</span>}</div>{timer&&<EchoSleepTimer onClose={()=>setTimer(false)}/>}</>;
}
