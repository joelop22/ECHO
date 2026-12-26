import { useEffect, useMemo, useState } from 'react';
import type { Track } from '@/data/music/types';
import { ListenLog, LikedSongs } from '@/reco/listenLog';
import { useEchoLibrary } from './library';
import { useEchoProfile } from './profileRuntime';
import { buildDaymix,dayPeriod } from './daymix';
export function useDayPeriod(){
 const [period,setPeriod]=useState(()=>dayPeriod());
 useEffect(()=>{const refresh=()=>setPeriod(old=>{const p=dayPeriod();return p.stamp===old.stamp?old:p;});const timer=setInterval(refresh,15000);window.addEventListener('focus',refresh);document.addEventListener('visibilitychange',refresh);return()=>{clearInterval(timer);window.removeEventListener('focus',refresh);document.removeEventListener('visibilitychange',refresh);};},[]);
 return period;
}
export function useDaymix(extras:Track[],sourceTitle:string){
 const period=useDayPeriod(),owner=useEchoProfile(s=>s.owner),likes=useEchoLibrary(s=>s.likes),lists=useEchoLibrary(s=>s.playlists);
 const [revision,setRevision]=useState(0);
 useEffect(()=>ListenLog.onAdd(()=>setRevision(v=>v+1)),[]);
 return useMemo(()=>{
  const records=ListenLog.records(),contexts=new Map<string,string>();
  for(const p of lists.slice(0,40))for(const t of p.tracks.slice(0,80))contexts.set(t.videoId,(contexts.get(t.videoId)??'')+' '+p.name);
  for(const t of extras)if(!contexts.has(t.videoId))contexts.set(t.videoId,sourceTitle);
  const saved:Track[]=records.filter(r=>r.title).slice(0,300).map(r=>({videoId:r.videoId,title:r.title!,artists:[{name:r.artist,id:null}],album:r.albumName?{name:r.albumName,id:null}:null,thumbnail:r.thumbnail??null,durationSec:r.durationSec,explicit:false,index:null,plays:null}));
  const liked=new Set([...likes.map(t=>t.videoId),...LikedSongs.current(records).ids]);
  return buildDaymix([...likes.slice(0,300),...lists.slice(0,12).flatMap(p=>p.tracks.slice(0,25)),...saved,...extras.slice(0,200)],records,liked,owner,new Date(),contexts);
 },[owner,period.stamp,likes,lists,extras,sourceTitle,revision]);
}
