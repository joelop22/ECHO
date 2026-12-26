import {profileKey,onProfileChange} from './profileStorage';
import { create } from 'zustand';
import type { MusicItem } from '@/data/music/types';
export type NightMode='Lyrics'|'Artwork'|'Black screen';
export interface DesktopFeatures {nightMode:NightMode;nightBrightness:number;lyricBlur:boolean}
const KEY='echo:desktop:v6';
export function desktopFeatures(raw:unknown):DesktopFeatures {
 const v=(raw&&typeof raw==='object'?raw:{}) as Partial<DesktopFeatures>;
 return {nightMode:v.nightMode==='Artwork'||v.nightMode==='Black screen'?v.nightMode:'Lyrics',nightBrightness:typeof v.nightBrightness==='number'&&Number.isFinite(v.nightBrightness)?Math.max(5,Math.min(100,v.nightBrightness)):25,lyricBlur:typeof v.lyricBlur==='boolean'?v.lyricBlur:true};
}
function read(){try{return desktopFeatures(JSON.parse(localStorage.getItem(profileKey(KEY))??'{}'));}catch{return desktopFeatures(null);}}
export const useDesktopFeatures=create<DesktopFeatures&{update:(v:Partial<DesktopFeatures>)=>void}>((set,get)=>({...read(),update(v){const next=desktopFeatures({...get(),...v});try{localStorage.setItem(profileKey(KEY),JSON.stringify(next));}catch{/* Still applies for this session. */}set(next);}}));
export const RECENT_KEY='echo:recent-searches';
export function readRecent():string[]{try{const v:unknown=JSON.parse(localStorage.getItem(profileKey(RECENT_KEY))??'[]');return Array.isArray(v)?mergeRecent(v.filter((x):x is string=>typeof x==='string'),[]):[];}catch{return [];}}
export function mergeRecent(current:readonly string[],previous:readonly string[]):string[]{const seen=new Set<string>();return [...current,...previous].map(x=>x.trim()).filter(x=>{const key=x.toLocaleLowerCase();if(!x||seen.has(key))return false;seen.add(key);return true;}).slice(0,8);}
export function saveRecent(value:readonly string[]){try{localStorage.setItem(profileKey(RECENT_KEY),JSON.stringify(value));}catch{/* Searching works when storage is unavailable. */}}
export function choosePlaylist(items:readonly MusicItem[],previous:string|null,seed:number):MusicItem|undefined {
 const unique=[...new Map(items.filter(x=>x.kind==='playlist'||x.kind==='spotify-playlist').map(x=>[`${x.kind}:${x.id}`,x])).values()];
 const daily=unique.filter(x=>x.kind==='spotify-playlist'&&/\bdaily\s+(mix|playlist)\b/i.test(x.title));
 const pool=daily.length?daily:unique;
 return pool.find(x=>`${x.kind}:${x.id}`===previous)??pool[Math.floor(Math.max(0,Math.min(.999999,seed))*pool.length)];
}
export const homeChoices=new Map<string,{id:string|null;seed:number}>();

export function nightLineIndex(lines:readonly {timeMs:number}[],synced:boolean,position:number,duration:number):number {
 if(!synced)return duration>0?Math.floor(Math.max(0,Math.min(.999999,position/duration))*lines.length):0;
 return lines.findLastIndex(line=>line.timeMs<=position);
}

onProfileChange(()=>useDesktopFeatures.setState(read()));
