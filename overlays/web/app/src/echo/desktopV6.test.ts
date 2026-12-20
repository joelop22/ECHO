// @vitest-environment happy-dom
import {beforeEach,describe,it,expect} from 'vitest';
import {choosePlaylist,desktopFeatures,mergeRecent,readRecent,saveRecent,useDesktopFeatures} from './desktopV6';
import type {MusicItem} from '@/data/music/types';
const playlist=(id:string,title:string,kind:MusicItem['kind']='playlist'):MusicItem=>({kind,id,title,subtitle:'',artists:[],album:null,thumbnail:null,wide:false,durationSec:null,explicit:false});
beforeEach(()=>localStorage.clear());
describe('Desktop 0.6 behaviour',()=>{
 it('prefers a Spotify daily mix when it arrives after YouTube playlists',()=>{const yt=playlist('yt','Night Drive');const daily=playlist('sp','Daily Mix 2','spotify-playlist');expect(choosePlaylist([yt,daily],'playlist:yt',.2)).toEqual(daily);});
 it('chooses from either service when no daily mix exists and keeps a valid choice',()=>{const items=[playlist('a','Quiet Hours'),playlist('b','Evening','spotify-playlist')];expect(choosePlaylist(items,null,0)).toEqual(items[0]);expect(choosePlaylist(items,null,.99)).toEqual(items[1]);expect(choosePlaylist(items,'spotify-playlist:b',0)).toEqual(items[1]);expect(choosePlaylist([],null,0)).toBeUndefined();});
 it('replaces removed choices and ignores songs in the hero',()=>{const p=playlist('p','Focus');expect(choosePlaylist([playlist('s','Song','song'),p],'playlist:removed',0)).toEqual(p);});
 it('clears saved searches and restores without discarding newer searches',()=>{saveRecent(['Northline','Afterglow']);const before=readRecent();saveRecent([]);expect(readRecent()).toEqual([]);saveRecent(['northline','New song']);saveRecent(mergeRecent(readRecent(),before));expect(readRecent()).toEqual(['northline','New song','Afterglow']);});
 it('migrates absent preferences and clamps malformed night brightness',()=>{expect(desktopFeatures(null)).toEqual({nightMode:'Lyrics',nightBrightness:25,lyricBlur:true});expect(desktopFeatures({nightMode:'old',nightBrightness:Infinity}).nightMode).toBe('Lyrics');expect(desktopFeatures({nightBrightness:0}).nightBrightness).toBe(5);expect(desktopFeatures({nightBrightness:999}).nightBrightness).toBe(100);});
 it('persists Night selection, brightness and lyric blur',()=>{useDesktopFeatures.getState().update({nightMode:'Black screen',nightBrightness:40,lyricBlur:false});expect(desktopFeatures(JSON.parse(localStorage.getItem('echo:desktop:v6')!))).toEqual({nightMode:'Black screen',nightBrightness:40,lyricBlur:false});});
});
