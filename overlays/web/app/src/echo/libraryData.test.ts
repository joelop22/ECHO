import {describe,it,expect} from 'vitest';
import {libraryData,validTrack} from './libraryData';
const song={videoId:'yt-one',title:'One',artists:[{name:'A',id:null}],album:null,durationSec:200,explicit:false,thumbnail:null,index:null,plays:null};
describe('ECHO library upgrades and damaged backups',()=>{
 it('retains the 0.1 array format when migrating to playlists and local likes',()=>{expect(libraryData([{id:'p',name:'Night Drive',tracks:[song],createdAt:3}])).toMatchObject({playlists:[{id:'p',name:'Night Drive',tracks:[song]}],likes:[]});});
 it('drops invalid tracks and empty names without throwing on the remaining library',()=>{const d=libraryData({playlists:[null,{id:'bad',name:' ',tracks:[]},{id:'ok',name:' Good ',tracks:[null,{},song,{videoId:5,title:'Bad',artists:[]}]}],likes:[song,song,{}]});expect(d.playlists).toHaveLength(1);expect(d.playlists[0]?.name).toBe('Good');expect(d.playlists[0]?.tracks).toEqual([song]);expect(d.likes).toEqual([song]);});
 it('keeps the newest restored playlist once when the same id already exists',()=>{expect(libraryData([{id:'p',name:'Restored',tracks:[song]},{id:'p',name:'Previous',tracks:[]}]).playlists.map(x=>x.name)).toEqual(['Restored']);});
 it('normalizes invalid duration and malformed credits before they reach music rows',()=>{expect(validTrack({...song,durationSec:Infinity,artists:[null,{name:'A'}],album:{wrong:true}})).toMatchObject({durationSec:null,artists:[{name:'A',id:null}],album:null});});
 it('handles blocked or corrupt storage content as an empty library',()=>{for(const input of [null,undefined,5,'broken',{playlists:'bad'}])expect(libraryData(input)).toEqual({playlists:[],likes:[]});});
});
