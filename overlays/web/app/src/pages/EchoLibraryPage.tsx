import { useState } from 'react';
import { Link, useParams } from 'react-router';
import { ListMusic, Plus, Play, Trash2, ArrowLeft } from 'lucide-react';
import { useEchoLibrary } from '@/echo/library';
import { TrackList } from '@/components/music/TrackList';
import { playList } from '@/components/music/play';
import { searchSongs } from '@/data/music/api';
import type { Track } from '@/data/music/types';
export default function EchoLibraryPage(){
  const {id}=useParams();const playlists=useEchoLibrary(s=>s.playlists);
  const [name,setName]=useState('');const [error,setError]=useState('');const [query,setQuery]=useState('');const [hits,setHits]=useState<Track[]>([]);const [searching,setSearching]=useState(false);
  const current=playlists.find(p=>p.id===id);
  const create=()=>{if(!name.trim())return;try{useEchoLibrary.getState().save([{id:crypto.randomUUID(),name:name.trim(),tracks:[],createdAt:Date.now()}]);setName('');}catch{setError('Could not save the playlist. Check available storage.');}};
  const search=async()=>{if(!query.trim())return;setSearching(true);setError('');try{setHits(await searchSongs(query.trim()));}catch(e){setError(e instanceof Error?e.message:'Search failed.');}finally{setSearching(false);}};
  if(id)return <section className="echo-page"><Link to="/echo/library" className="echo-back"><ArrowLeft size={18}/>Library</Link>{current?<>
    <div className="echo-heading"><span className="echo-eyebrow">YOUR PLAYLIST</span><h1>{current.name}</h1><p>{current.tracks.length} songs</p></div>
    <button className="echo-button" disabled={!current.tracks.length} onClick={()=>playList(current.tracks,0,{source:{type:'playlist',id:current.id,title:current.name}})}><Play size={18}/>Play</button>
    <TrackList tracks={current.tracks} variant="playlist" source={{type:'playlist',id:current.id,title:current.name}}/>
    <h2 className="echo-section-title">Add songs</h2><form className="echo-create" onSubmit={e=>{e.preventDefault();void search();}}><input aria-label="Find songs to add" placeholder="Search for a song" value={query} onChange={e=>setQuery(e.target.value)}/><button className="echo-button secondary" disabled={searching}>{searching?'Searching…':'Search'}</button></form>
    {hits.map(t=><button className="echo-recording" key={t.videoId} onClick={()=>{try{useEchoLibrary.getState().add(current.id,t);setHits(old=>old.filter(h=>h.videoId!==t.videoId));}catch{setError('Could not save this song.');}}}><strong>{t.title}</strong><span>{t.artists.map(a=>a.name).join(', ')} · Add to playlist</span></button>)}
    {error&&<p role="alert" className="echo-error">{error}</p>}</>:<p>Playlist not found.</p>}</section>;
  return <section className="echo-page"><header className="echo-heading"><span className="echo-eyebrow">YOUR MUSIC, CLOSE BY</span><h1>Your library</h1><p>Your playlists live here.</p></header>
    <div className="echo-toolbar"><Link className="echo-button" to="/echo/import"><Plus size={18}/>Add playlist</Link><Link className="echo-button secondary" to="/library/playlists">YouTube Music library</Link></div>
    <form className="echo-create" onSubmit={e=>{e.preventDefault();create();}}><input aria-label="New playlist name" placeholder="Name a new playlist" maxLength={160} value={name} onChange={e=>setName(e.target.value)}/><button className="echo-button secondary" disabled={!name.trim()}>Create playlist</button></form>
    {error&&<p role="alert" className="echo-error">{error}</p>}{!playlists.length&&<div className="echo-empty"><ListMusic size={42}/><h2>Make this space yours.</h2><p>Create a playlist or bring your favourites over.</p><Link to="/echo/import">Import from Spotify</Link></div>}
    <div className="echo-playlists">{playlists.map(p=><article key={p.id}><Link to={`/echo/playlist/${p.id}`} className="echo-cover">{p.tracks[0]?.thumbnail?<img src={p.tracks[0].thumbnail} alt=""/>:<ListMusic size={48}/>}</Link><Link to={`/echo/playlist/${p.id}`}><h2>{p.name}</h2></Link><div className="echo-list-meta"><span>{p.tracks.length} songs</span><button aria-label={`Delete ${p.name}`} onClick={()=>{if(window.confirm(`Delete “${p.name}” from this device?`)){try{useEchoLibrary.getState().remove(p.id);}catch{setError('Could not delete the playlist.');}}}}><Trash2 size={16}/></button></div></article>)}</div></section>;
}
