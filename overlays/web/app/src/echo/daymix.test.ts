import {describe,it,expect} from 'vitest';
import {buildDaymix,dayPeriod} from './daymix';
import type {Track} from '@/data/music/types';
const at=(h:number)=>new Date(2026,11,26,h,0,0);
const track=(id:string,artist='Artist'):Track=>({videoId:id,title:`Song ${id}`,artists:[{name:artist,id:null}],thumbnail:null,durationSec:180,album:null,explicit:false,index:null,plays:null});
describe('Time-of-day mixes',()=>{
 it('switches at every local boundary, including midnight',()=>{for(const [hour,key] of [[0,'midnight'],[4,'midnight'],[5,'morning'],[10,'morning'],[11,'noon'],[15,'noon'],[16,'evening'],[19,'evening'],[20,'night'],[23,'night']] as const)expect(dayPeriod(at(hour)).key).toBe(key);expect(dayPeriod(at(23)).nextAt).toBe(new Date(2026,11,27,0).getTime());});
 it('keeps a stable daily selection with likes and artist diversity',()=>{const pool=Array.from({length:36},(_,i)=>track(String(i),i%2?'A':'B'));const mix=buildDaymix(pool,[],new Set(['34']),'alice',at(13));expect(mix).toEqual(buildDaymix(pool,[],new Set(['34']),'alice',at(13)));expect(mix.tracks[0]?.videoId).toBe('34');expect(mix.tracks).toHaveLength(30);expect(mix.tracks.slice(1).every((t,i)=>t.artists[0]?.name!==mix.tracks[i]?.artists[0]?.name)).toBe(true);});
 it('penalises early skips and uses real playlist context in the name',()=>{const pool=[track('a','A'),track('b','B')];const mix=buildDaymix(pool,[{videoId:'a',artist:'A',durationSec:180,listenedMs:5000,playedAt:at(12).getTime()}],new Set(),'alice',at(13),new Map([['b','Malayalam acoustic favourites']]));expect(mix.tracks[0]?.videoId).toBe('b');expect(mix.title).toContain('Malayalam');});
 it('is safe with empty, duplicate and unavailable tracks and never mutates inputs',()=>{const a=track('a'),pool=[a,a,{...track('b'),unavailable:'missing' as const}];expect(buildDaymix(pool,[],new Set(),'x',at(6)).tracks).toEqual([a]);expect(pool).toHaveLength(3);expect(buildDaymix([],[],new Set(),'x',at(6)).tracks).toEqual([]);expect(dayPeriod(at(6)).stamp).not.toBe(dayPeriod(new Date(2026,11,27,6)).stamp);});
});
