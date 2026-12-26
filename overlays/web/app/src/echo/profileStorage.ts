/** No credentials: only opaque account/channel identifiers own these local documents. */
const OWNER='echo:profile:active';
function readOwner(){try{return localStorage.getItem(OWNER)??'legacy';}catch{return 'legacy';}}
let owner=readOwner();
const before=new Set<()=>void>(),after=new Set<()=>void>();
export const profileOwner=()=>owner;
export const profileKey=(base:string)=>owner==='legacy'?base:`${base}:profile:${encodeURIComponent(owner)}`;
export function beforeProfileChange(fn:()=>void){before.add(fn);return()=>{before.delete(fn);};}
export function onProfileChange(fn:()=>void){after.add(fn);return()=>{after.delete(fn);};}
export function selectProfile(next:string){
 if(next===owner)return;
 for(const fn of before)fn();
 try{
  if(owner==='legacy'){
   // Claim the old install once; subsequent accounts start with their own documents.
   const keys=Object.keys(localStorage).filter(k=>['echo:personal-library:v1','echo:preferences:v1','echo:desktop:v6','echo:recent-searches','opentune:appearance'].includes(k)||k.startsWith('opentune:reco:')&&!k.includes(':profile:'));
   for(const key of keys){const target=`${key}:profile:${encodeURIComponent(next)}`;if(localStorage.getItem(target)==null)localStorage.setItem(target,localStorage.getItem(key)!);}
   if(keys.length)localStorage.setItem('echo:welcome:v2','seen');
  }
  localStorage.setItem(OWNER,next);
 }catch{/* Private or full storage still supports profiles for this session. */}
 owner=next;
 for(const fn of after)fn();
}
