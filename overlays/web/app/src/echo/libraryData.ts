import type { Track } from '@/data/music/types';
export interface PersonalPlaylist {id:string;name:string;tracks:Track[];createdAt:number}
export interface LibraryData {playlists:PersonalPlaylist[];likes:Track[]}
const obj=(v:unknown):Record<string,unknown>|null=>v!==null&&typeof v==='object'&&!Array.isArray(v)?v as Record<string,unknown>:null;
/** Reject damaged records instead of crashing music rows during an upgrade or restore. */
export function validTrack(value:unknown):Track|null{
  const v=obj(value);if(!v||typeof v.videoId!=='string'||!v.videoId||typeof v.title!=='string'||!Array.isArray(v.artists))return null;
  const artists=v.artists.flatMap(a=>{const artist=obj(a);return artist&&typeof artist.name==='string'?[{name:artist.name,id:typeof artist.id==='string'?artist.id:null}]:[];});
  const album=obj(v.album);
  return {videoId:v.videoId,title:v.title,artists,album:album&&typeof album.name==='string'?{name:album.name,id:typeof album.id==='string'?album.id:null}:null,
    durationSec:typeof v.durationSec==='number'&&Number.isFinite(v.durationSec)&&v.durationSec>=0?v.durationSec:null,
    explicit:v.explicit===true,thumbnail:typeof v.thumbnail==='string'?v.thumbnail:null,index:typeof v.index==='number'?v.index:null,plays:typeof v.plays==='string'?v.plays:null};
}
export function libraryData(value:unknown):LibraryData{
  const v=obj(value),raw=Array.isArray(value)?value:Array.isArray(v?.playlists)?v.playlists:[];
  const ids=new Set<string>();
  const playlists=raw.slice(0,1000).flatMap(item=>{const p=obj(item);if(!p||typeof p.id!=='string'||!p.id||ids.has(p.id)||typeof p.name!=='string'||!p.name.trim()||!Array.isArray(p.tracks))return [];ids.add(p.id);
    return [{id:p.id,name:p.name.trim().slice(0,160),tracks:p.tracks.slice(0,10000).map(validTrack).filter((t):t is Track=>!!t),createdAt:typeof p.createdAt==='number'&&Number.isFinite(p.createdAt)?p.createdAt:0}];});
  const likes=(Array.isArray(v?.likes)?v.likes:[]).slice(0,10000).map(validTrack).filter((t):t is Track=>!!t).filter((t,i,all)=>all.findIndex(x=>x.videoId===t.videoId)===i);
  return {playlists,likes};
}
