import { useEffect, useState } from 'react';
import { AudioLines, RefreshCw, MonitorSmartphone } from 'lucide-react';
import { useSearchParams } from 'react-router';
import { EchoAction, EchoGlass, EchoHeader } from '@/echo/design';
import { useYtAuth } from '@/extension/useYtAuth';
import { DeviceIcon, doing } from '@/connect/parts';
import { joinGroup, setAccountSync, setDeviceName, setEnabled, syncAccount, transferTo, useConnect } from '@/connect/connect';
import { Toggle } from './IntegrationSettings';

export default function ConnectSettingsPage() {
  const saved = useConnect(s => s.saved), view = useConnect(s => s.view), status = useConnect(s => s.discoveryStatus);
  const auth = useYtAuth(), [params] = useSearchParams();
  const [name, setName] = useState(saved.name), [paste, setPaste] = useState(''), [error, setError] = useState('');
  const account = auth.state === 'ready' && auth.auth.signedIn ? auth.auth.active : null;
  useEffect(() => { void syncAccount(); }, []);
  useEffect(() => { const join = params.get('join'); if (join) joinGroup(join); }, [params]);
  return <section className="echo-page"><EchoHeader title="Your devices" back/>
    <p className="echo-subtitle">Your account. All your devices.</p>
    <EchoGlass className="echo-account-card"><div>
      <h2>{account?.name ?? 'Sign in to YouTube Music'}</h2><p role="status">{status}</p>{view?.relays === 0 && <p>Connecting to the device network…</p>}
      <p>Use the same YouTube Music profile on phone, TV and PC. Open ECHO on each device; no pairing is needed.</p>
    </div></EchoGlass>
    {!account && <EchoAction to="/echo/accounts" title="Sign in" detail="Use the account you use on your phone or TV" icon={MonitorSmartphone}/>}
    <div className="echo-account-buttons"><button className="echo-button" onClick={() => { setEnabled(true); void syncAccount(); }}><RefreshCw size={18}/>Refresh devices</button></div>
    <div className="echo-actions" aria-label="Available playback devices">
      <EchoGlass><button className="echo-action" onClick={() => { if (view) transferTo(view.myId); }}>
        <DeviceIcon form="web"/><span>{saved.name}<small>This computer</small></span>{view?.activeId === view?.myId && view && <AudioLines size={18}/>}</button></EchoGlass>
      {view?.devices.map(d => <EchoGlass key={d.id}><button className="echo-action" onClick={() => transferTo(d.id)}>
        <DeviceIcon form={d.form}/><span>{d.name || 'Another device'}<small>{doing(d) ?? 'Ready to play'}</small></span>{view.activeId === d.id && <AudioLines size={18}/>}</button></EchoGlass>)}
    </div>
    {!view?.devices.length && <p className="echo-subtitle">Open ECHO on another signed-in device. Different Wi-Fi and mobile networks are supported while both devices are online.</p>}
    <EchoGlass><Toggle label="Device connections" checked={saved.enabled} onChange={setEnabled}/>
      <Toggle label="Automatic account discovery" checked={saved.accountSync === true} onChange={setAccountSync}/>
      <label className="echo-action"><DeviceIcon form="web"/><span>Device name</span><input aria-label="Device name" value={name} maxLength={40} onChange={e => setName(e.currentTarget.value)} onBlur={() => setDeviceName(name)} style={{maxWidth:240}}/></label>
    </EchoGlass>
    <details style={{marginTop:24}}><summary>Optional manual connection</summary><p>Use a device link only if you want to connect devices manually.</p>
      <input aria-label="Device link" value={paste} onChange={e => setPaste(e.currentTarget.value)} placeholder="Paste a device link"/>
      <button className="echo-button secondary" onClick={() => { if (!joinGroup(paste)) setError('That is not a device link.'); else { setError(''); setPaste(''); } }}>Connect link</button>
      {error && <p role="alert">{error}</p>}
    </details>
  </section>;
}
