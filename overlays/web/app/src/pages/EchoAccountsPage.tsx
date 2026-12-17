import { MonitorSmartphone, ShieldCheck, UserRound } from 'lucide-react';
import { EchoHeader, EchoGlass, EchoAction } from '@/echo/design';
import { useYtAuth, useDesktopSignOut, useRefreshYtAuth } from '@/extension/useYtAuth';
import { openPhoneSignIn } from '@/desktop/PhoneSignIn';
export default function EchoAccountsPage(){
 const state=useYtAuth(),signOut=useDesktopSignOut(),refresh=useRefreshYtAuth();
 const account=state.state==='ready'?state.auth.active:null;
 return <section className="echo-page echo-accounts-page"><EchoHeader title="Account & connections" back/><p className="echo-subtitle">Your music, across your devices.</p><EchoGlass className="echo-account-card"><div className="echo-profile-orb echo-glass">{account?.name?.slice(0,1).toUpperCase()??<UserRound size={30}/>}</div><div><h2>{account?.name??'YouTube Music'}</h2><p>{account?'Connected to YouTube Music':'Connect your library and playlists.'}</p></div></EchoGlass><div className="echo-account-buttons"><button className="echo-button" onClick={openPhoneSignIn}>{account?'Use another account':'Sign in to YouTube Music'}</button><button className="echo-button secondary" onClick={()=>refresh.mutate()} disabled={refresh.isPending}>Refresh account</button>{account&&<button className="echo-button secondary" disabled={signOut.isPending} onClick={()=>signOut.mutate()}>Sign out on this PC</button>}</div>{(refresh.error||signOut.error)&&<p className="echo-error">{(refresh.error??signOut.error)?.message}</p>}<EchoAction to="/settings/devices" title="Your devices" detail="Choose where the music plays" icon={MonitorSmartphone}/><p className="echo-auth-privacy"><ShieldCheck size={18}/>Phone sign-in works over encrypted internet relays. Your phone and computer can use different networks.</p></section>;
}
