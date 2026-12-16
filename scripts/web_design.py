"""Wire the ECHO React screens into the retained desktop playback shell."""
from pathlib import Path
import sys

root = Path(sys.argv[1])

def change(path, old, new):
    file = root / path
    text = file.read_text(encoding='utf-8')
    if old not in text:
        if new in text:
            return
        raise SystemExit(f'ECHO web patch no longer applies: {path}: {old[:90]}')
    file.write_text(text.replace(old, new, 1), encoding='utf-8')

registry='web/app/src/pageRegistry.tsx'
change(registry,"import('@/pages/HomePage')","import('@/pages/EchoHomePage')")
change(registry,"import('@/pages/SearchPage')","import('@/pages/EchoSearchPage')")
change(registry,'export const pages: PageRoute[] = [','''export const pages: PageRoute[] = [
  ...['/echo/settings','/echo/appearance','/echo/playback','/echo/backup','/echo/about'].map(path => ({ path, load: () => import('@/pages/EchoSettingsPage'), skeleton: <PlainSkeleton /> })),
  { path: '/echo/liked', load: () => import('@/pages/EchoLibraryPage'), skeleton: <PlainSkeleton /> },''')
shell='web/app/src/shell/AppShell.tsx'
change(shell,"import { PlayerBar } from './PlayerBar';", "import { EchoPlayerBar } from './EchoPlayerBar';\nimport { EchoLiquidFeel } from '@/echo/design';")
change(shell,"import('./FullScreenPlayer')","import('./EchoFullScreenPlayer')")
change(shell,'        <PlayerBar />','        <EchoPlayerBar />\n        <EchoLiquidFeel />')
change('web/app/src/styles/echo.css','/* ECHO: plain black canvas;',"@import './echo-ui.css';\n\n/* ECHO: plain black canvas;")
# Existing rules are the older overlay's fallback; the finished design takes precedence.
p=root/'web/app/src/styles/echo.css'
s=p.read_text().replace("@import './echo-ui.css';\n\n",'')
(root/'web/app/src/styles/echo.css').write_text(s,encoding='utf-8')
change('web/app/src/styles/global.css',"@import './echo.css';","@import './echo.css';\n@import './echo-ui.css';")
change('web/app/src/main.tsx',"import { useAppearance } from '@/state/appearance';","import { useAppearance } from '@/state/appearance';\nimport { useEchoPreferences } from '@/echo/preferences';")
change('web/app/src/main.tsx','playOpening(useAppearance.getState().motion &&','playOpening(useEchoPreferences.getState().opening && useAppearance.getState().motion &&')
change('web/app/src/shell/opening.ts','export function playOpening(enabled: boolean): void {','export function playOpening(enabled: boolean, replay = false): void {')
change('web/app/src/shell/opening.ts','  const settled = new Promise<void>((resolve) => setTimeout(resolve, Math.max(0, SETTLE_MS + HOLD_MS - performance.now())));',
       '  const startedAt = replay ? performance.now() : 0;\n  const settled = new Promise<void>((resolve) => setTimeout(resolve, Math.max(0, SETTLE_MS + HOLD_MS - (performance.now() - startedAt))));')
index='web/app/index.html'
change(index,'    <div id="root"></div>', '''    <template id="echo-opening-template"><div id="ot-splash" aria-hidden="true"><div class="ot-mark"><div class="ot-glint"></div></div></div></template>
    <div id="root"></div>''')
change(index,"if (a.motion === false || matchMedia", "if (JSON.parse(localStorage.getItem('echo:preferences:v1') || '{}').opening === false || a.motion === false || matchMedia")
change('web/app/src/components/music/FavoriteButton.tsx',
       "import { StarFilledIcon, StarIcon } from '@/components/icons/Transport';",
       "import { Heart } from 'lucide-react';\nconst StarIcon = Heart;\nconst StarFilledIcon = ({size}:{size:number}) => <Heart size={size} fill=\"currentColor\"/>;")
print('ECHO desktop routes, player, glass and launch animation applied')
