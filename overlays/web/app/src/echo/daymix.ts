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
const hash=(text:string)=>{let h=0;for(const c of text)h=(Math.imul(h,31)+c.charCodeAt(0))|0;return(h>>>0)%10000/10000;};
const artist=(t:Track)=>t.artists.map(a=>a.name).join(', ');
export function buildDaymix(pool:readonly Track[],history:readonly PlayRecord[],likes:ReadonlySet<string>,owner:string,now=new Date(),contexts:ReadonlyMap<string,string>=new Map()){
 const period=dayPeriod(now),byId=new Map<string,PlayRecord[]>(),affinity=new Map<string,number>();
 for(const r of history.slice(0,1500)){byId.set(r.videoId,[...(byId.get(r.videoId)??[]),r]);if(r.listenedMs>=30000||r.listenedMs===0)affinity.set(r.artist.toLowerCase(),(affinity.get(r.artist.toLowerCase())??0)+1);}
 const unique=[...new Map(pool.filter(t=>t.videoId&&t.title&&!t.unavailable).map(t=>[t.videoId,t])).values()].slice(0,1500);
 const ranked=unique.map(t=>{let score=likes.has(t.videoId)?5:0;score+=Math.min(8,affinity.get(artist(t).toLowerCase())??0)*.3;
  for(const e of (byId.get(t.videoId)??[]).slice(0,12)){const age=Math.max(0,now.getTime()-e.playedAt)/86400000,w=Math.exp(-age/21),skip=e.listenedMs>0&&e.listenedMs<15000&&(!e.durationSec||e.durationSec>45);score+=w*(skip?-4:e.listenedMs>=30000?2:.25);if(!skip&&dayPeriod(new Date(e.playedAt)).key===period.key)score+=w*1.2;}
  const tag=mixTag(t,contexts.get(t.videoId));if(period.key==='morning'&&['Acoustic','Devotional'].includes(tag??'')||period.key==='noon'&&['Rock','Dance'].includes(tag??'')||['night','midnight'].includes(period.key)&&['Chill','Jazz','Acoustic'].includes(tag??''))score+=2;
  return{track:t,score:score+hash(`${owner}:${period.stamp}:${t.videoId}`)*2};
 }).sort((a,b)=>b.score-a.score).map(t=>t.track);
 const tracks:Track[]=[];while(ranked.length&&tracks.length<30){let i=ranked.findIndex(t=>artist(t).toLowerCase()!==artist(tracks.at(-1)??t).toLowerCase());if(i<0)i=0;tracks.push(ranked.splice(i,1)[0]!);}
 const counts=new Map<string,number>();for(const t of tracks.slice(0,12)){const tag=mixTag(t,contexts.get(t.videoId));if(tag)counts.set(tag,(counts.get(tag)??0)+1);}
 const dominant=[...counts].sort((a,b)=>b[1]-a[1])[0]?.[0],lead=dominant??(tracks[0]?artist(tracks[0]).split(',')[0]?.slice(0,30):undefined);
 const title=period.key==='morning'?(lead?`First Light, ${lead}`:'First Light'):period.key==='noon'?(lead?`${lead} Afternoon`:'Afternoon Current'):period.key==='evening'?(lead?`Golden Hour, ${lead}`:'Golden Hour'):period.key==='night'?(lead?`${lead} After Dark`:'After Dark'):(lead?`${lead}, After Hours`:'Quiet Hours');
 return{period,tracks,title,subtitle:`${period.label} · ${tracks.length?`${tracks.length} songs · ${dominant??'From your listening'}`:'Play or like a few songs to make this mix yours'}`,art:tracks[0]?.thumbnail??null};
}
