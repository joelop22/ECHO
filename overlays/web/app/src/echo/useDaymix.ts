import { useEffect, useMemo, useState } from 'react';
import type { Track } from '@/data/music/types';
import { ListenLog, LikedSongs } from '@/reco/listenLog';
import { useEchoLibrary } from './library';
import { useEchoProfile } from './profileRuntime';
import { buildDaymix,dayPeriod,discoveryQuery,matchesMood,type DayPeriod } from './daymix';
import {fetchSearch,fetchPlaylist} from '@/data/music/api';
export function useDayPeriod(){
 const [period,setPeriod]=useState(()=>dayPeriod());
 useEffect(()=>{const refresh=()=>setPeriod(old=>{const p=dayPeriod();return p.stamp===old.stamp?old:p;});const timer=setInterval(refresh,15000);window.addEventListener('focus',refresh);document.addEventListener('visibilitychange',refresh);return()=>{clearInterval(timer);window.removeEventListener('focus',refresh);document.removeEventListener('visibilitychange',refresh);};},[]);
 return period;
}
export interface DaymixDiscovery{tracks:Track[];context:string}
const emptyDiscovery:DaymixDiscovery={tracks:[],context:''};
const discoveredByPeriod=new Map<string,DaymixDiscovery>();
export function useDaymixDiscovery(owner:string,period:DayPeriod,enabled:boolean){
 const key=owner+':'+period.stamp;
 const [result,setResult]=useState<{key:string;value:DaymixDiscovery}>({key:'',value:emptyDiscovery});
 useEffect(()=>{
  if(!enabled)return;
  let active=true;
  const cached=discoveredByPeriod.get(key);
  if(cached){setResult({key,value:cached});return;}
  void (async()=>{
   try{
    const result=await fetchSearch(discoveryQuery(period.key));
    if(!active)return;
    const playlist=[...result.playlists,...result.top].find(p=>p.kind==='playlist'&&matchesMood(period.key,p.title));
    if(!playlist)return;
    const page=await fetchPlaylist(playlist.id);
    if(!active)return;
    const value={tracks:page.page.tracks.filter(t=>!t.unavailable).slice(0,40),context:playlist.title};
    if(value.tracks.length){
     discoveredByPeriod.set(key,value);
     if(discoveredByPeriod.size>5)discoveredByPeriod.delete(discoveredByPeriod.keys().next().value!);
     setResult({key,value});
    }
   }catch{/* Offline or no appropriate provider result: keep the personalized pool. */}
  })();
  return()=>{active=false;};
 },[key,period.key,enabled]);
 return enabled&&result.key===key?result.value:emptyDiscovery;
}
export function useDaymix(extras:Track[],sourceTitle:string,sourceTracks:Track[],discovery:DaymixDiscovery){
 const period=useDayPeriod(),owner=useEchoProfile(s=>s.owner),likes=useEchoLibrary(s=>s.likes),lists=useEchoLibrary(s=>s.playlists);
 const [revision,setRevision]=useState(0);
 useEffect(()=>ListenLog.onAdd(()=>setRevision(v=>v+1)),[]);
 return useMemo(()=>{
  const records=ListenLog.records(),contexts=new Map<string,string>();
  for(const p of lists.slice(0,40))for(const t of p.tracks.slice(0,80))contexts.set(t.videoId,(contexts.get(t.videoId)??'')+' '+p.name);
  for(const t of sourceTracks)if(!contexts.has(t.videoId))contexts.set(t.videoId,sourceTitle);
  const saved:Track[]=records.filter(r=>r.title).slice(0,300).map(r=>({videoId:r.videoId,title:r.title!,artists:[{name:r.artist,id:null}],album:r.albumName?{name:r.albumName,id:null}:null,thumbnail:r.thumbnail??null,durationSec:r.durationSec,explicit:false,index:null,plays:null}));
  const liked=new Set([...likes.map(t=>t.videoId),...LikedSongs.current(records).ids]);
  const local=[...likes.slice(0,300),...lists.slice(0,12).flatMap(p=>p.tracks.slice(0,25)),...saved,...sourceTracks.slice(0,100),...extras.slice(0,200)];
  const localIds=new Set(local.map(t=>t.videoId)),fresh=discovery.tracks.filter(t=>!localIds.has(t.videoId));
  for(const t of fresh)contexts.set(t.videoId,discovery.context);
  return buildDaymix([...local,...fresh],records,liked,owner,new Date(),contexts,new Set(fresh.map(t=>t.videoId)));
 },[owner,period.stamp,likes,lists,extras,sourceTracks,sourceTitle,discovery,revision]);
}
