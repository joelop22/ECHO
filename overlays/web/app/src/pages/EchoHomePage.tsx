import { useEffect, useRef } from 'react';
import { Link } from 'react-router';
import { ChevronRight, Play, RefreshCw } from 'lucide-react';
import { EchoArtwork, EchoHeader, useEchoName } from '@/echo/design';
import { useHome, useLibrary, useYouTubeReady } from '@/data/music/queries';
import { LoadError, NeedsExtension } from '@/components/music/States';
import { hrefFor } from '@/components/music/links';
import { playTrack } from '@/components/music/play';
import { TrackList } from '@/components/music/TrackList';
import type { MusicItem } from '@/data/music/types';
import { HomeSkeleton } from '@/skeletons/PageSkeletons';
import { usePlayer } from '@/state/player';

function Card({item}:{item:MusicItem}){
  const href=hrefFor(item),body=<><EchoArtwork src={item.thumbnail}/><span>{item.title}<small>{item.subtitle||item.artists.map(a=>a.name).join(', ')}</small></span></>;
  return href?<Link to={href} className="echo-music-card">{body}</Link>:<button className="echo-music-card" onClick={()=>playTrack(item)}>{body}</button>;
}
export default function EchoHomePage(){
  const home=useHome(),history=useLibrary('recent'),{missing}=useYouTubeReady(),name=useEchoName();
  const now=usePlayer(s=>s.nowPlaying),queue=usePlayer(s=>s.queue),index=usePlayer(s=>s.index);
  const more=useRef<HTMLDivElement>(null);
  useEffect(()=>{const node=more.current;if(!node||!home.hasNextPage||home.isFetchNextPageError)return;const obs=new IntersectionObserver(([entry])=>{if(entry?.isIntersecting&&!home.isFetchingNextPage)void home.fetchNextPage();},{root:document.getElementById('scrollable-page'),rootMargin:'400px'});obs.observe(node);return()=>obs.disconnect();},[home.hasNextPage,home.isFetchNextPageError,home.isFetchingNextPage,home.fetchNextPage]);
  const shelves=home.data?.pages.flatMap(p=>p.data)??[],items=shelves.flatMap(s=>s.items),hero=items.find(i=>i.kind==='playlist')??items[0];
  const recent=history.data?.pages.flatMap(p=>p.data.tracks).filter((t,i,all)=>all.findIndex(x=>x.videoId===t.videoId)===i).slice(0,8)??[];
  const hour=new Date().getHours(),greeting=hour<5?'Late night':hour<12?'Good morning':hour<17?'Good afternoon':'Good evening';
  return <section className="echo-page echo-home"><span className="echo-wordmark">E C H O</span><EchoHeader title={`${greeting},\n${name==='Your ECHO'?'your space':name.split(' ')[0]}.`}><button className="echo-icon" aria-label="Refresh recommendations" disabled={home.isFetching} onClick={()=>void home.refetch()}><RefreshCw size={19}/></button></EchoHeader>
    <div className="echo-home-columns"><div>{hero&&<><div className="echo-hero"><EchoArtwork src={hero.thumbnail}/><div><h2>{hero.title}</h2><p>{hero.subtitle||'A soundtrack for your space'}</p>{hrefFor(hero)?<Link className="echo-round echo-glass" to={hrefFor(hero)!} aria-label={`Open ${hero.title}`}><Play size={22}/></Link>:<button className="echo-round echo-glass" aria-label={`Play ${hero.title}`} onClick={()=>playTrack(hero)}><Play size={22}/></button>}</div></div><div className="echo-dots"><i/><i/><i/><i/></div></>}
    {missing?<NeedsExtension/>:home.isError&&!home.data?<LoadError error={home.error} onRetry={()=>void home.refetch()}/>:!home.data?<HomeSkeleton heading={false}/>:null}
    {!!recent.length&&<><div className="echo-section-line"><h2>Your rotation</h2><Link to="/library/recent" aria-label="Listening history"><ChevronRight size={20}/></Link></div><div className="echo-card-rail">{recent.map(t=><button key={t.videoId} className="echo-music-card" onClick={()=>playTrack(t)}><EchoArtwork src={t.thumbnail}/><span>{t.title}<small>{t.artists.map(a=>a.name).join(', ')}</small></span></button>)}</div><div className="echo-section-line"><h2>Recently played</h2></div><TrackList variant="playlist" tracks={recent.slice(0,4)} source={{type:'home',title:'Recently played'}}/></>}
    {shelves.map((s,i)=><section key={`${s.title}:${i}`}><div className="echo-section-line"><h2>{s.title}</h2></div><div className="echo-card-rail">{s.items.map((item,n)=><Card key={`${item.kind}:${item.id}:${n}`} item={item}/>)}</div></section>)}
    <div ref={more}/>{home.isFetchNextPageError&&<button className="echo-button secondary" onClick={()=>void home.fetchNextPage()}>Load more</button>}</div>
    {now&&<aside className="echo-home-now"><p>Now playing</p><EchoArtwork src={now.artworkUrl}/><h3>{now.title}</h3><small>{now.artist}</small><div className="echo-section-line"><h2>Next up</h2></div>{queue.slice(index+1,index+5).map((entry,i)=><button key={`${entry.track.videoId}:${i}`} className="echo-next-track" onClick={()=>usePlayer.getState().jumpTo(index+1+i)}><EchoArtwork src={entry.track.thumbnail}/><span>{entry.track.title}<small>{entry.track.artists.map(a=>a.name).join(', ')}</small></span></button>)}</aside>}</div>
  </section>;
}
