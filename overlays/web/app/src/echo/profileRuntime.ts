import { create } from 'zustand';
import { selectProfile, profileKey, profileOwner } from './profileStorage';
export {profileKey,profileOwner} from './profileStorage';
const KEY='echo:nickname:v1';
function nickname(){try{return (localStorage.getItem(profileKey(KEY))??'').slice(0,40);}catch{return '';}}
export const useEchoProfile=create<{owner:string;nickname:string;setNickname:(name:string)=>void}>((set)=>({owner:profileOwner(),nickname:nickname(),setNickname(name){const value=name.trim().slice(0,40);try{localStorage.setItem(profileKey(KEY),value);}catch{/* Kept for this session. */}set({nickname:value});}}));
export function activateProfile(identity:string){selectProfile(identity);useEchoProfile.setState({owner:profileOwner(),nickname:nickname()});}
