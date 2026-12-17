import { useEffect, useLayoutEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { Minus, Square, Copy, X } from 'lucide-react';
import { onWindowState, titleBar, windowControl, type WindowState } from '@/desktop/desktop';
import mark from '@/assets/logo-mark.svg';
export function TitleBar() {
  const [state, setState] = useState<WindowState>({ focused: true, maximized: false, fullScreen: false });
  useEffect(() => onWindowState(setState), []);
  useLayoutEffect(() => {
    if (!titleBar) return;
    const root = document.documentElement;
    root.dataset.titleBar = titleBar;
    root.dataset.windowMaximized = String(state.maximized);
    if (state.fullScreen) root.dataset.fullScreen = ''; else delete root.dataset.fullScreen;
    return () => { delete root.dataset.titleBar; delete root.dataset.windowMaximized; delete root.dataset.fullScreen; };
  }, [state.maximized, state.fullScreen]);
  if (!titleBar || state.fullScreen) return null;
  return createPortal(<div className={`echo-window-bar ${titleBar === 'mac' ? 'mac' : ''}`} data-focused={state.focused}>
    <div className="echo-window-brand"><img src={mark} alt=""/><span>Echo</span></div>
    {titleBar === 'drawn' && <div className="echo-window-controls" role="group" aria-label="Window controls">
      <button aria-label="Minimize window" onClick={() => windowControl('minimize')}><Minus size={15}/></button>
      <button aria-label={state.maximized ? 'Restore window' : 'Maximize window'} onClick={() => windowControl('zoom')}>{state.maximized ? <Copy size={13}/> : <Square size={13}/>}</button>
      <button aria-label="Close window" onClick={() => windowControl('close')}><X size={16}/></button>
    </div>}
  </div>, document.body);
}
