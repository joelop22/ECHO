import { beforeEach, describe, expect, it, vi } from 'vitest';
const io=vi.hoisted(()=>({id:'A',execute:vi.fn(),create:vi.fn(async()=> 'created')}));
vi.mock('@/extension/useYtAuth',()=>({ytAuthSnapshot:()=>({signedIn:!!io.id,active:io.id?{id:io.id}:null}),identityOf:(s:{active:{id:string}})=>s.active.id}));
vi.mock('@/playback/youtube/innertube',()=>({getSignedInnertube:async()=>({actions:{execute:io.execute}})}));
vi.mock('@/data/music/api',()=>({createPlaylist:io.create}));
import {pick,readSecret,write} from './accountSync';
import {ConnectGroup} from './group';
const item=(title:string,id:string)=>({musicTwoRowItemRenderer:{title:{runs:[{text:title,navigationEndpoint:{browseEndpoint:{browseId:id}}}]}}});
const page=(...items:unknown[])=>({contents:items});

describe('account record discovery',()=>{
 beforeEach(()=>{io.id='A';io.execute.mockReset();io.create.mockClear();});
 it('uses the same canonical record regardless of library order or title generation',()=>{
   const a=item('ECHO Connect','VLPL_A'),b=item('OpenTune Connect','PL_B');
   expect(pick(page(b,a))).toBe('VLPL_A');expect(pick(page(a,b))).toBe('VLPL_A');
 });
 it('finds account records beyond the first library page',async()=>{
   const group='A'.repeat(43);
   io.execute.mockResolvedValueOnce({data:page(item('My music','PL1'),{continuationCommand:{token:'page2'}})})
     .mockResolvedValueOnce({data:page(item('ECHO Connect','PL_A'))})
     .mockResolvedValueOnce({data:{description:`opentune-connect:v1:${group}`}});
   expect(await readSecret()).toBe(group);
   expect(io.execute).toHaveBeenNthCalledWith(2,'/browse',{continuation:'page2',client:'YTMUSIC'});
 });
 it('does not overwrite a record another device created during discovery',async()=>{
   io.execute.mockResolvedValueOnce({data:page(item('ECHO Connect','PL_A'))})
     .mockResolvedValueOnce({data:{description:`opentune-connect:v1:${'A'.repeat(43)}`}});
   await write(await ConnectGroup.generate(),false);
   expect(io.create).not.toHaveBeenCalled();expect(io.execute).toHaveBeenCalledTimes(2);
 });
 it('refuses writes or adoption if the signed-in account changes during a read',async()=>{
   io.execute.mockImplementationOnce(async()=>{io.id='B';return {data:page(item('ECHO Connect','PL_A'))};});
   await expect(readSecret()).rejects.toThrow('account changed');
   expect(io.execute).toHaveBeenCalledTimes(1);expect(io.create).not.toHaveBeenCalled();
 });
 it('never creates an account record when signed out',async()=>{
   io.id='';await expect(write(await ConnectGroup.generate(),false)).rejects.toThrow('Sign in');expect(io.create).not.toHaveBeenCalled();
 });
});
