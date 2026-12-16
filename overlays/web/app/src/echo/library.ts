import { create } from 'zustand';
import type { Track } from '@/data/music/types';
export interface PersonalPlaylist { id:string; name:string; tracks:Track[]; createdAt:number }
const KEY='echo:personal-library:v1';
function read():PersonalPlaylist[]{
  try {const value:unknown=JSON.parse(localStorage.getItem(KEY)??'[]');return Array.isArray(value)?value.filter((p):p is PersonalPlaylist=>!!p&&typeof p.id==='string'&&typeof p.name==='string'&&Array.isArray(p.tracks)):[];} catch{return [];}
}
export const useEchoLibrary=create<{
  playlists:PersonalPlaylist[];
  save:(incoming:PersonalPlaylist[])=>void;
  remove:(id:string)=>void;
  add:(id:string,track:Track)=>void;
}>((set,get)=>{
  const persist=(playlists:PersonalPlaylist[])=>{localStorage.setItem(KEY,JSON.stringify(playlists));set({playlists});};
  return {playlists:read(),save(incoming){persist([...incoming,...get().playlists]);},
    remove(id){persist(get().playlists.filter(p=>p.id!==id));},
    add(id,track){persist(get().playlists.map(p=>p.id===id?{...p,tracks:p.tracks.some(t=>t.videoId===track.videoId)?p.tracks:[...p.tracks,track]}:p));},
  };
});
