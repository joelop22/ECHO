import { Home, Search, Library, Users } from 'lucide-react';
import { useLayoutEffect, useRef } from 'react';
import { Link, useLocation } from 'react-router';
import { useEchoGlass, EchoProfileLink } from '@/echo/design';
import { useAppearance } from '@/state/appearance';
const tabs = [[Home,'/home','Home'],[Search,'/search','Search'],[Library,'/echo/library','Library'],[Users,'/together','Together']] as const;
export function EchoNavigation(){
  const ref=useEchoGlass<HTMLElement>(),nav=useRef<HTMLElement|null>(null),marker=useRef<HTMLElement|null>(null),last=useRef<{x:number;width:number}|null>(null),{pathname}=useLocation(),motion=useAppearance(s=>s.motion);
  const active=pathname.startsWith('/settings/listen-together')||pathname==='/together'?'Together':pathname.startsWith('/echo/playlist/')||pathname.startsWith('/library/')||pathname.startsWith('/playlist/')||pathname.startsWith('/album/')||pathname==='/echo/library'||pathname==='/echo/liked'||pathname==='/echo/import'?'Library':pathname==='/search'?'Search':pathname==='/home'||pathname==='/'?'Home':null;
  useLayoutEffect(()=>{const draw=()=>{const node=nav.current?.querySelector<HTMLElement>('[aria-current="page"]'),lens=marker.current;if(!node||!lens){if(lens)lens.hidden=true;last.current=null;return;}lens.hidden=false;const x=node.offsetLeft,width=node.offsetWidth,old=last.current;lens.style.left=x+'px';lens.style.width=width+'px';if(old&&motion&&!matchMedia('(prefers-reduced-motion: reduce)').matches){lens.getAnimations().forEach(a=>a.cancel());lens.animate([{transform:`translateX(${old.x-x}px) scaleX(${old.width/width})`},{transform:'translateX(0) scaleX(1.05)',offset:.7},{transform:'translateX(0) scaleX(1)'}],{duration:480,easing:'cubic-bezier(.22,.9,.32,1)'});}last.current={x,width};};draw();window.addEventListener('resize',draw);return()=>window.removeEventListener('resize',draw);},[active,motion]);
  return <><EchoProfileLink/><nav ref={node=>{nav.current=node;ref(node);}} className="echo-capsule echo-glass" aria-label="Main navigation"><i ref={marker} className="echo-nav-lens" aria-hidden="true"/>{tabs.map(([Icon,to,label])=><Link to={to} key={to} aria-label={label} aria-current={active===label?'page':undefined}><Icon size={22}/><span>{label}</span></Link>)}</nav></>;
}
