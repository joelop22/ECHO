import {profileKey,onProfileChange} from './profileStorage';
import { create } from 'zustand';
import type { Track } from '@/data/music/types';
import { libraryData, type LibraryData, type PersonalPlaylist } from './libraryData';
export type { PersonalPlaylist } from './libraryData';
const KEY='echo:personal-library:v1';
function read():LibraryData{
  try {return libraryData(JSON.parse(localStorage.getItem(profileKey(KEY))??'[]'));} catch{return {playlists:[],likes:[]};}
}
export const useEchoLibrary=create<{
  playlists:PersonalPlaylist[];
  likes:Track[];
  save:(incoming:PersonalPlaylist[])=>void;
  remove:(id:string)=>void;
  add:(id:string,track:Track)=>void;
  setLiked:(track:Track,liked:boolean)=>void;
  restore:(value:unknown)=>void;
}>((set,get)=>{
  const persist=(change:Partial<LibraryData>)=>{const next=libraryData({...get(),...change});localStorage.setItem(profileKey(KEY),JSON.stringify({version:2,...next}));set(next);};
  return {...read(),save(incoming){persist({playlists:[...incoming,...get().playlists.filter(p=>!incoming.some(n=>n.id===p.id))]});},
    remove(id){persist({playlists:get().playlists.filter(p=>p.id!==id)});},
    add(id,track){persist({playlists:get().playlists.map(p=>p.id===id?{...p,tracks:p.tracks.some(t=>t.videoId===track.videoId)?p.tracks:[...p.tracks,track]}:p)});},
    setLiked(track,liked){persist({likes:liked?[track,...get().likes.filter(t=>t.videoId!==track.videoId)]:get().likes.filter(t=>t.videoId!==track.videoId)});},
    restore(value){const next=libraryData(value);persist({playlists:[...next.playlists,...get().playlists.filter(p=>!next.playlists.some(n=>n.id===p.id))],likes:[...next.likes,...get().likes]});},
  };
});

onProfileChange(()=>useEchoLibrary.setState(read()));
