"""Desktop 0.6: gradient, playlist/search updates and immersive Night views."""
from pathlib import Path
import sys
r=Path(sys.argv[1])
def change(path,a,b):
 p=r/path;s=p.read_text()
 if a not in s:raise SystemExit('Desktop v6 patch missing: '+path+': '+a[:60])
 p.write_text(s.replace(a,b,1))
p='web/app/src/shell/LyricsPanel.tsx'
change(p,"import '@uimaxbai/am-lyrics/am-lyrics.js';","import '@uimaxbai/am-lyrics/am-lyrics.js';\nimport { useDesktopFeatures } from '@/echo/desktopV6';")
change(p,'function LyricsView({ ttml, full }: { ttml: string; full: boolean }) {','function LyricsView({ ttml, full, night=false }: { ttml: string; full: boolean; night?:boolean }) {\n  const blur=useDesktopFeatures(s=>s.lyricBlur);\n  const blurRef=useRef(blur);blurRef.current=blur;')
change(p,"    el.toggleAttribute('data-full', full);","    el.toggleAttribute('data-full', full);\n    el.toggleAttribute('data-night', night);\n    el.toggleAttribute('data-echo-blur',blurRef.current);")
change(p,'sheet.replaceSync(HIDE_FOOTER + FAR_LINES + FULL_SIZE);', '''sheet.replaceSync(HIDE_FOOTER + FAR_LINES + FULL_SIZE + `
:host([data-echo-blur]) .lyrics-line:not(.active):not(.pre-active):not(.lyrics-gap) {filter:blur(2px);transition:filter .26s ease,opacity .26s ease;}
:host([data-echo-blur]) .lyrics-line.active,:host([data-echo-blur]) .lyrics-line.pre-active {filter:none!important;}
:host(:not([data-echo-blur])) .lyrics-line {filter:none!important;}
:host([data-night]) .lyrics-container {--lyrics-scroll-padding-top:47%;text-align:center;padding-top:calc(50vh - var(--echo-night-inset,100px) - var(--opentune-lyric-size,34px) * .6);padding-bottom:50vh;}
:host([data-night]) .lyrics-line {text-align:center;transform-origin:center;}
:host([data-night]) .lyrics-toolbar,:host([data-night]) .lyrics-header {display:none!important;}
`);''')
change(p,'  useEffect(() => {\n    if (element.current && element.current.ttml !== ttml)', "  useEffect(()=>{element.current?.toggleAttribute('data-echo-blur',blur);},[blur]);\n\n  useEffect(() => {\n    if (element.current && element.current.ttml !== ttml)")
change(p,"export function LyricsPanel({ variant = 'panel' }: { variant?: 'panel' | 'full' })", "export function LyricsPanel({ variant = 'panel' }: { variant?: 'panel' | 'full' | 'night' })")
change(p,"  const full = variant === 'full';","  const full = variant !== 'panel';")
change(p,'      <ProviderPicker current={result?.source ?? null} full={full} />', "      {variant!=='night'&&<ProviderPicker current={result?.source ?? null} full={full} />}")
change(p,'<LyricsView ttml={result.ttml} full={full} />', "<LyricsView ttml={result.ttml} full={full} night={variant==='night'} />")
change(p,'None of the lyric providers has this song. Try another in the list above.', "No lyric provider has this song.")
print('Desktop 0.6 Night views, lyric blur, search and playlist selection prepared')
