"""Desktop-specific ECHO frame and approved wide-window layouts."""
from pathlib import Path
import sys
root=Path(sys.argv[1])
def change(path,old,new):
 p=root/path;s=p.read_text()
 if old not in s:raise SystemExit(f'Desktop design patch no longer applies: {path}: {old[:60]}')
 p.write_text(s.replace(old,new,1))
p='web/app/src/shell/AppShell.tsx'
change(p,'<div className="grid h-full grid-rows-[minmax(0,1fr)_auto]" inert={locked}>', '<div className="echo-app-shell grid h-full grid-rows-[minmax(0,1fr)_auto]" inert={locked}>')
change(p,'<div className="relative min-h-0 overflow-hidden">','<div className="echo-workspace relative min-h-0 overflow-hidden">')
change(p,'<EchoPlayerBar />\n        <EchoLiquidFeel />\n        <EchoNavigation />','<footer className="echo-desktop-footer"><EchoPlayerBar /><EchoNavigation /></footer>\n        <EchoLiquidFeel />')
change('web/app/src/styles/global.css', "@import './echo-ui.css';", "@import './echo-ui.css';\n@import './echo-desktop.css';")
change('web/app/src/pageRegistry.tsx','export const pages: PageRoute[] = [', '''export const pages: PageRoute[] = [
  { path: '/echo/accounts', load: () => import('@/pages/EchoAccountsPage'), skeleton: <PlainSkeleton /> },''')
# No upstream account page sits behind an ECHO profile action.
for name in ['EchoProfilePage.tsx','EchoSettingsPage.tsx']:
 p=root/'web/app/src/pages'/name;s=p.read_text().replace('/settings#accounts','/echo/accounts');p.write_text(s)
# The nav has its own reserved footer row; its marker must never animate under content.
p=root/'web/app/src/shell/EchoNavigation.tsx';s=p.read_text().replace("pathname.startsWith('/settings/listen-together')", "pathname.startsWith('/settings/listen-together')")
p.write_text(s)
print('ECHO desktop frame, non-overlapping footer and account pages applied')
