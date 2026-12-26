import {profileKey,onProfileChange} from './profileStorage';
import { create } from 'zustand';
export interface EchoPreferences {glass:'Liquid'|'Frosted'|'Minimal';intensity:number;opening:boolean}
const KEY='echo:preferences:v1';
export function echoPreferences(value:unknown):EchoPreferences{const v=(value&&typeof value==='object'?value:{}) as Partial<EchoPreferences>;return {glass:v.glass==='Frosted'||v.glass==='Minimal'?v.glass:'Liquid',intensity:typeof v.intensity==='number'&&Number.isFinite(v.intensity)?Math.max(20,Math.min(100,v.intensity)):85,opening:typeof v.opening==='boolean'?v.opening:true};}
function read(){try{return echoPreferences(JSON.parse(localStorage.getItem(profileKey(KEY))??'{}'));}catch{return echoPreferences(null);}}
export const useEchoPreferences=create<EchoPreferences&{update:(change:Partial<EchoPreferences>)=>void}>((set,get)=>({...read(),update(change){const next=echoPreferences({...get(),...change});try{localStorage.setItem(profileKey(KEY),JSON.stringify(next));}catch{/* Applies for this session. */}set(next);}}));

onProfileChange(()=>useEchoPreferences.setState(read()));
