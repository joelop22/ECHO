import type { Track } from '@/data/music/types';
import type { PlayRecord } from '@/reco/listenLog';
export interface DayPeriod{key:string;label:string;nextAt:number;stamp:string}
export function dayPeriod(now=new Date()):DayPeriod{
 const hour=now.getHours(),[key,end]=hour<5?['midnight',5] as const:hour<11?['morning',11] as const:hour<16?['noon',16] as const:hour<20?['evening',20] as const:['night',24] as const;
 const next=new Date(now);next.setHours(end,0,0,0);
 return{key,label:key[0]!.toUpperCase()+key.slice(1),nextAt:next.getTime(),stamp:`${now.getFullYear()}-${now.getMonth()}-${now.getDate()}:${key}:${Intl.DateTimeFormat().resolvedOptions().timeZone}:${now.getTimezoneOffset()}`};
}
const tags:[string,RegExp][]=[['Malayalam',/malayalam|മലയാള|[\u0D00-\u0D7F]/i],['Tamil',/tamil|[\u0B80-\u0BFF]/i],['Hindi',/hindi/i],['Rock',/\brock\b|guitar|metal/i],['Acoustic',/acoustic|unplugged/i],['Jazz',/\bjazz\b/i],['Chill',/chill|ambient|lo.fi|relax/i],['Devotional',/devotional|worship|christian/i],['Dance',/dance|party|edm/i]];
export function mixTag(track:Track,context=''){return tags.find(([,re])=>re.test(track.title+' '+context))?.[0];}
const moods:Record<string,RegExp>={
 morning:/\b(morning|sunrise|coffee|breakfast|uplifting|feel.good|happy|devotional|worship)\b/i,
 noon:/\b(afternoon|noon|upbeat|dance|party|workout|energy|energetic|edm|rock)\b/i,
 evening:/\b(evening|sunset|golden.hour|indie|mellow|soulful|unwind|acoustic)\b/i,
 night:/\b(night|chill|smooth|jazz|relax|slow|lo.fi)\b/i,
 midnight:/\b(midnight|after.hours|sleep|ambient|instrumental|quiet|piano|deep.focus|lo.fi)\b/i
};
export const matchesMood=(key:string,text:string)=>moods[key]?.test(text)??false;
export const discoveryQuery=(key:string)=>({
 morning:'uplifting morning acoustic music playlist',noon:'upbeat energy dance music playlist',
 evening:'golden hour mellow indie music playlist',night:'chill night jazz music playlist',
 midnight:'midnight ambient instrumental quiet music playlist'
} as Record<string,string>)[key]??'midnight ambient instrumental quiet music playlist';
const hasMood=(text:string)=>Object.values(moods).some(re=>re.test(text));
const hash=(text:string)=>{let h=0x811c9dc5|0;for(let i=0;i<text.length;i++)h=Math.imul(h^text.charCodeAt(i),16777619);h=Math.imul(h^(h>>>16),0x7feb352d);h=Math.imul(h^(h>>>15),0x846ca68b);return((h^(h>>>16))>>>0)/4294967296;};
const artist=(t:Track)=>t.artists.map(a=>a.name).join(', ');
export function buildDaymix(pool:readonly Track[],history:readonly PlayRecord[],likes:ReadonlySet<string>,owner:string,now=new Date(),contexts:ReadonlyMap<string,string>=new Map(),discoveryIds:ReadonlySet<string>=new Set()){
 const period=dayPeriod(now),byId=new Map<string,PlayRecord[]>(),affinity=new Map<string,number>();
 for(const r of history.slice(0,1500)){byId.set(r.videoId,[...(byId.get(r.videoId)??[]),r]);if(r.listenedMs>=30000||r.listenedMs===0)affinity.set(r.artist.toLowerCase(),(affinity.get(r.artist.toLowerCase())??0)+1);}
 const unique=[...new Map(pool.filter(t=>t.videoId&&t.title&&!t.unavailable).map(t=>[t.videoId,t])).values()].slice(0,1500);
 const ranked=unique.map(t=>{let score=likes.has(t.videoId)?5:0;score+=Math.min(8,affinity.get(artist(t).toLowerCase())??0)*.3;
  for(const e of (byId.get(t.videoId)??[]).slice(0,12)){const age=Math.max(0,now.getTime()-e.playedAt)/86400000,w=Math.exp(-age/21),skip=e.listenedMs>0&&e.listenedMs<15000&&(!e.durationSec||e.durationSec>45);score+=w*(skip?-7:e.listenedMs>=30000?2:.25);if(!skip&&dayPeriod(new Date(e.playedAt)).key===period.key)score+=w*1.2;}
  const text=t.title+' '+(contexts.get(t.videoId)??'');if(matchesMood(period.key,text))score+=12;else if(hasMood(text))score-=3;
  return{track:t,score:score+hash(`${owner}:${period.stamp}:${t.videoId}`)*3};
 }).sort((a,b)=>b.score-a.score).map(t=>t.track);
 const fresh=ranked.filter(t=>discoveryIds.has(t.videoId)&&!byId.has(t.videoId)&&!likes.has(t.videoId)&&matchesMood(period.key,contexts.get(t.videoId)??'')&&(!hasMood(t.title)||matchesMood(period.key,t.title)));
 const freshIds=new Set(fresh.map(t=>t.videoId));
 const known=ranked.filter(t=>!discoveryIds.has(t.videoId)||byId.has(t.videoId)||likes.has(t.videoId));
 const compatible=known.filter(t=>{const text=t.title+' '+(contexts.get(t.videoId)??'');return matchesMood(period.key,text)||!hasMood(text);});
 const familiar=compatible.length+fresh.length>=12?compatible:known;
 const freshLimit=Math.min(fresh.length,Math.max(10,30-familiar.length)),familiarLimit=30-freshLimit;
 let newUsed=0,familiarUsed=0;const tracks:Track[]=[];
 while(tracks.length<30){
  const canNew=fresh.length>0&&newUsed<freshLimit,canFamiliar=familiar.length>0&&familiarUsed<familiarLimit;
  if(!canNew&&!canFamiliar)break;
  const wantsNew=canNew&&(!canFamiliar||tracks.length%3===2),primary=wantsNew?fresh:familiar,secondary=wantsNew?familiar:fresh;
  const previous=tracks.at(-1),different=(t:Track)=>!previous||artist(t).toLowerCase()!==artist(previous).toLowerCase();
  const preferred=primary.findIndex(different),other=(wantsNew?canFamiliar:canNew)?secondary.findIndex(different):-1;
  const usePrimary=preferred>=0||other<0;
  tracks.push(usePrimary?primary.splice(Math.max(0,preferred),1)[0]!:secondary.splice(other,1)[0]!);
  if(usePrimary?wantsNew:!wantsNew)newUsed++;else familiarUsed++;
 }
 const counts=new Map<string,number>();for(const t of tracks.slice(0,12)){const tag=mixTag(t,contexts.get(t.videoId));if(tag)counts.set(tag,(counts.get(tag)??0)+1);}
 const dominant=[...counts].sort((a,b)=>b[1]-a[1])[0]?.[0],lead=dominant??(tracks[0]?artist(tracks[0]).split(',')[0]?.slice(0,30):undefined);
 const title=period.key==='morning'?(lead?`First Light, ${lead}`:'First Light'):period.key==='noon'?(lead?`${lead} Afternoon`:'Afternoon Current'):period.key==='evening'?(lead?`Golden Hour, ${lead}`:'Golden Hour'):period.key==='night'?(lead?`${lead} After Dark`:'After Dark'):(lead?`${lead}, After Hours`:'Quiet Hours');
 const newCount=tracks.filter(t=>freshIds.has(t.videoId)).length;
 return{period,tracks,title,subtitle:`${period.label} · ${tracks.length?`${tracks.length} songs · ${dominant??'For your '+period.label.toLowerCase()}${newCount?' · '+newCount+' new to you':''}`:'Play or like a few songs to make this mix yours'}`,art:tracks[0]?.thumbnail??null};
}
