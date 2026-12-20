import { useEffect, useState } from 'react';
import { AudioLines, Check, Link2, MonitorSmartphone, RefreshCw, ShieldCheck } from 'lucide-react';
import { useSearchParams } from 'react-router';
import { EchoAction, EchoGlass, EchoHeader } from '@/echo/design';
import { useYtAuth } from '@/extension/useYtAuth';
import { DeviceIcon, doing } from '@/connect/parts';
import { joinGroup, setAccountSync, setDeviceName, setEnabled, syncAccount, transferTo, useConnect } from '@/connect/connect';

function ConnectionSwitch({label,detail,checked,onChange}:{label:string;detail:string;checked:boolean;onChange:(on:boolean)=>void}) {
  return <label className="echo-device-setting"><span><strong>{label}</strong><small>{detail}</small></span><input className="echo-toggle" type="checkbox" role="switch" aria-label={label} checked={checked} onChange={e=>onChange(e.currentTarget.checked)}/></label>;
}
export default function ConnectSettingsPage() {
  const saved=useConnect(s=>s.saved),view=useConnect(s=>s.view),status=useConnect(s=>s.discoveryStatus);
  const auth=useYtAuth(),[params]=useSearchParams();
  const [name,setName]=useState(saved.name),[paste,setPaste]=useState(''),[error,setError]=useState('');
  const account=auth.state==='ready'&&auth.auth.signedIn?auth.auth.active:null;
  useEffect(()=>{setName(saved.name);},[saved.name]);
  useEffect(()=>{void syncAccount();},[]);
  useEffect(()=>{const join=params.get('join');if(join)joinGroup(join);},[params]);
  const here=!!view&&view.activeId===view.myId;
  return <section className="echo-page echo-device-page">
    <EchoHeader title="Your devices" back eyebrow="CONNECTED LISTENING"/>
    <p className="echo-subtitle">One account. Music everywhere.</p>
    <div className="echo-device-layout"><div className="echo-device-main">
      <EchoGlass className="echo-device-account"><span className="echo-device-account-icon"><MonitorSmartphone size={25}/></span><div><h2>{account?.name??'Bring your devices together'}</h2><p role="status">{status}</p><small>Use the same YouTube Music profile on each device. Different networks work too.</small>{view?.relays===0&&<p>Connecting to the device network…</p>}</div></EchoGlass>
      {!account&&<EchoAction to="/echo/accounts" title="Sign in to your account" detail="Use the profile from your phone or TV" icon={ShieldCheck}/>}
      <div className="echo-device-section"><div><h2>Play on</h2><p>Choose where your music plays.</p></div><button className="echo-button secondary" onClick={()=>{setEnabled(true);void syncAccount();}}><RefreshCw size={16}/>Refresh</button></div>
      <div className="echo-device-list" aria-label="Available playback devices">
        <EchoGlass className={`echo-device-card${here?' is-playing':''}`}><button disabled={!view} aria-pressed={here} className="echo-device-choice" onClick={()=>{if(view)transferTo(view.myId);}}><span className="echo-device-icon"><DeviceIcon form="web"/></span><span className="echo-device-copy"><strong>{saved.name}</strong><small>{here?'Playing here':'This computer'}</small></span>{here?<span className="echo-device-active"><AudioLines size={18}/><span>Playing</span></span>:<span className="echo-device-radio"/>}</button></EchoGlass>
        {view?.devices.map(device=>{const active=view.activeId===device.id;return <EchoGlass key={device.id} className={`echo-device-card${active?' is-playing':''}`}><button className="echo-device-choice" aria-pressed={active} onClick={()=>transferTo(device.id)}><span className="echo-device-icon"><DeviceIcon form={device.form}/></span><span className="echo-device-copy"><strong>{device.name||'Another device'}</strong><small>{doing(device)??'Ready to play'}</small></span>{active?<span className="echo-device-active"><AudioLines size={18}/><span>Playing</span></span>:<span className="echo-device-radio"/>}</button></EchoGlass>;})}
      </div>
      {!view?.devices.length&&<p className="echo-device-hint">Open ECHO on another signed-in device to see it here.</p>}
    </div><aside className="echo-device-preferences" aria-label="Connection preferences"><h2>Connections</h2><p>Keep your listening space in sync.</p><EchoGlass className="echo-device-options">
      <ConnectionSwitch label="Device connections" detail="Control playback across your devices." checked={saved.enabled} onChange={setEnabled}/>
      <ConnectionSwitch label="Automatic discovery" detail="Find devices using your account." checked={saved.accountSync===true} onChange={setAccountSync}/>
      <label className="echo-device-name"><span>Device name</span><input aria-label="Device name" value={name} maxLength={40} onChange={e=>setName(e.currentTarget.value)} onBlur={()=>setDeviceName(name)} onKeyDown={e=>{if(e.key==='Enter')e.currentTarget.blur();}}/></label>
    </EchoGlass><p className="echo-device-private"><ShieldCheck size={16}/><span>Your account connects your devices. Manual pairing is optional.</span></p></aside></div>
    <details className="echo-manual-connection"><summary><Link2 size={16}/>Connect with a link</summary><p>Use a device link for a manual connection.</p><div><input aria-label="Device link" value={paste} onChange={e=>setPaste(e.currentTarget.value)} placeholder="Paste a device link"/><button className="echo-button secondary" onClick={()=>{if(!joinGroup(paste))setError('That is not a device link.');else{setError('');setPaste('');}}}><Check size={16}/>Connect</button></div>{error&&<p className="echo-error" role="alert">{error}</p>}</details>
  </section>;
}
