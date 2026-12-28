import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { choosePlaylist } from '@/echo/desktopV6';
import {useDaymix,useDayPeriod,useDaymixDiscovery} from '@/echo/useDaymix';
import {useEchoProfile} from '@/echo/profileRuntime';
import {fetchPlaylist} from '@/data/music/api';
import {useSpotifyRows} from '@/data/spotify/queries';
import {toTrack,playList,shuffleList} from '@/components/music/play';
import type {Track} from '@/data/music/types';
import { useSpotifySignedIn } from '@/extension/useSpotifyAuth';
import { useSpotifyPlaylists } from '@/data/spotify/queries';
import { Link } from 'react-router';
import { ChevronRight, Headphones, ListMusic, Play, RefreshCw, UserRound, X, Shuffle } from 'lucide-react';
import { EchoArtwork, EchoHeader, EchoGlass, useEchoName } from '@/echo/design';
import { useHome, useLibrary, useYouTubeReady, useSignedIn } from '@/data/music/queries';
import { LoadError, NeedsExtension } from '@/components/music/States';
import { hrefFor } from '@/components/music/links';
import { playTrack } from '@/components/music/play';
import type { MusicItem } from '@/data/music/types';
import { HomeSkeleton } from '@/skeletons/PageSkeletons';
import { usePlayer } from '@/state/player';
import { useShownNowPlaying } from '@/connect/shown';
import { EchoSeek } from '@/shell/EchoPlayerBar';
import { useUi } from '@/state/ui';
import { isDesktop } from '@/desktop/desktop';
import { openPhoneSignIn } from '@/desktop/PhoneSignIn';
function SpotifySource({id,onTracks}:{id:string;onTracks:(tracks:Track[])=>void}){const rows=useSpotifyRows(id);useEffect(()=>{onTracks(rows.rows.filter(t=>!t.unavailable).slice(0,100));},[rows.rows,onTracks]);return null;}
const heroCurve='M .055 .20 C .02 .215 0 .30 0 .44 L 0 .82 C 0 .94 .025 1 .085 1 L .93 1 C .975 1 1 .94 1 .84 L 1 .23 C 1 .07 .95 -.01 .88 .015 Z';
function Tile({item}:{item:MusicItem}) {
  const href = hrefFor(item);
  const copy = <><div className="echo-tile-art"><EchoArtwork src={item.thumbnail}/><span className="echo-tile-play" aria-hidden="true"><Play size={18}/></span></div><div className="echo-tile-copy"><strong>{item.title}</strong><small>{item.subtitle || item.artists.map(a=>a.name).join(', ')}</small></div></>;
  return href ? <Link to={href} className="echo-tile">{copy}</Link> : <button className="echo-tile" onClick={()=>playTrack(item)}>{copy}</button>;
}
type MixPreview=ReturnType<typeof useDaymix>;
function DaymixPreview({mix,close}:{mix:MixPreview;close:()=>void}){
 const dialog=useRef<HTMLDialogElement>(null);
 useEffect(()=>{dialog.current?.showModal();},[]);
 const context={source:{type:'home' as const,id:'daymix:'+mix.period.stamp,title:mix.title}};
 const start=(i:number)=>{if(mix.tracks.length){playList(mix.tracks,i,context);close();}};
 return <dialog ref={dialog} className="echo-daymix-dialog" aria-label={mix.title+' playlist'} onCancel={close} onClick={e=>{if(e.target===dialog.current)close();}}>
   <div className="echo-daymix-body">
    <button className="echo-daymix-close" aria-label="Close playlist" onClick={close} autoFocus><X size={22}/></button>
    <div className="echo-collection-header"><EchoArtwork src={mix.art} className="echo-collection-cover"/><div><p>{mix.period.label} MIX</p><h2>{mix.title}</h2><p>{mix.subtitle}</p>
     <div className="echo-toolbar"><button className="echo-button" disabled={!mix.tracks.length} onClick={()=>start(0)}><Play size={17}/>Play mix</button><button className="echo-button secondary" disabled={!mix.tracks.length} onClick={()=>{shuffleList(mix.tracks,context);close();}}><Shuffle size={17}/>Shuffle</button></div>
    </div></div>
    <div className="echo-daymix-tracks" role="group" aria-label="Mix songs">
     {!mix.tracks.length&&<p className="echo-muted">No songs are available yet. Try again when your library or recommendations load.</p>}
     {mix.tracks.map((t,i)=><button className="echo-recording echo-daymix-track" key={t.videoId} onClick={()=>start(i)}><span className="echo-daymix-index">{i+1}</span><EchoArtwork src={t.thumbnail}/><span className="echo-daymix-copy"><strong title={t.title}>{t.title}</strong><small title={t.artists.map(a=>a.name).join(', ')}>{t.artists.map(a=>a.name).join(', ')}</small></span><Play size={16} aria-hidden="true"/></button>)}
    </div>
   </div>
 </dialog>;
}
export default function EchoHomePage() {
  const home=useHome(), history=useLibrary('recent'), {missing}=useYouTubeReady(), name=useEchoName(), signedIn=useSignedIn();
  const now=useShownNowPlaying(), queue=usePlayer(s=>s.queue), index=usePlayer(s=>s.index);
  const spotify=useSpotifyPlaylists(),spotifySigned=useSpotifySignedIn();
  const owner=useEchoProfile(s=>s.owner),period=useDayPeriod();
  const shelves=home.data?.pages.flatMap(p=>p.data)??[],all=shelves.flatMap(s=>s.items);
  const candidates:MusicItem[]=[...all.filter(x=>x.kind==='playlist'&&!/replay mix/i.test(x.title)),...(spotifySigned?spotify.data??[]:[]).filter(x=>x.id!=='liked').map(x=>({kind:'spotify-playlist' as const,id:x.id,title:x.name,subtitle:x.owner??'Spotify',thumbnail:x.imageUrl,artists:[],album:null,wide:false,durationSec:null,explicit:false}))];
  const source=choosePlaylist(candidates,null,([...owner+period.stamp].reduce((h,c)=>(Math.imul(h,31)+c.charCodeAt(0))|0,0)>>>0)%10000/10000);
  const [sourceTracks,setSourceTracks]=useState<{owner:string;id:string;tracks:Track[]}>({owner:'',id:'',tracks:[]});
  const receive=useCallback((tracks:Track[])=>setSourceTracks({owner,id:source?.id??'',tracks}),[owner,source?.id]);
  useEffect(()=>{let active=true;if(source?.kind==='playlist')void fetchPlaylist(source.id).then(result=>{if(active)receive(result.page.tracks.slice(0,100));}).catch(()=>undefined);return()=>{active=false;};},[owner,source?.id,source?.kind,receive]);
  const matchedSource=useMemo(()=>sourceTracks.owner===owner&&sourceTracks.id===source?.id?sourceTracks.tracks:[],[sourceTracks,owner,source?.id]);
  const extras=useMemo(()=>[...all.filter(x=>x.kind==='song'||x.kind==='video').map(x=>toTrack(x)),...(history.data?.pages.flatMap(p=>p.data.tracks)??[])],[home.data,history.data]);
  const discovery=useDaymixDiscovery(owner,period,!missing);
  const mix=useDaymix(extras,source?.title??'',matchedSource,discovery);
  const [preview,setPreview]=useState<{owner:string;mix:MixPreview}|null>(null);
  useEffect(()=>setPreview(null),[owner]);
  const hero={title:mix.title,subtitle:mix.subtitle,thumbnail:mix.art??source?.thumbnail};
  const refreshAt=new Date(mix.period.nextAt).toLocaleTimeString([],{hour:'numeric',minute:'2-digit'});
  const refresh=()=>{void home.refetch();void history.refetch();if(spotifySigned)void spotify.refetch();};
  const playMix=()=>{if(mix.tracks.length)playList(mix.tracks,0,{source:{type:'home',id:`daymix:${mix.period.stamp}`,title:mix.title}});};
  const recent=history.data?.pages.flatMap(p=>p.data.tracks).filter((t,i,a)=>a.findIndex(x=>x.videoId===t.videoId)===i).slice(0,8)??[];
  const hour=new Date().getHours(), greeting=hour<5?'Late night':hour<12?'Good morning':hour<17?'Good afternoon':'Good evening';
  return <section className="echo-page echo-home echo-desktop-home">
    <EchoHeader title={`${greeting},\n${name==='Your ECHO'?'your space':name.split(' ')[0]}.`} eyebrow="YOUR LISTENING SPACE"><button className="echo-icon" aria-label="Refresh recommendations" disabled={home.isFetching} onClick={refresh}><RefreshCw size={18}/></button></EchoHeader>
    <div className="echo-desktop-home-grid"><div className="echo-home-feed">{source?.kind==='spotify-playlist'&&<SpotifySource key={owner+source.id} id={source.id} onTracks={receive}/>}
      {hero && <div className="echo-desktop-hero"><svg className="echo-hero-definitions" aria-hidden="true"><defs><clipPath id="echo-desktop-hero-curve" clipPathUnits="objectBoundingBox"><path d={heroCurve}/></clipPath></defs></svg><EchoArtwork src={hero.thumbnail}/><svg className="echo-hero-outline" viewBox="0 0 1 1" preserveAspectRatio="none" aria-hidden="true"><path d={heroCurve} fill="none" stroke="rgba(220,238,240,.38)" strokeWidth="1" vectorEffect="non-scaling-stroke"/></svg><div className="echo-desktop-hero-copy"><span>YOUR {mix.period.label.toUpperCase()} MIX</span><h2>{hero.title}</h2><p>{hero.subtitle}</p><small>Refreshes {refreshAt}</small></div><button className="echo-daymix-open" aria-label={`Open ${hero.title} playlist`} onClick={()=>setPreview({owner,mix})}/><button className="echo-round echo-glass" aria-label={`Play ${hero.title}`} disabled={!mix.tracks.length} onClick={playMix}><Play size={22}/></button></div>}
      {missing ? <NeedsExtension/> : home.isError&&!home.data ? <LoadError error={home.error} onRetry={()=>void home.refetch()}/> : !home.data ? <HomeSkeleton heading={false}/> : null}
      {!!recent.length && <section className="echo-home-shelf"><div className="echo-section-line"><h2>Your rotation</h2><Link to="/library/recent" aria-label="Listening history"><ChevronRight size={18}/></Link></div><div className="echo-desktop-tiles">{recent.slice(0,4).map(t=><button key={t.videoId} className="echo-tile" onClick={()=>playTrack(t)}><div className="echo-tile-art"><EchoArtwork src={t.thumbnail}/><span className="echo-tile-play" aria-hidden="true"><Play size={18}/></span></div><div className="echo-tile-copy"><strong>{t.title}</strong><small>{t.artists.map(a=>a.name).join(', ')}</small></div></button>)}</div></section>}
      {shelves.slice(0,4).map((s,i)=><section key={`${s.title}:${i}`} className="echo-home-shelf"><div className="echo-section-line"><h2>{s.title}</h2></div><div className="echo-desktop-tiles">{s.items.slice(0,4).map((item,n)=><Tile key={`${item.kind}:${item.id}:${n}`} item={item}/>)}</div></section>)}
      {!signedIn && isDesktop && <EchoGlass className="echo-sign-in-card"><div><h2>Make ECHO yours</h2><p>Bring your YouTube Music library here. Your phone and PC can use different networks.</p></div><button className="echo-button" onClick={openPhoneSignIn}><UserRound size={17}/>Sign in with your phone</button></EchoGlass>}
    </div>
    <aside className="echo-desktop-now" aria-label="Now playing and next up"><p className="echo-panel-label"><span className="echo-now-dot"/>Now playing</p>
      {now ? <><button className="echo-now-art-button" aria-label="Open full player" onClick={()=>useUi.getState().setFullScreen(true)}><EchoArtwork src={now.artworkUrl}/></button><h2>{now.title}</h2><p className="echo-muted">{now.artist}</p><EchoSeek compact/></> : <div className="echo-now-idle"><Headphones size={34}/><h2>Your listening space</h2><p>Choose a song. It will settle in here.</p></div>}
      <div className="echo-section-line"><h2>Next up</h2><ListMusic size={16}/></div>
      {queue.slice(index+1,index+5).map((entry,i)=><button key={`${entry.track.videoId}:${i}`} className="echo-next-track" onClick={()=>usePlayer.getState().jumpTo(index+1+i)}><EchoArtwork src={entry.track.thumbnail}/><span>{entry.track.title}<small>{entry.track.artists.map(a=>a.name).join(', ')}</small></span></button>)}
      {!queue.slice(index+1).length && <p className="echo-muted echo-queue-idle">Your next songs will appear here.</p>}
    </aside></div>
    {preview?.owner===owner&&<DaymixPreview mix={preview.mix} close={()=>setPreview(null)}/>}
  </section>;
}
