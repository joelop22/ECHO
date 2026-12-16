import { type LucideIcon, Settings, MonitorSmartphone, Users, ListPlus, History, UserRound, ChevronRight } from 'lucide-react';
import { Link } from 'react-router';
import { useEchoLibrary } from '@/echo/library';
const actions:[LucideIcon,string,string][]=[[Settings,'/settings','Settings'],[History,'/replay','Your listening'],[MonitorSmartphone,'/settings/devices','Your devices'],[Users,'/together','Listen together'],[ListPlus,'/echo/import','Import from Spotify']];
export default function EchoProfilePage(){
  const lists=useEchoLibrary(s=>s.playlists);
  return <section className="echo-page"><header className="echo-heading"><span className="echo-eyebrow">YOUR SPACE</span><h1>Profile</h1></header>
    <div className="echo-profile-hero"><div className="echo-profile-orb"><UserRound size={38}/></div><h2>Your ECHO</h2><p>{lists.length} playlists · stored on this device</p></div>
    <div className="echo-actions">{actions.map(([Icon,to,label])=><Link className="echo-action" to={to} key={to}><Icon size={22}/><span>{label}</span><ChevronRight size={18}/></Link>)}</div>
    <p className="echo-footnote">ECHO 0.1.1 · Personal edition<br/>Based on NepTune · GPL-3.0</p></section>;
}
