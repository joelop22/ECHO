import { useCallback, useEffect, useId, useRef, type ReactNode } from 'react';
import { Link, useNavigate } from 'react-router';
import { ArrowLeft, ChevronRight, Heart, Music2, UserRound, X, type LucideIcon } from 'lucide-react';
import { useLiquidGlass } from '@/lib/liquidGlass';
import { useAppearance } from '@/state/appearance';
import { useEchoPreferences } from './preferences';
import { useYtAuth } from '@/extension/useYtAuth';
import {useEchoProfile} from './profileRuntime';
import { useLikeStatus, useSetLiked, useSignedIn } from '@/data/music/queries';
import type { Track } from '@/data/music/types';
import { useEchoLibrary } from './library';
import { toast } from '@/components/Toast';

export function useEchoGlass<T extends HTMLElement>() { const amount=useEchoPreferences(s=>s.intensity);return useLiquidGlass<T>(26,Math.round(28*amount/100)); }

export function EchoGlass({children,className=''}:{children:ReactNode;className?:string}) {
  const ref=useEchoGlass<HTMLDivElement>();
  return <div ref={ref} className={`echo-glass ${className}`}>{children}</div>;
}
export function useEchoName(){
  const state=useYtAuth(),nickname=useEchoProfile(s=>s.nickname);
  if(nickname)return nickname;
  return state.state==='ready'?state.auth.active?.name??'Your ECHO':state.state==='checking'||state.state==='error'?state.lastKnown?.name??'Your ECHO':'Your ECHO';
}
export function EchoHeader({title,back=false,children,eyebrow}:{title:string;back?:boolean;children?:ReactNode;eyebrow?:string}){
  const navigate=useNavigate();
  return <header className="echo-header">{back&&<button className="echo-icon" aria-label="Go back" onClick={()=>{if(window.history.state?.idx>0)navigate(-1);else navigate('/home');}}><ArrowLeft size={22}/></button>}
    {eyebrow&&<span className="echo-eyebrow">{eyebrow}</span>}<div className="echo-header-line"><h1>{title}</h1>{children}</div></header>;
}
export function EchoAction({to,title,icon:Icon,detail}:{to:string;title:string;icon:LucideIcon;detail?:string}){
  const ref=useEchoGlass<HTMLAnchorElement>();
  return <Link ref={ref} to={to} className="echo-action echo-glass"><Icon size={22}/><span>{title}{detail&&<small>{detail}</small>}</span><ChevronRight size={17}/></Link>;
}
export function EchoArtwork({src,alt='',className=''}:{src:string|null|undefined;alt?:string;className?:string}){
  return src?<img className={`echo-art ${className}`} src={src} alt={alt} loading="lazy" onLoad={e=>{e.currentTarget.style.visibility='visible';}} onError={e=>{e.currentTarget.style.visibility='hidden';}}/>:<div className={`echo-art echo-art-empty ${className}`} role="img" aria-label={alt||'No cover artwork'}><Music2 size={30}/></div>;
}
export function EchoProfileLink(){const name=useEchoName(),state=useYtAuth(),photo=state.state==='ready'?state.auth.active?.avatarUrl:state.state==='checking'||state.state==='error'?state.lastKnown?.avatarUrl:null;return <Link to="/profile" className="echo-profile-button echo-glass" aria-label="Open profile">{photo?<EchoArtwork src={photo}/>:name==='Your ECHO'?<UserRound size={20}/>:name.slice(0,1).toUpperCase()}</Link>;}

export function EchoHeart({track}:{track:Track|null}){
  const signed=useSignedIn(),status=useLikeStatus(track?.videoId??null),change=useSetLiked(),local=useEchoLibrary(s=>s.likes);
  if(!track)return null;const liked=signed?status.data==='LIKE':local.some(t=>t.videoId===track.videoId);
  return <button className="echo-icon" aria-label={liked?'Unlike song':'Like song'} aria-pressed={liked} onClick={()=>{if(signed)change.mutate({videoId:track.videoId,liked:!liked});else try{useEchoLibrary.getState().setLiked(track,!liked);}catch{toast('Could not save your like. Check available storage.');}}}><Heart size={24} fill={liked?'currentColor':'none'}/></button>;
}
export function EchoDialog({title,onClose,children}:{title:string;onClose:()=>void;children:ReactNode}){
  const ref=useRef<HTMLDialogElement>(null),id=useId();
  useEffect(()=>{const node=ref.current;if(node&&!node.open)node.showModal();return()=>node?.close();},[]);
  return <dialog ref={ref} className="echo-dialog echo-glass" aria-labelledby={id} onCancel={e=>{e.preventDefault();onClose();}}><button className="echo-dialog-close echo-icon" aria-label="Close dialog" onClick={onClose}><X size={22}/></button><h2 id={id}>{title}</h2>{children}</dialog>;
}

/** One pointer listener for the shell; native buttons keep their own click and focus handling. */
export function EchoLiquidFeel(){
  const motion=useAppearance(s=>s.motion),enabled=useAppearance(s=>s.liquidGlass),glass=useEchoPreferences(s=>s.glass);
  useEffect(()=>{document.documentElement.dataset.echoGlass=glass;},[glass]);
  const active=useRef(new Map<number,{node:HTMLElement;animation:Animation;sx:number;sy:number}>());
  const clear=useCallback(()=>{for(const p of active.current.values()){p.animation.cancel();p.node.style.removeProperty('--echo-press');}active.current.clear();},[]);
  useEffect(()=>{
    if(!enabled||!motion||matchMedia('(prefers-reduced-motion: reduce)').matches){clear();return;}
    const light=(node:HTMLElement,e:PointerEvent)=>{const b=node.getBoundingClientRect();node.style.setProperty('--echo-touch-x',`${(e.clientX-b.left)/b.width*100}%`);node.style.setProperty('--echo-touch-y',`${(e.clientY-b.top)/b.height*100}%`);};
    const down=(e:PointerEvent)=>{const node=(e.target as Element)?.closest<HTMLElement>('.echo-glass,.echo-button.secondary,[data-liquid]');if(!node||!node.offsetWidth)return;light(node,e);node.style.setProperty('--echo-press','1');const b=node.getBoundingClientRect(),sx=1+Math.min(.05,8/b.width),sy=1+Math.min(.05,5/b.height);node.style.transformOrigin=`${100-(e.clientX-b.left)/b.width*100}% ${100-(e.clientY-b.top)/b.height*100}%`;const animation=node.animate([{scale:'1'},{scale:`${sx} ${sy}`}],{duration:180,easing:'cubic-bezier(.18,.9,.3,1)',fill:'forwards'});active.current.set(e.pointerId,{node,animation,sx,sy});};
    const move=(e:PointerEvent)=>{const p=active.current.get(e.pointerId);if(p)light(p.node,e);};
    const up=(e:PointerEvent)=>{const p=active.current.get(e.pointerId);if(!p)return;active.current.delete(e.pointerId);p.animation.cancel();p.node.style.setProperty('--echo-press','0');if(p.node.isConnected)p.node.animate([{scale:`${p.sx} ${p.sy}`},{scale:'.989 .985',offset:.42},{scale:'1.005 1.008',offset:.72},{scale:'1'}],{duration:480,easing:'ease-out'});};
    document.addEventListener('pointerdown',down,{passive:true});document.addEventListener('pointermove',move,{passive:true});window.addEventListener('pointerup',up,{passive:true});window.addEventListener('pointercancel',up,{passive:true});
    return()=>{clear();document.removeEventListener('pointerdown',down);document.removeEventListener('pointermove',move);window.removeEventListener('pointerup',up);window.removeEventListener('pointercancel',up);};
  },[motion,enabled,clear]);
  return null;
}
