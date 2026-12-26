import { useEffect, useState } from 'react';
import { useYtAuth } from '@/extension/useYtAuth';
import { useEchoProfile, activateProfile } from './profileRuntime';
import { EchoDialog } from './design';
import { openPhoneSignIn } from '@/desktop/PhoneSignIn';
import { isDesktop } from '@/desktop/desktop';
import { Link } from 'react-router';
function seen(){try{return localStorage.getItem('echo:welcome:v2')==='seen';}catch{return false;}}
export function EchoWelcome(){
 const auth=useYtAuth(),profile=useEchoProfile();
 const [done,setDone]=useState(seen),[name,setName]=useState(profile.nickname);
 const finish=()=>{try{localStorage.setItem('echo:welcome:v2','seen');}catch{/* Session only. */}setDone(true);};
 useEffect(()=>{if(auth.state==='ready'&&auth.auth.signedIn)finish();},[auth.state,auth.state==='ready'&&auth.auth.signedIn]);
 if(done||seen()||auth.state==='checking'||auth.state==='error')return null;
 return <EchoDialog title="Your sound. Your space." onClose={()=>{activateProfile('anonymous');finish();}}><p>Welcome to ECHO. Sign in to bring your YouTube Music library here, or start with a local profile.</p><label className="echo-field">Your name (optional)<input aria-label="Your name" value={name} maxLength={40} onChange={e=>setName(e.target.value)}/></label><div className="echo-actions">{isDesktop?<button className="echo-button" onClick={()=>{activateProfile('anonymous');useEchoProfile.getState().setNickname(name);finish();openPhoneSignIn();}}>Sign in with your phone</button>:<Link className="echo-button" to="/settings#accounts" onClick={finish}>Sign in</Link>}<button className="echo-button secondary" onClick={()=>{activateProfile('anonymous');useEchoProfile.getState().setNickname(name);finish();}}>Continue without an account</button></div></EchoDialog>;
}
