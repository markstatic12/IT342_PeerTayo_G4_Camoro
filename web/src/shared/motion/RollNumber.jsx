import { useEffect, useRef, useState } from 'react';
import { calm } from './usePointerDepth';

/** A number that rolls from its last value to the new one. */
export default function RollNumber({ value, digits = 1 }) {
  const to = Number(value) || 0;
  const [now, setNow] = useState(to);
  const from = useRef(0);

  useEffect(() => {
    let frame;
    const start = from.current;
    const begin = performance.now();
    const length = calm() ? 0 : 650;
    const tick = (t) => {
      const p = length ? Math.min(1, Math.max(0, (t - begin) / length)) : 1;
      from.current = start + (to - start) * (1 - (1 - p) ** 3);
      setNow(from.current);
      if (p < 1) frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [to]);

  return <><span aria-hidden="true">{now.toFixed(digits)}</span><span className="sr-only">{to.toFixed(digits)}</span></>;
}
