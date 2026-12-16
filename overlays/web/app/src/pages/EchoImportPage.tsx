import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { ArrowLeft, Check, FileUp, ExternalLink, Search, X, LoaderCircle } from 'lucide-react';
import type { SpotifyTrack } from '@opentune/shared/bridge';
import type { Track } from '@/data/music/types';
import { searchSongs } from '@/data/music/api';
import { matchToYouTube } from '@/data/spotify/api';
import { readExport, type ImportList } from '@/echo/import';
import { useEchoLibrary } from '@/echo/library';
interface Row {list:number;original:SpotifyTrack;match:Track|null;error:string|null;done:boolean}
export default function EchoImportPage(){
  const nav=useNavigate();const input=useRef<HTMLInputElement>(null);const alive=useRef(true);const generation=useRef(0);const lookup=useRef(0);
  const [lists,setLists]=useState<ImportList[]>([]);const [rows,setRows]=useState<Row[]>([]);const [busy,setBusy]=useState(false);const [error,setError]=useState('');
  const [edit,setEdit]=useState<number|null>(null);const [query,setQuery]=useState('');const [hits,setHits]=useState<Track[]>([]);const [looking,setLooking]=useState(false);
  useEffect(()=>{alive.current=true;return()=>{alive.current=false;generation.current++;lookup.current++;};},[]);
  const update=(index:number,change:Partial<Row>)=>{if(alive.current)setRows(old=>old.map((r,i)=>i===index?{...r,...change}:r));};
  const load=async(file:File)=>{
    setError('');setBusy(true);const run=++generation.current;
    try{
      const next=await readExport(file);if(!alive.current||run!==generation.current)return;
      const flat=next.flatMap((l,list)=>l.tracks.map(original=>({list,original,match:null,error:null,done:false} as Row)));
      setLists(next);setRows(flat);let cursor=0;
      await Promise.all(Array.from({length:Math.min(3,flat.length)},async()=>{
        while(cursor<flat.length&&alive.current&&run===generation.current){
          const index=cursor++;const row=flat[index]!;
          try{const match=await matchToYouTube(row.original);if(run===generation.current)update(index,{match,done:true,error:match?null:'No matching recording found'});}
          catch(e){if(run===generation.current)update(index,{done:true,error:e instanceof Error?e.message:'Could not search. Try again.'});}
        }
      }));
    }catch(e){if(alive.current&&run===generation.current)setError(e instanceof Error?e.message:'Could not read this export.');}
    finally{if(alive.current&&run===generation.current)setBusy(false);}
  };
  const stop=()=>{generation.current++;setBusy(false);setRows(old=>old.map(r=>r.done?r:{...r,done:true,error:'Not matched — choose a recording manually'}));};
  const save=()=>{try{
    const saved=lists.map((l,index)=>({id:crypto.randomUUID(),name:l.name,tracks:rows.filter(r=>r.list===index&&r.match).map(r=>r.match!),createdAt:Date.now()})).filter(p=>p.tracks.length);
    useEchoLibrary.getState().save(saved);nav('/echo/library');
  }catch{setError('Could not save your playlists. Check available storage and try again.');}};
  const find=async()=>{
    if(!query.trim())return;const run=++lookup.current;setLooking(true);setError('');
    try{const results=await searchSongs(query.trim());if(alive.current&&run===lookup.current)setHits(results);}
    catch(e){if(alive.current&&run===lookup.current)setError(e instanceof Error?e.message:'Search failed.');}
    finally{if(alive.current&&run===lookup.current)setLooking(false);}
  };
  const close=()=>{lookup.current++;setEdit(null);setLooking(false);};
  const matched=rows.filter(r=>r.match).length;const done=rows.filter(r=>r.done).length;
  return <section className="echo-page"><Link to="/echo/library" className="echo-back"><ArrowLeft size={18}/>Library</Link>
    <header className="echo-heading"><span className="echo-eyebrow">BRING YOUR FAVOURITES</span><h1>Import from Spotify</h1><p>Export your playlists with Exportify, then choose the CSV or ZIP file here.</p></header>
    <div className="echo-toolbar"><a className="echo-button" href="https://exportify.app/" target="_blank" rel="noreferrer"><ExternalLink size={18}/>Open Exportify</a>
      <button className="echo-button secondary" disabled={busy} onClick={()=>input.current?.click()}><FileUp size={18}/>Choose exported file</button>
      <input ref={input} hidden type="file" accept=".csv,.zip,text/csv,application/zip" onChange={e=>{const file=e.target.files?.[0];e.target.value='';if(file)void load(file);}}/></div>
    <p className="echo-footnote">Your file stays on this device. Track names and artists are searched on YouTube Music to find the recordings.</p>
    {error&&<p role="alert" className="echo-error">{error}</p>}
    {!!rows.length&&<><div className="echo-import-progress"><strong>{busy?`Matching ${done} of ${rows.length}`:`${matched} matched · ${rows.length-matched} need review`}</strong><progress value={done} max={rows.length}/>{busy&&<button className="echo-button secondary" onClick={stop}>Stop matching</button>}</div>
      <div className="echo-import-rows">{rows.map((r,index)=><article key={`${r.list}-${index}`}><span className="echo-status">{!r.done?<LoaderCircle size={19}/>:r.match?<Check size={19}/>:<Search size={19}/>}</span><div><strong>{r.original.title}</strong><p>{r.original.artist} · {lists[r.list]?.name}</p><small>{r.match?`${r.match.title} — ${r.match.artists.map(a=>a.name).join(', ')}`:r.error??'Finding a recording…'}</small></div>
        <button className="echo-button secondary" disabled={busy} onClick={()=>{lookup.current++;setEdit(index);setQuery(`${r.original.title} ${r.original.artist}`);setHits([]);setLooking(false);}}>Choose recording</button></article>)}</div>
      <button className="echo-button" disabled={busy||!matched} onClick={save}>Save {matched} matched songs</button><p className="echo-footnote">Only matched songs are saved. Review the remaining songs before continuing.</p></>}
    {edit!==null&&<div className="echo-modal-scrim"><section className="echo-modal" role="dialog" aria-modal="true" aria-label="Choose recording"><button className="echo-modal-close" aria-label="Close" onClick={close}><X/></button><h2>Choose recording</h2>
      <form className="echo-create" onSubmit={e=>{e.preventDefault();void find();}}><input aria-label="Search for a recording" autoFocus value={query} onChange={e=>setQuery(e.target.value)}/><button className="echo-button" disabled={looking}>Search</button></form>
      {looking&&<p>Searching…</p>}{hits.map(track=><button key={track.videoId} className="echo-recording" onClick={()=>{update(edit,{match:track,error:null,done:true});close();}}><strong>{track.title}</strong><span>{track.artists.map(a=>a.name).join(', ')} · {track.durationSec?`${Math.floor(track.durationSec/60)}:${String(track.durationSec%60).padStart(2,'0')}`:''}</span></button>)}</section></div>}
  </section>;
}
