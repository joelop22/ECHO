import { unzipSync, strFromU8 } from 'fflate';
import type { SpotifyTrack } from '@opentune/shared/bridge';
export interface ImportList {name:string;tracks:SpotifyTrack[]}
const MAX_BYTES=20*1024*1024;
/** RFC 4180 quoting, embedded line breaks, UTF-8 BOM, CRLF and doubled quotes. */
export function csvRows(text:string):string[][]{
  const rows:string[][]=[];let row:string[]=[];let value='';let quoted=false;
  text=text.replace(/^\uFEFF/,'');
  for(let i=0;i<text.length;i++){
    const c=text[i]!;
    if(c==='"'){if(quoted&&text[i+1]==='"'){value+='"';i++;}else if(quoted||value==='')quoted=!quoted;else value+=c;}
    else if(c===','&&!quoted){row.push(value);value='';}
    else if((c==='\n'||c==='\r')&&!quoted){if(c==='\r'&&text[i+1]==='\n')i++;row.push(value);if(row.some(v=>v.trim()))rows.push(row);row=[];value='';}
    else value+=c;
  }
  if(quoted)throw new Error('The CSV has an unclosed quoted field. Export the playlist again.');
  row.push(value);if(row.some(v=>v.trim()))rows.push(row);return rows;
}
export function parsePlaylist(text:string,name:string):ImportList[]{
  const rows=csvRows(text);const header=rows.shift()?.map(v=>v.trim().toLowerCase())??[];
  const col=(...names:string[])=>header.findIndex(h=>names.includes(h));
  const title=col('track name','track','song','title','trackname');
  const artist=col('artist name(s)','artist name','artist names','artists','artist');
  if(title<0||artist<0)throw new Error('Choose an Exportify CSV with Track Name and Artist Name(s) columns.');
  const album=col('album name','album');const duration=col('duration (ms)','duration_ms','duration ms');
  const uri=col('track uri','spotify uri','track id');const group=col('playlist','playlist name');
  const lists=new Map<string,SpotifyTrack[]>();
  for(const row of rows){
    const song=row[title]?.trim();if(!song)continue;
    const listName=(group>=0?row[group]?.trim():name)||name;
    const list=lists.get(listName)??[];const ms=Number(row[duration]);
    list.push({id:row[uri]?.replace('spotify:track:','')||`csv-${encodeURIComponent(`${row[artist]}|${song}|${ms}`)}`,
      title:song,artist:(row[artist]??'').replaceAll(';',', '),album:row[album]||null,
      durationMs:Number.isFinite(ms)&&ms>0?ms:0,imageUrl:null});
    lists.set(listName,list);
  }
  const out=[...lists].map(([name,tracks])=>({name,tracks}));
  if(!out.length)throw new Error('This file does not contain any songs.');
  if(out.reduce((n,l)=>n+l.tracks.length,0)>10000)throw new Error('Import up to 10,000 songs at once.');return out;
}
export async function readExport(file:File):Promise<ImportList[]>{
  if(file.size>MAX_BYTES)throw new Error('Choose an export smaller than 20 MB.');
  const name=file.name.replace(/\.(csv|zip)$/i,'');
  if(/\.zip$/i.test(file.name)){
    let total=0;
    const files=unzipSync(new Uint8Array(await file.arrayBuffer()),{filter:f=>{
      total+=f.originalSize;if(total>MAX_BYTES)throw new Error('The expanded export is too large.');
      return /\.csv$/i.test(f.name)&&!f.name.startsWith('__MACOSX/');
    }});
    const lists=Object.entries(files).flatMap(([path,data])=>parsePlaylist(strFromU8(data),path.split('/').pop()!.replace(/\.csv$/i,'')));
    if(!lists.length)throw new Error('The ZIP contains no playlist CSV files.');
    if(lists.reduce((n,l)=>n+l.tracks.length,0)>10000)throw new Error('Import up to 10,000 songs at once.');return lists;
  }
  return parsePlaylist(await file.text(),name);
}
