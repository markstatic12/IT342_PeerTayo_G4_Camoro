import { useEffect, useRef, useState } from 'react';
import { calm } from './usePointerDepth';

/** A section whose entrance plays once, when it scrolls into view. CSS does the rest via .is-in. */
export function Scene({ as = 'section', className = '', margin = '26%', onEnter, children, ...rest }) {
  const Tag = as;
  const ref = useRef(null);
  const [seen, setSeen] = useState(false);

  useEffect(() => {
    const observer = new IntersectionObserver(([entry]) => {
      if (!entry.isIntersecting) return;
      setSeen(true);
      onEnter?.();
      observer.disconnect();
    }, { rootMargin: `0px 0px -${margin} 0px` });
    observer.observe(ref.current);
    return () => observer.disconnect();
  }, [onEnter, margin]);

  return <Tag ref={ref} className={`${className}${seen ? ' is-in' : ''}`} {...rest}>{children}</Tag>;
}

/** Counts from 0 to `to` once `run` turns true. */
export function CountUp({ to, run, digits = 1, delay = 0 }) {
  const [value, setValue] = useState(0);
  useEffect(() => {
    if (!run) return undefined;
    let frame;
    const length = calm() ? 0 : 1100;
    const begin = performance.now() + (calm() ? 0 : delay);
    const tick = (now) => {
      const p = length ? Math.min(1, Math.max(0, (now - begin) / length)) : 1;
      setValue(to * (1 - (1 - p) ** 4));
      if (p < 1) frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [run, to, delay]);
  return value.toFixed(digits);
}

/** Lines that rise out of a mask, one after another. */
export const MaskedLines = ({ lines, delay = 0 }) => lines.map((line, i) => (
  <span key={line} className="mask"><span className="a-line" style={{ '--d': `${delay + i * 110}ms` }}>{line}{' '}</span></span>
));
