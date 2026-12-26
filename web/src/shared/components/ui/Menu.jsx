import { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react';
import { easeIn, easeOut } from '../../motion/smooth';

const GAP = 6;
const EDGE = 12;

/** Under the button if it fits, above it if not, and never off the screen. */
function place(panel, trigger, align) {
  const a = trigger.getBoundingClientRect();
  const [w, h] = [panel.offsetWidth, panel.offsetHeight];
  const left = align === 'left' ? a.left : a.right - w;
  const below = a.bottom + GAP;
  const above = a.top - GAP - h;
  const top = below + h <= window.innerHeight - EDGE ? below : above >= EDGE ? above : window.innerHeight - EDGE - h;
  panel.style.left = `${Math.max(EDGE, Math.min(left, window.innerWidth - w - EDGE))}px`;
  panel.style.top = `${Math.max(EDGE, top)}px`;
}

const Contents = ({ render, close }) => render(close);

/** Button plus a panel that eases open. `children` is a function receiving close(). */
export default function Menu({ label, trigger, triggerClass = 'icon-btn', triggerProps, panelClass = 'menu', align = 'right', onOpen, children }) {
  const [open, setOpen] = useState(false);
  const wrap = useRef(null);
  const panel = useRef(null);
  const button = useRef(null);
  const closing = useRef(false);

  const close = useCallback(async () => {
    if (closing.current || !panel.current) return;
    closing.current = true;
    await easeOut(panel.current);
    closing.current = false;
    setOpen(false);
  }, []);

  useLayoutEffect(() => {
    if (!open) return;
    place(panel.current, button.current, align);
    easeIn(panel.current);
  }, [open, align]);

  useEffect(() => {
    if (!open) return undefined;
    const outside = (e) => { if (!wrap.current?.contains(e.target)) close(); };
    const onKey = (e) => {
      if (e.key === 'Escape') { e.preventDefault(); close(); button.current?.focus(); }
      if (!['ArrowDown', 'ArrowUp'].includes(e.key) || e.defaultPrevented) return;
      const items = [...panel.current.querySelectorAll('button:not(:disabled), a')];
      if (!items.length) return;
      e.preventDefault();
      const at = items.indexOf(document.activeElement);
      items[(at + (e.key === 'ArrowDown' ? 1 : -1) + items.length) % items.length].focus();
    };
    document.addEventListener('scroll', outside, true);
    document.addEventListener('mousedown', outside);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('scroll', outside, true);
      document.removeEventListener('mousedown', outside);
      document.removeEventListener('keydown', onKey);
    };
  }, [open, close]);

  return (
    <div className="menu-wrap" ref={wrap}>
      <button ref={button} type="button" className={triggerClass} aria-label={label} aria-expanded={open} {...triggerProps}
        onClick={() => { if (open) close(); else { onOpen?.(); setOpen(true); } }}>
        {trigger}
      </button>
      {open && <div ref={panel} className={panelClass}><Contents render={children} close={close} /></div>}
    </div>
  );
}
