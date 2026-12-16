import {describe,it,expect} from 'vitest';
import {csvRows,parsePlaylist,readExport} from './import';
import {zipSync,strToU8} from 'fflate';
describe('Exportify import',()=>{
  it('preserves quoted commas, quotes, multiline titles and BOM',()=>{
    const l=parsePlaylist('\uFEFFTrack URI,Track Name,Artist Name(s),Album Name,Duration (ms)\r\nspotify:track:a,"A, \"\"quiet\"\"\nsong",Mira;Northline,Blue,201000\r\n','Night Drive');
    expect(l[0]?.tracks[0]).toMatchObject({title:'A, "quiet"\nsong',artist:'Mira, Northline',durationMs:201000,id:'a'});
  });
  it('preserves separate playlists in a combined export',()=>{
    expect(parsePlaylist('Track name,Artist name,Playlist\nOne,A,First\nTwo,B,Second\nThree,C,First','All').map(l=>[l.name,l.tracks.length])).toEqual([['First',2],['Second',1]]);
  });
  it('rejects malformed CSV and unrelated columns',()=>{
    expect(()=>csvRows('a,b\n"unclosed')).toThrow('unclosed');
    expect(()=>parsePlaylist('Wrong,Columns\nA,B','list')).toThrow('Track Name');
  });
  it('gives distinct identities to songs without Spotify identifiers',()=>{
    const p=parsePlaylist('Track Name,Artist Name(s)\nOne,A\nTwo,B','list')[0]!;
    expect(p.tracks[0]?.id).not.toBe(p.tracks[1]?.id);
  });
  it('reads a ZIP without extracting filesystem paths',async()=>{
    const bytes=zipSync({'lists/First.csv':strToU8('Track Name,Artist Name(s)\nOne,A'),'../../Second.csv':strToU8('Track Name,Artist Name(s)\nTwo,B')});
    const lists=await readExport(new File([new Uint8Array(bytes).buffer],'Exportify.zip'));
    expect(lists.map(l=>l.name)).toEqual(['First','Second']);
  });
  it('rejects a ZIP without playlists',async()=>{
    const bytes=zipSync({'readme.txt':strToU8('hello')});
    await expect(readExport(new File([new Uint8Array(bytes).buffer],'empty.zip'))).rejects.toThrow('no playlist');
  });
});
