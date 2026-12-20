"""PC 0.6.1 visual refinement; all playback, account and device protocols stay shared."""
from pathlib import Path
import json,sys
r=Path(sys.argv[1])
here=Path(__file__).resolve().parents[1]
p=Path('web/app/src/pages/ConnectSettingsPage.tsx')
(r/p).write_text((here/'overlays'/p).read_text())
p=r/'web/app/src/styles/global.css';s=p.read_text();needle="@import './echo-desktop.css';";assert needle in s;p.write_text(s.replace(needle,needle+"\n@import './echo-refined.css';",1))
p=r/'web/app/src/shell/SidePanel.tsx';s=p.read_text();needle='className={`absolute inset-y-0';assert needle in s;p.write_text(s.replace(needle,'className={`echo-side-panel absolute inset-y-0',1))
p=r/'web/desktop/package.json';d=json.loads(p.read_text());d['version']='0.6.1';p.write_text(json.dumps(d,indent=2)+'\n')
print('ECHO PC 0.6.1: balanced playback dock, cover captions and device surfaces')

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
