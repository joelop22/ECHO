import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AccountDeviceDiscovery } from './accountDiscovery';

describe('automatic account device discovery', () => {
  let devices: AccountDeviceDiscovery[];
  beforeEach(() => { vi.useFakeTimers(); devices=[]; });
  afterEach(() => { devices.forEach(d=>d.stop());vi.useRealTimers(); });
  function make(read: () => Promise<string|null>, write=vi.fn(async (_g:string,_replace:boolean)=>{})) {
    const adopt=vi.fn(),status=vi.fn();
    const d=new AccountDeviceDiscovery({current:()=> 'manual-group',fresh:async()=> 'fresh-account-group',read,write,adopt,status,pollMs:60_000,retryMs:100});
    devices.push(d);return {d,adopt,status,write};
  }
  it('waits for late sign-in, then retries failed reads without creating a new group', async()=>{
    const read=vi.fn().mockRejectedValueOnce(new Error('offline')).mockResolvedValue('shared-group');
    const {d,adopt,write}=make(read);
    d.start(null);await d.refresh();expect(read).not.toHaveBeenCalled();
    d.start('account-A');await vi.advanceTimersByTimeAsync(0);expect(adopt).not.toHaveBeenCalled();expect(write).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(100);expect(adopt).toHaveBeenCalledWith('shared-group','account-A');
  });
  it('reads the winner back after a racing first login and never uploads an old manual group', async()=>{
    const read=vi.fn().mockResolvedValueOnce(null).mockResolvedValue('other-device-won');
    const {d,adopt,write}=make(read);
    d.start('account-A');await vi.advanceTimersByTimeAsync(0);
    expect(write).toHaveBeenCalledWith('fresh-account-group',false,'account-A');
    expect(adopt).toHaveBeenCalledWith('other-device-won','account-A');
  });
  it('rejects stale account responses after a switch and cancels retries after sign-out', async()=>{
    let release!:(v:string)=>void;
    const old=new Promise<string>(r=>{release=r;});
    const read=vi.fn().mockReturnValueOnce(old).mockResolvedValue('group-B');
    const {d,adopt}=make(read);
    d.start('A');await vi.advanceTimersByTimeAsync(0);
    d.start('B');release('group-A');await vi.advanceTimersByTimeAsync(0);
    expect(adopt).not.toHaveBeenCalledWith('group-A','A');expect(adopt).toHaveBeenCalledWith('group-B','B');
    d.start(null);const calls=read.mock.calls.length;await vi.advanceTimersByTimeAsync(120_000);expect(read).toHaveBeenCalledTimes(calls);
  });
  it('reconciles a group changed on another device and serializes repeated refreshes', async()=>{
    let group='first',running=0,peak=0;
    const read=vi.fn(async()=>{running++;peak=Math.max(peak,running);await Promise.resolve();running--;return group;});
    const {d,adopt}=make(read);
    d.start('A');await vi.advanceTimersByTimeAsync(0);group='new';
    await Promise.all(Array.from({length:10},()=>d.refresh()));
    expect(peak).toBe(1);expect(adopt).toHaveBeenLastCalledWith('new','A');
  });
  it('keeps retrying when a newly created account record is not visible yet', async()=>{
    const read=vi.fn().mockResolvedValueOnce(null).mockResolvedValueOnce(null).mockResolvedValue('eventually-visible');
    const {d,adopt,status}=make(read);
    d.start('A');await vi.advanceTimersByTimeAsync(0);expect(adopt).not.toHaveBeenCalled();
    expect(status).toHaveBeenLastCalledWith(expect.stringContaining('Retrying'));
    await vi.advanceTimersByTimeAsync(100);expect(adopt).toHaveBeenCalledWith('eventually-visible','A');
  });
});
