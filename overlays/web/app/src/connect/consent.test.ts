// @vitest-environment happy-dom
import {afterEach,describe,expect,it,vi} from 'vitest';
const f=vi.hoisted(()=>({auth:{signedIn:false,active:null as {id:string}|null},notify:null as (()=>void)|null,read:vi.fn(async()=> 'A'.repeat(43)),write:vi.fn(),start:vi.fn()}));
vi.mock('./accountSync',()=>({readSecret:f.read,write:f.write}));
vi.mock('@/extension/useYtAuth',()=>({ytAuthSnapshot:()=>f.auth,identityOf:(a:typeof f.auth)=>a.active?.id??'anonymous'}));
vi.mock('@/lib/queryClient',()=>({queryClient:{getQueryCache:()=>({subscribe:(fn:()=>void)=>{f.notify=fn;return ()=>{};}})}}));
vi.mock('@/state/player',()=>({getAudio:()=>null,loadingTrack:()=>null,partyPlayer:{},refreshMediaSession:()=>{},setConnectHooks:()=>{},usePlayer:{getState:()=>({queue:[],index:0,status:'idle'}),subscribe:()=>()=>{}}}));
vi.mock('./session',()=>({ConnectSession:class {start=f.start;stop(){}},controllingOf:()=>null,meant:()=>false,positionAt:()=>0}));
vi.mock('@/together/room',()=>({toRoomTrack:()=>null}));
vi.mock('@/shell/quality',()=>({qualityLabel:()=>({text:'High'})}));
vi.mock('./playsSync',()=>({PlaysSync:class {start(){}stop(){}}}));
const {initConnect,setAccountSync,setEnabled,syncAccount,useConnect}=await import('./connect');
afterEach(()=>{setAccountSync(false);setEnabled(false);});
describe('same-account discovery after the shell opens',()=>{
 it('is enabled by default, notices a delayed sign-in, and disconnects on account switch or sign-out',async()=>{
   expect(useConnect.getState().saved.accountSync).toBe(true);
   initConnect();await syncAccount();expect(f.read).not.toHaveBeenCalled();
   f.auth={signedIn:true,active:{id:'A'}};f.notify?.();
   await vi.waitFor(()=>expect(useConnect.getState().saved.accountOwner).toBe('A'));
   expect(f.read).toHaveBeenCalled();expect(f.write).not.toHaveBeenCalled();
   f.auth={signedIn:true,active:{id:'B'}};f.read.mockResolvedValue('B'.repeat(43));f.notify?.();
   expect(useConnect.getState().saved.secret).toBeNull();
   await vi.waitFor(()=>expect(useConnect.getState().saved.accountOwner).toBe('B'));
   expect(useConnect.getState().saved.former).toEqual([]);
   f.auth={signedIn:false,active:null};f.notify?.();
   expect(useConnect.getState().saved.accountOwner).toBeNull();expect(useConnect.getState().saved.secret).toBeNull();
 });
});
