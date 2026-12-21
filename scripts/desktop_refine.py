"""PC 0.6.3 visual refinement; all playback, account and device protocols stay shared."""
from pathlib import Path
import json,sys
r=Path(sys.argv[1])
here=Path(__file__).resolve().parents[1]
p=Path('web/app/src/pages/ConnectSettingsPage.tsx')
(r/p).write_text((here/'overlays'/p).read_text())
p=r/'web/app/src/styles/global.css';s=p.read_text();needle="@import './echo-desktop.css';";assert needle in s;p.write_text(s.replace(needle,needle+"\n@import './echo-refined.css';",1))
p=r/'web/app/src/shell/SidePanel.tsx';s=p.read_text();needle='className={`absolute inset-y-0';assert needle in s;p.write_text(s.replace(needle,'className={`echo-side-panel absolute inset-y-0',1))
p=r/'web/desktop/package.json';d=json.loads(p.read_text());d['version']='0.6.3';d['build']['nsis'].update({'artifactName':'ECHO-Setup-${version}-${arch}.${ext}','oneClick':False,'perMachine':False,'allowToChangeInstallationDirectory':True,'createDesktopShortcut':True,'createStartMenuShortcut':True,'deleteAppDataOnUninstall':False})
p.write_text(json.dumps(d,indent=2)+'\n')
print('ECHO PC 0.6.3: floating dock, centered lyrics and Windows installer')

# Native/external hash links can reuse React Router's default history key.
# Keep their scroll positions separate by route, and open a new route at its top.
p=r/'web/app/src/shell/AppShell.tsx';s=p.read_text()
a='places.current.set(shown.current.key, page.scrollTop)';b="places.current.set(shown.current.key+'|'+shown.current.pathname, page.scrollTop)"
assert a in s;s=s.replace(a,b,1)
a='if (!page || before.key === location.key) return;';b='if (!page || (before.key === location.key && before.pathname === location.pathname)) return;'
assert a in s;s=s.replace(a,b,1)
a='places.current.get(location.key)';b="places.current.get(location.key+'|'+location.pathname)"
assert a in s;s=s.replace(a,b,1);p.write_text(s)

p=r/'web/app/src/pages/EchoSettingsPage.tsx';s=p.read_text()
assert 'Version 0.6.0' in s
p.write_text(s.replace('Version 0.6.0',f'Version {d["version"]}',1))

# Full-player positioning adapts to actual panel and line geometry, including wrapping.
p=r/'web/app/src/shell/LyricsPanel.tsx';s=p.read_text()
a="import { useDesktopFeatures } from '@/echo/desktopV6';";assert a in s
s=s.replace(a,a+"\nimport { centerFullLyrics } from '@/echo/centerLyrics';",1)
s=s.replace('    const unmounted = new AbortController();','    const unmounted = new AbortController();\n    let stopCentering: (()=>void)|undefined;')
a='      root.adoptedStyleSheets = [...root.adoptedStyleSheets, sheet];';assert a in s
s=s.replace(a,a+"\n      if(full && host.current) stopCentering=centerFullLyrics(el,host.current.closest<HTMLElement>('.echo-player-panel')??host.current);",1)
s=s.replace('      unmounted.abort();','      unmounted.abort();\n      stopCentering?.();',1)
s=s.replace('      const root = el.shadowRoot;','      if (unmounted.signal.aborted || !el.isConnected) return;\n      const root = el.shadowRoot;',1)
s=s.replace('current line sits a third of the way down.', 'current line is centered vertically in its panel.')
s=s.replace("--lyrics-scroll-padding-top: 30%", "--lyrics-scroll-padding-top: 50%")
s=s.replace("  ' --lyrics-scroll-padding-top: 50%; --am-lyrics-inline-padding: 0px; }';", "  ' --lyrics-scroll-padding-top: 50%; --am-lyrics-inline-padding: 0px; }' +\n  ':host([data-full]) .lyrics-line, :host([data-full]) .lyrics-line-container {text-align:center;transform-origin:center;}';")
s=s.replace("? 'flex items-center justify-between pb-1 opacity-0", "? 'echo-lyrics-toolbar flex items-center justify-between pb-1 opacity-0")
s=s.replace('<div className={full ? `${panel} ${fullSizes}` : panel}>','<div data-echo-full-lyrics={full||undefined} className={full ? `${panel} ${fullSizes}` : panel}>')
a="  const running = root.getAnimations().filter((animation) => animation.playState === 'running');";assert a in s
s=s.replace(a,"""  const running = root.getAnimations().filter((animation) => {
    const target=(animation.effect as KeyframeEffect|null)?.target;
    // Pausing word wipes must not freeze row positioning or layout corrections.
    return animation.playState==='running' && !(target instanceof Element && target.matches('.lyrics-line,.lyrics-line-container'));
  });""",1)
p.write_text(s)

p=r/'web/app/src/shell/AppShell.tsx';s=p.read_text()
a="import { TitleBar } from './TitleBar';";assert a in s
s=s.replace(a,a+"\nimport { observeFooterSize } from '@/echo/footerSize';",1)
a='export function AppShell() {';assert a in s
s=s.replace(a,a+"\n  const floatingFooter=useRef<HTMLElement>(null);\n  useEffect(()=>{if(floatingFooter.current)return observeFooterSize(floatingFooter.current);},[]);",1)
s=s.replace('<footer className="echo-desktop-footer">','<footer ref={floatingFooter} className="echo-desktop-footer">',1);p.write_text(s)
