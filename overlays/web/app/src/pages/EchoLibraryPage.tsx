import { useEffect, useRef, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router';
import { ArrowLeft, FileUp, Heart, ListMusic, Plus, Play, Search, Trash2 } from 'lucide-react';
import { EchoArtwork, EchoDialog, EchoHeader } from '@/echo/design';
import { useEchoLibrary } from '@/echo/library';
import { TrackList } from '@/components/music/TrackList';
import { playList } from '@/components/music/play';
import { hrefFor } from '@/components/music/links';
import { searchSongs } from '@/data/music/api';
import { useLibrary } from '@/data/music/queries';
import type { Track } from '@/data/music/types';

export default function EchoLibraryPage(){
  const {id}=useParams(),{pathname}=useLocation(),playlists=useEchoLibrary(s=>s.playlists),likes=useEchoLibrary(s=>s.likes);
  const [tab,setTab]=useState('Playlists'),[add,setAdd]=useState(false),[creating,setCreating]=useState(false),[name,setName]=useState(''),[error,setError]=useState('');
  const [query,setQuery]=useState(''),[hits,setHits]=useState<Track[]>([]),[searching,setSearching]=useState(false);
  const request=useRef(0);useEffect(()=>()=>{request.current++;},[]);useEffect(()=>{request.current++;setQuery('');setHits([]);setSearching(false);setError('');},[id]);
  const remote=useLibrary(tab==='Albums'?'albums':tab==='Artists'?'artists':tab==='Songs'?'songs':'playlists');
  const remoteCards=remote.data?.pages.flatMap(p=>[...p.data.grid,...p.data.shelves.flatMap(s=>s.items)])??[];
  const liked=pathname==='/echo/liked',current=liked?{id:'liked',name:'Liked songs',tracks:likes}:playlists.find(p=>p.id===id);
  const create=()=>{const clean=name.trim();if(!clean)return;try{useEchoLibrary.getState().save([{id:crypto.randomUUID(),name:clean,tracks:[],createdAt:Date.now()}]);setName('');setCreating(false);}catch{setError('Could not save the playlist. Check available storage.');}};
  const search=async()=>{if(!query.trim())return;const run=++request.current;setSearching(true);setError('');try{const next=await searchSongs(query.trim());if(run===request.current)setHits(next);}catch(e){if(run===request.current)setError(e instanceof Error?e.message:'Search failed.');}finally{if(run===request.current)setSearching(false);}};
  if(id||liked)return <section className="echo-page"><Link to="/echo/library" className="echo-back"><ArrowLeft size={18}/>Library</Link>{current?<>
    <div className="echo-collection-header">{liked?<div className="echo-liked-cover echo-glass"><Heart size={58}/></div>:<EchoArtwork src={current.tracks[0]?.thumbnail} className="echo-collection-cover"/>}<div><EchoHeader title={current.name}/><p>{current.tracks.length} songs</p><div className="echo-toolbar"><button className="echo-button" disabled={!current.tracks.length} onClick={()=>playList(current.tracks,0,{source:{type:'playlist',id:current.id,title:current.name}})}><Play size={18}/>Play</button>{!liked&&<button className="echo-button secondary" onClick={()=>{if(window.confirm(`Delete “${current.name}” from this device?`)){try{useEchoLibrary.getState().remove(current.id);}catch{setError('Could not delete this playlist.');}}}}><Trash2 size={17}/>Delete</button>}</div></div></div>
    <TrackList variant="playlist" tracks={current.tracks} source={{type:'playlist',id:current.id,title:current.name}}/>
    {!liked&&<><div className="echo-section-line"><h2>Add songs</h2></div><form className="echo-search-form echo-glass" onSubmit={e=>{e.preventDefault();void search();}}><Search size={20}/><input aria-label="Find songs to add" placeholder="Search for a song" value={query} onChange={e=>setQuery(e.target.value)}/><button disabled={searching}>{searching?'Searching…':'Search'}</button></form>
    {hits.map(t=><button className="echo-recording" key={t.videoId} onClick={()=>{try{useEchoLibrary.getState().add(current.id,t);setHits(old=>old.filter(h=>h.videoId!==t.videoId));}catch{setError('Could not save this song.');}}}><EchoArtwork src={t.thumbnail}/><span><strong>{t.title}</strong><small>{t.artists.map(a=>a.name).join(', ')}</small></span><Plus size={19}/></button>)}</>}
    {error&&<p role="alert" className="echo-error">{error}</p>}</>:<div className="echo-empty"><h2>Playlist not found</h2><Link to="/echo/library">Return to your library</Link></div>}</section>;
  const all=[...likes,...playlists.flatMap(p=>p.tracks),...(tab==='Songs'?remote.data?.pages.flatMap(p=>p.data.tracks)??[]:[])].filter((t,i,a)=>a.findIndex(x=>x.videoId===t.videoId)===i);
  return <section className="echo-page"><EchoHeader title="Your library"><button className="echo-icon echo-glass" aria-label="Add playlist" onClick={()=>setAdd(true)}><Plus size={23}/></button></EchoHeader><div className="echo-chips">{['Playlists','Albums','Artists','Songs'].map(x=><button key={x} className={tab===x?'active':''} onClick={()=>setTab(x)}>{x}</button>)}</div><div className="echo-toolbar"><Link className="echo-button secondary" to="/echo/liked"><Heart size={18}/>Liked songs</Link></div>
    {error&&<p role="alert" className="echo-error">{error}</p>}{tab==='Songs'?<><TrackList variant="playlist" tracks={all} source={{type:'playlist',title:'Your library'}}/><Link className="echo-back" to="/library/songs">YouTube Music liked songs</Link></>:<div className="echo-playlists">{tab==='Playlists'&&playlists.map(p=><Link key={p.id} to={`/echo/playlist/${encodeURIComponent(p.id)}`} className="echo-cover-card"><EchoArtwork src={p.tracks[0]?.thumbnail}/><span>{p.name}<small>{p.tracks.length} songs</small></span></Link>)}{remoteCards.map((p,i)=><Link key={`${p.id}:${i}`} to={hrefFor(p)??'/library/'+tab.toLowerCase()} className="echo-cover-card"><EchoArtwork src={p.thumbnail}/><span>{p.title}<small>{p.subtitle}</small></span></Link>)}{tab==='Playlists'&&<button className="echo-add-card" onClick={()=>setAdd(true)}><Plus size={28}/><span>Add playlist</span></button>}</div>}
    {tab!=='Playlists'&&tab!=='Songs'&&!remoteCards.length&&<p className="echo-footnote">Connect YouTube Music from Profile → Account & connections to see your saved {tab.toLowerCase()}.</p>}
    {remote.hasNextPage&&<button className="echo-button secondary" disabled={remote.isFetchingNextPage} onClick={()=>void remote.fetchNextPage()}>Load more</button>}
    {add&&<EchoDialog title="Add playlist" onClose={()=>setAdd(false)}><div className="echo-dialog-actions"><button className="echo-button secondary" onClick={()=>{setAdd(false);setCreating(true);}}><Plus size={20}/>Create playlist</button><Link className="echo-button secondary" to="/echo/import"><FileUp size={20}/>Import from Spotify</Link><Link className="echo-button secondary" to="/echo/import"><ListMusic size={20}/>Import a file</Link></div></EchoDialog>}
    {creating&&<EchoDialog title="Create playlist" onClose={()=>setCreating(false)}><form className="echo-dialog-actions" onSubmit={e=>{e.preventDefault();create();}}><input className="echo-field" aria-label="Playlist name" placeholder="Playlist name" autoFocus maxLength={160} value={name} onChange={e=>setName(e.target.value)}/><button className="echo-button" disabled={!name.trim()}>Create playlist</button></form></EchoDialog>}
  </section>;
}
