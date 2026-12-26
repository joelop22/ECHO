// @vitest-environment happy-dom
import {beforeEach,it,expect,vi} from 'vitest';
const song={videoId:'a',title:'A',artists:[{name:'Artist',id:null}],thumbnail:null,durationSec:180,album:null,explicit:false,index:null,plays:null};
beforeEach(()=>{localStorage.clear();vi.resetModules();});
it('migrates the existing library once and isolates accounts, settings and nicknames',async()=>{
 localStorage.setItem('echo:personal-library:v1',JSON.stringify({likes:[song],playlists:[]}));
 const {useEchoLibrary}=await import('./library'),{useEchoPreferences}=await import('./preferences'),{activateProfile,useEchoProfile}=await import('./profileRuntime');
 activateProfile('alice');expect(useEchoLibrary.getState().likes[0]?.videoId).toBe('a');useEchoProfile.getState().setNickname('Alice');useEchoPreferences.getState().update({intensity:30});
 activateProfile('bob');expect(useEchoLibrary.getState().likes).toEqual([]);expect(useEchoProfile.getState().nickname).toBe('');expect(useEchoPreferences.getState().intensity).toBe(85);useEchoProfile.getState().setNickname('Bob');
 activateProfile('alice');expect(useEchoLibrary.getState().likes[0]?.videoId).toBe('a');expect(useEchoProfile.getState().nickname).toBe('Alice');expect(useEchoPreferences.getState().intensity).toBe(30);expect(localStorage.getItem('echo:personal-library:v1')).toContain('Artist');
});
it('keeps listening history and pending saves in their own profile',async()=>{
 const {ListenLog}=await import('@/reco/listenLog'),{activateProfile}=await import('./profileRuntime');
 activateProfile('alice');ListenLog.add({videoId:'a',title:'A',artist:'Artist',durationSec:180,playedAt:Date.now(),listenedMs:60000});
 activateProfile('bob');expect(ListenLog.records()).toEqual([]);ListenLog.add({videoId:'b',artist:'B',durationSec:180,playedAt:Date.now(),listenedMs:60000});
 activateProfile('alice');expect(ListenLog.records().map(x=>x.videoId)).toEqual(['a']);
});
