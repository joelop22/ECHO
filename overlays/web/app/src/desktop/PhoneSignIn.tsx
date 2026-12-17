import type { PhoneSignInState } from '@opentune/shared/bridge';
import { useEffect, useMemo, useState } from 'react';
import { renderSVG } from 'uqr';
import { create } from 'zustand';
import { Check, RefreshCw, ShieldCheck, Smartphone } from 'lucide-react';
import { useExtension } from '@/extension/useExtension';
import { EchoDialog } from '@/echo/design';
const useDialog = create<{ open: boolean }>(() => ({ open: false }));
export function openPhoneSignIn() { useDialog.setState({ open: true }); }
export function PhoneSignInDialog() { return useDialog(s=>s.open) ? <Dialog/> : null; }
const failures: Record<Extract<PhoneSignInState,{step:'failed'}>['reason'],string> = {
  expired: 'This code expired. Make a new code and scan it while both apps are open.',
  'bad-session': 'YouTube Music did not accept the account session. Sign in to YouTube Music again in ECHO on the phone, then scan a new code.',
  'wrong-code': 'That was an older code. Scan a new code from this window.',
  'too-many-tries': 'Make a new code and try again.',
  'no-network': 'Check this computer’s internet connection, then make a new code. The devices do not need the same network.',
  stopped: 'Sign-in was cancelled. Make a new code to start again.',
  internal: 'Could not complete sign-in. Check the internet connection on both devices and try a new code.',
};
function Dialog() {
  const extension=useExtension();
  const bridge=extension.state==='present'&&extension.extension.info.capabilities.includes('desktop.phone')?extension.extension.bridge:null;
  const [state,setState]=useState<PhoneSignInState|null>(null),[attempt,setAttempt]=useState(0),[started,setStarted]=useState(Date.now()),[clock,setClock]=useState(Date.now());
  const close=()=>useDialog.setState({open:false});
  useEffect(()=>{
    if(!bridge)return;
    let live=true; const stop=bridge.subscribe(event=>{if(live&&event.event==='desktop.phoneSignIn'){setState(event.data);if(event.data.step==='code')setStarted(Date.now());}});
    setState(null);setStarted(Date.now());
    bridge.call('desktop.phoneSignIn',{}).then(first=>{if(live)setState(now=>now??first);},()=>{if(live)setState({step:'failed',reason:'internal'});});
    return()=>{live=false;stop();void bridge.call('desktop.cancelPhoneSignIn',{}).catch(()=>undefined);};
  },[bridge,attempt]);
  useEffect(()=>{const timer=setInterval(()=>setClock(Date.now()),1000);return()=>clearInterval(timer);},[]);
  useEffect(()=>{if(state?.step!=='done')return;const timer=setTimeout(close,2000);return()=>clearTimeout(timer);},[state]);
  const link=state?.step==='code'?state.link:null;
  const qr=useMemo(()=>link?renderSVG(link,{ecc:'M',border:2,pixelSize:5,blackColor:'#000',whiteColor:'#fff'}):null,[link]);
  const seconds=state?.step==='code'?Math.max(0,Math.min(Math.ceil(state.expiresInMs/1000),Math.ceil((state.expiresInMs-(clock-started))/1000))):0;
  return <EchoDialog title="Sign in to YouTube Music" onClose={close}>
    <p>Use your signed-in ECHO phone to connect this PC. Wi-Fi, Ethernet or mobile data—different networks work.</p>
    <div className="echo-auth-qr" aria-live="polite">{qr?<div role="img" aria-label="Encrypted ECHO sign-in QR code" dangerouslySetInnerHTML={{__html:qr}}/>:state?.step==='done'?<Check size={60}/>:<Smartphone size={48}/>}</div>
    <div className="echo-auth-status" role="status">{!bridge?'The desktop connection is not ready. Close this window and try again.':state?.step==='done'?'Signed in. Your YouTube Music account is connected.':state?.step==='failed'?failures[state.reason]:state?.step==='code'?`Code expires in ${seconds}s`:'Preparing a secure code…'}</div>
    <ol className="echo-auth-steps"><li>Update both apps to ECHO 0.4.1. Sign in to YouTube Music on Android.</li><li>Open Profile → Your devices → Sign in a computer.</li><li>Scan this code, check the account, and approve on your phone.</li></ol>
    <p className="echo-auth-privacy"><ShieldCheck size={18}/>Your account session is encrypted for this computer. Relay servers cannot read it. Only approve a code you opened yourself.</p>
    <div className="echo-auth-actions">{state?.step!=='done'&&<button className="echo-button secondary" onClick={()=>setAttempt(n=>n+1)}><RefreshCw size={16}/>New code</button>}<button className="echo-button" onClick={close}>{state?.step==='done'?'Done':'Cancel'}</button></div>
  </EchoDialog>;
}
