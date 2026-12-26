import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { X } from '@phosphor-icons/react';
import { Button } from '../components/ui';
import Person from '../illustrations/Person';
import { find, place, raise } from './place';
import './guide.css';

const still = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches;

/** The words appear as he says them, with a breath after each sentence. Clicking shows the rest. */
function Speech({ text, onQuiet }) {
  const [said, setSaid] = useState(() => (still() ? text.length : 0));
  const done = said >= text.length;

  useEffect(() => {
    if (done) { onQuiet(); return undefined; }
    const last = text[said - 1];
    const timer = setTimeout(() => setSaid(said + 1), '.!?:'.includes(last) && said ? 260 : last === ',' ? 130 : 24);
    return () => clearTimeout(timer);
  }, [said, done, text, onQuiet]);

  return (
    <>
      <p aria-hidden="true" onClick={() => setSaid(text.length)}>{text.slice(0, said)}<span className="guide__unsaid">{text.slice(said)}</span></p>
      <p className="sr-only" role="status">{text}</p>
    </>
  );
}

/** Tayo stands beside one part of the screen at a time, points at it and explains it. */
export default function Tour({ steps, onClose }) {
  const [at, setAt] = useState(0);
  const [quietAt, setQuietAt] = useState(-1);
  const dialog = useRef(null);
  const spot = useRef(null);
  const host = useRef(null);
  const next = useRef(null);
  const quiet = useRef(() => {});
  const step = steps[at];
  const last = at === steps.length - 1;
  const talking = quietAt !== at;

  useLayoutEffect(() => {
    const node = dialog.current;
    if (!node.open) node.showModal();
    return () => node.close();
  }, []);

  useLayoutEffect(() => {
    quiet.current = () => setQuietAt(at);
    const target = step.at && find(step.at);
    target?.scrollIntoView({ block: 'center', inline: 'nearest' });
    const fit = () => place(target, spot.current, host.current);
    if (!fit()) {
      // Too tall to stand beside: bring its top up and see if there's room underneath
      raise(target);
      fit();
    }
    next.current?.focus({ preventScroll: true });
    // Once more after anything still easing into place
    const timer = setTimeout(fit, 400);
    window.addEventListener('resize', fit);
    return () => { clearTimeout(timer); window.removeEventListener('resize', fit); };
  }, [step, at]);

  const close = async () => {
    if (!still()) await dialog.current?.animate([{ opacity: 1 }, { opacity: 0 }], { duration: 180, fill: 'forwards' }).finished.catch(() => {});
    onClose();
  };
  const go = (to) => { if (to >= steps.length) close(); else if (to >= 0) setAt(to); };

  return (
    <dialog ref={dialog} className="guide" aria-label="Guide"
      onCancel={(e) => { e.preventDefault(); close(); }}
      onClose={() => { if (dialog.current && !dialog.current.open) onClose(); }} // some browsers skip onCancel on Esc
      onKeyDown={(e) => { if (e.key === 'ArrowRight') go(at + 1); if (e.key === 'ArrowLeft') go(at - 1); }}>
      <div ref={spot} className={`guide__spot${step.at ? '' : ' is-off'}`} />
      <div ref={host} className="guide__host">
        <svg className={`guide__tayo alive${talking ? ' is-talking' : ''}`} viewBox="-92 -8 292 272" aria-hidden="true">
          <clipPath id="tayo-cut"><path d="M-92-8H200V190H168V234a30 30 0 0 1-30 30H72a30 30 0 0 1-30-30V204H-92z" /></clipPath>
          <g clipPath="url(#tayo-cut)"><Person skin="tan" hair="part" glasses top="#ffc629" lace="#1556e8" rating={5} item={step.at ? 'point' : 'wave'} talks /></g>
        </svg>
        <div key={at} className="guide__bubble">
          <header><h2>{step.title}</h2><button type="button" className="icon-btn" aria-label="Close the guide" onClick={close}><X size={18} weight="bold" /></button></header>
          <Speech text={step.text} onQuiet={() => quiet.current()} />
          <footer>
            <span className="num">{at + 1} of {steps.length}</span>
            {at > 0 && <Button size="sm" variant="quiet" onClick={() => go(at - 1)}>Back</Button>}
            <button ref={next} type="button" className="btn btn--primary btn--sm" onClick={() => go(at + 1)}>{step.next ?? (last ? 'Got it' : 'Next')}</button>
          </footer>
        </div>
      </div>
    </dialog>
  );
}
