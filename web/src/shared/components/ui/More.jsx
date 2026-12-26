import { useState } from 'react';
import { CaretDown } from '@phosphor-icons/react';

/** Shows a long list a piece at a time and always says how much is left. `children` receives the visible items. */
export default function More({ items, first = 6, step = 10, children }) {
  const [count, setCount] = useState(first);
  // One leftover isn't worth a button
  const shown = items.length - count <= 1 ? items : items.slice(0, count);
  const left = items.length - shown.length;
  return (
    <>
      {children(shown)}
      {left > 0 && (
        <button type="button" className="more" onClick={() => setCount(count + step)}>
          <CaretDown size={16} weight="bold" aria-hidden="true" /> Show {Math.min(step, left)} more <span className="num">{shown.length} of {items.length}</span>
        </button>
      )}
    </>
  );
}
