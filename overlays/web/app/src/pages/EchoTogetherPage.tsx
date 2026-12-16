import { Link } from 'react-router';
import { Users, MonitorSmartphone, ChevronRight } from 'lucide-react';
export default function EchoTogetherPage(){return <section className="echo-page"><header className="echo-heading"><span className="echo-eyebrow">GOOD MUSIC. GOOD COMPANY.</span><h1>Listen together</h1><p>Choose how you want to listen.</p></header>
  <div className="echo-actions"><Link className="echo-mode" to="/settings/listen-together"><Users size={32}/><div><h2>Every device</h2><p>Create a room or join your friends. Everyone plays the shared queue on their own phone or computer.</p></div><ChevronRight/></Link>
    <Link className="echo-mode" to="/settings/devices"><MonitorSmartphone size={32}/><div><h2>One device</h2><p>Pair the devices, choose where the sound plays, and control it from another phone or computer.</p></div><ChevronRight/></Link></div>
  <p className="echo-footnote">Everyone needs ECHO and an internet connection. A room code joins a listening room; a device-pairing code grants remote playback control.</p></section>;}
