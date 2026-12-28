import {describe,it,expect} from 'vitest';
import {buildDaymix,dayPeriod,discoveryQuery} from './daymix';
import type {Track} from '@/data/music/types';
const at=(h:number)=>new Date(2026,11,26,h,0,0);
const track=(id:string,artist='Artist'):Track=>({videoId:id,title:`Song ${id}`,artists:[{name:artist,id:null}],thumbnail:null,durationSec:180,album:null,explicit:false,index:null,plays:null});
describe('Time-of-day mixes',()=>{
 it('switches at every local boundary, including midnight',()=>{for(const [hour,key] of [[0,'midnight'],[4,'midnight'],[5,'morning'],[10,'morning'],[11,'noon'],[15,'noon'],[16,'evening'],[19,'evening'],[20,'night'],[23,'night']] as const)expect(dayPeriod(at(hour)).key).toBe(key);expect(dayPeriod(at(23)).nextAt).toBe(new Date(2026,11,27,0).getTime());});
 it('keeps a stable daily selection with likes and artist diversity',()=>{const pool=Array.from({length:36},(_,i)=>track(String(i),i%2?'A':'B'));const mix=buildDaymix(pool,[],new Set(['34']),'alice',at(13));expect(mix).toEqual(buildDaymix(pool,[],new Set(['34']),'alice',at(13)));expect(mix.tracks[0]?.videoId).toBe('34');expect(mix.tracks).toHaveLength(30);expect(mix.tracks.slice(1).every((t,i)=>t.artists[0]?.name!==mix.tracks[i]?.artists[0]?.name)).toBe(true);});
 it('penalises early skips and uses real playlist context in the name',()=>{const pool=[track('a','A'),track('b','B')];const mix=buildDaymix(pool,[{videoId:'a',artist:'A',durationSec:180,listenedMs:5000,playedAt:at(12).getTime()}],new Set(),'alice',at(13),new Map([['b','Malayalam acoustic favourites']]));expect(mix.tracks[0]?.videoId).toBe('b');expect(mix.title).toContain('Malayalam');});
 it('is safe with empty, duplicate and unavailable tracks and never mutates inputs',()=>{const a=track('a'),pool=[a,a,{...track('b'),unavailable:'missing' as const}];expect(buildDaymix(pool,[],new Set(),'x',at(6)).tracks).toEqual([a]);expect(pool).toHaveLength(3);expect(buildDaymix([],[],new Set(),'x',at(6)).tracks).toEqual([]);expect(dayPeriod(at(6)).stamp).not.toBe(dayPeriod(new Date(2026,11,27,6)).stamp);});
 it('changes membership across all five periods and reserves ten relevant new songs',()=>{
  const themes=[[6,'Uplifting morning'],[13,'Upbeat dance'],[17,'Golden hour mellow'],[21,'Chill night'],[2,'Midnight ambient']] as const;
  const local=Array.from({length:80},(_,i)=>track('local-'+i,'Artist '+i%8));
  const contexts=new Map<string,string>(),discovered:Track[]=[];
  themes.forEach(([,theme],i)=>{for(let j=0;j<14;j++){const t=track(i+'-new-'+j,'New '+j%4);discovered.push(t);contexts.set(t.videoId,theme);}});
  const bad={...track('bad'),title:'Party dance'};discovered.push(bad);contexts.set(bad.videoId,'Midnight ambient');
  const ids=new Set(discovered.map(t=>t.videoId));
  const sets=themes.map(([hour],i)=>{
   const mix=buildDaymix([...local,...discovered],[],new Set(),'alice',at(hour),contexts,ids);
   expect(mix.tracks).toHaveLength(30);expect(new Set(mix.tracks.map(t=>t.videoId)).size).toBe(30);
   const fresh=mix.tracks.filter(t=>ids.has(t.videoId));expect(fresh).toHaveLength(10);
   expect(fresh.every(t=>t.videoId.startsWith(i+'-new-'))).toBe(true);
   expect(mix.subtitle).toContain('10 new to you');return new Set(mix.tracks.map(t=>t.videoId));
  });
  sets.forEach((a,i)=>sets.slice(i+1).forEach(b=>expect([...a].filter(id=>b.has(id)).length).toBeLessThan(25)));
 });
 it('handles fresh-account discovery and never mixes unmatched discovery into another period',()=>{
  const only=track('new'),context=new Map([['new','Morning coffee']]),ids=new Set(['new']);
  expect(buildDaymix([only],[],new Set(),'x',at(6),context,ids).tracks).toEqual([only]);
  expect(buildDaymix([only],[],new Set(),'x',at(21),context,ids).tracks).toEqual([]);
  expect(new Set(['morning','noon','evening','night','midnight'].map(discoveryQuery)).size).toBe(5);
 });
 it('uses genuinely different known-song membership offline when moods are tagged',()=>{
  const contexts=new Map<string,string>(),pool:Track[]=[];
  for(const theme of ['morning','noon','evening','night','midnight'])for(let i=0;i<12;i++){const t=track(theme+'-'+i);pool.push(t);contexts.set(t.videoId,theme);}
  const morning=buildDaymix(pool,[],new Set(),'alice',at(6),contexts).tracks;
  const late=buildDaymix(pool,[],new Set(),'alice',at(2),contexts).tracks;
  expect(morning).toHaveLength(12);expect(late).toHaveLength(12);
  expect(morning.some(t=>late.some(o=>o.videoId===t.videoId))).toBe(false);
 });
});
