import { useLayoutEffect, useRef } from 'react';
import { X } from '@phosphor-icons/react';
import { easeIn, easeOut } from '../../motion/smooth';
import Button from './Button';

/** What's left behind when a dialog closes: a copy that fades out. */
function leaveGhost(node) {
  const box = node.getBoundingClientRect();
  const layer = document.createElement('div');
  const copy = document.createElement('div');
  layer.className = 'dialog-ghost';
  layer.inert = true;
  copy.className = node.className;
  copy.append(...[...node.children].map((c) => c.cloneNode(true)));
  copy.style.cssText = `position:fixed;left:${box.left}px;top:${box.top}px;width:${box.width}px;height:${box.height}px;overflow:hidden`;
  layer.append(copy);
  document.body.append(layer);
  easeOut(copy, 170).then(() => layer.remove());
}

/** Modal built on the native <dialog>: focus trap, Esc and inert background come free. */
export default function Dialog({ title, onClose, children, footer, wide }) {
  const ref = useRef(null);

  useLayoutEffect(() => {
    const node = ref.current;
    const openedAt = performance.now();
    if (!node.open) node.showModal();
    easeIn(node, 260);
    return () => {
      if (performance.now() - openedAt > 150) leaveGhost(node);
      node.close();
    };
  }, []);

  return (
    <dialog ref={ref} className={`dialog${wide ? ' dialog--wide' : ''}`} aria-label={title}
      onCancel={(e) => { e.preventDefault(); onClose(); }}
      onClose={() => { if (ref.current && !ref.current.open) onClose(); }} // some browsers skip onCancel on Esc
      onMouseDown={(e) => { if (e.target === ref.current) onClose(); }}>
      <div className="dialog__body">
        <header className="dialog__head">
          <h2>{title}</h2>
          <button type="button" className="icon-btn" aria-label="Close" onClick={onClose}><X size={18} weight="bold" /></button>
        </header>
        <div className="dialog__content">{children}</div>
        {footer && <footer className="dialog__foot">{footer}</footer>}
      </div>
    </dialog>
  );
}

export function ConfirmDialog({ title, body, confirmLabel, cancelLabel = 'Cancel', danger, busy, onConfirm, onClose }) {
  return (
    <Dialog title={title} onClose={onClose} footer={(
      <>
        <Button variant="secondary" onClick={onClose}>{cancelLabel}</Button>
        <Button variant={danger ? 'danger' : 'primary'} busy={busy} onClick={onConfirm}>{confirmLabel}</Button>
      </>
    )}>
      <p>{body}</p>
    </Dialog>
  );
}
