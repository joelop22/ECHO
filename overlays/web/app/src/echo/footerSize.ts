/** Keep the final item reachable while the floating footer resizes or disappears. */
export function observeFooterSize(footer:HTMLElement):()=>void {
  const root=footer.closest<HTMLElement>('.echo-workspace');
  if(!root)return ()=>{};
  const update=()=>root.style.setProperty('--echo-footer-height',`${Math.ceil(footer.getBoundingClientRect().height)}px`);
  const observer=new ResizeObserver(update);observer.observe(footer);update();
  return ()=>{observer.disconnect();root.style.removeProperty('--echo-footer-height');};
}
