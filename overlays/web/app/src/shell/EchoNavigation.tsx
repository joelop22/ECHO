import { Home, Search, Library, Users, UserRound } from 'lucide-react';
import { NavLink, useLocation } from 'react-router';
import { useLiquidGlass } from '@/lib/liquidGlass';
const tabs = [[Home,'/home','Home'],[Search,'/search','Search'],[Library,'/echo/library','Library'],[Users,'/together','Together']] as const;
export function EchoNavigation(){
  const ref=useLiquidGlass<HTMLElement>(30,22);const {pathname}=useLocation();
  return <><NavLink to="/profile" className="echo-avatar" aria-label="Open profile"><UserRound size={21}/></NavLink>
    <nav ref={ref} className="echo-capsule glass-pill" aria-label="Main navigation">{tabs.map(([Icon,to,label])=><NavLink to={to} key={to} aria-label={label}
      data-active={(label==='Library'&&pathname.startsWith('/echo/playlist/'))||(label==='Together'&&(pathname==='/settings/devices'||pathname==='/settings/listen-together'))||undefined}>
      <Icon size={22}/><span>{label}</span></NavLink>)}</nav></>;
}
