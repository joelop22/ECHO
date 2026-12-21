/** Geometry adapter for the pinned am-lyrics renderer; timing and word wipes stay native. */
type CenterableLyrics = HTMLElement & {
  getScrollPaddingTop?: () => number;
  scrollToActiveLineYouLy?: (line: HTMLElement, force?: boolean, duration?: number) => void;
};
export function centerFullLyrics(element: HTMLElement, panel: HTMLElement): () => void {
  const el=element as CenterableLyrics;
  const scroller=el.shadowRoot?.querySelector<HTMLElement>('.lyrics-container');
  const padding=el.getScrollPaddingTop,scroll=el.scrollToActiveLineYouLy;
  if(!scroller || !padding || !scroll) return ()=>{};
  const oldTop=scroller.style.paddingTop,oldBottom=scroller.style.paddingBottom;
  let current:HTMLElement|null=null,height=-1,frame=0,disposed=false;
  const active=()=>current?.isConnected?current:el.shadowRoot?.querySelector<HTMLElement>('.lyrics-line.lyrics-activest,.lyrics-line.active')??null;
  const request=()=>{if(!disposed&&!frame)frame=requestAnimationFrame(align);};
  const resize=new ResizeObserver(request);
  const anchor=()=>{
    const line=active(),box=panel.getBoundingClientRect(),viewport=scroller.getBoundingClientRect();
    return Math.max(0,box.top+box.height/2-viewport.top-(line?.offsetHeight??0)/2);
  };
  const move=(line:HTMLElement,force?:boolean,duration?:number)=>{
    if(line!==current){if(current)resize.unobserve(current);current=line;resize.observe(line);}
    scroll.call(el,line,force,duration);
  };
  function align(){
    frame=0;if(disposed||!el.isConnected)return;
    const next=scroller!.clientHeight;if(next<=0)return;
    if(Math.abs(next-height)>.5){height=next;scroller!.style.paddingTop=`${next/2}px`;scroller!.style.paddingBottom=`${next/2}px`;}
    const line=active();
    if(line&&!scroller!.classList.contains('user-scrolling'))move(line,true,0);
  }
  el.getScrollPaddingTop=anchor;el.scrollToActiveLineYouLy=move;
  resize.observe(panel);resize.observe(scroller);request();
  return ()=>{
    disposed=true;cancelAnimationFrame(frame);resize.disconnect();
    el.getScrollPaddingTop=padding;el.scrollToActiveLineYouLy=scroll;
    scroller.style.paddingTop=oldTop;scroller.style.paddingBottom=oldBottom;
  };
}
