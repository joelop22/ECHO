import { useDesktopUpdate, useDesktopUpdateAction, updateText } from '@/desktop/updates';
import { isDesktop } from '@/desktop/desktop';
import { EchoGlass } from '@/echo/design';
export function EchoUpdateSettings(){
 const state=useDesktopUpdate(),action=useDesktopUpdateAction();
 if(!isDesktop)return null;
 const toggle=(name:string,checked:boolean,change:()=>void)=><label className="echo-setting"><span>{name}</span><input aria-label={name} type="checkbox" className="echo-toggle" checked={checked} disabled={!state||action.isPending} onChange={change}/></label>;
 return <EchoGlass className="echo-update-settings" ><h2>App updates</h2><p role="status">{updateText(state)}</p>{state?.note&&<p>{state.note}</p>}
 {toggle('Automatic update checks',state?.auto??true,()=>action.mutate({method:'desktop.setAutoUpdate',enabled:!state?.auto}))}
 {toggle('Download updates automatically',state?.downloadAuto??true,()=>action.mutate({method:'desktop.updateOptions',downloadAuto:!(state?.downloadAuto??true)}))}
 {toggle('Unmetered networks only',state?.wifiOnly??true,()=>action.mutate({method:'desktop.updateOptions',wifiOnly:!(state?.wifiOnly??true)}))}
 {toggle('Install when ECHO closes',state?.installOnQuit??true,()=>action.mutate({method:'desktop.updateOptions',installOnQuit:!(state?.installOnQuit??true)}))}
 <div className="echo-toolbar"><button className="echo-button secondary" disabled={!state||action.isPending||state.step==='downloading'} onClick={()=>action.mutate({method:'desktop.checkUpdate'})}>Check for updates</button>
 {state?.step==='available'&&state.installable&&<button className="echo-button" disabled={action.isPending} onClick={()=>action.mutate({method:'desktop.downloadUpdate'})}>Download update</button>}
 {state?.step==='ready'&&<button className="echo-button" disabled={action.isPending} onClick={()=>action.mutate({method:'desktop.installUpdate'})}>Restart and update</button>}</div>
 {action.error&&<p role="alert">{action.error.message}</p>}<p className="echo-footnote">Updates come from ECHO releases and keep your library and settings. Music keeps playing while updates download.</p></EchoGlass>;
}
