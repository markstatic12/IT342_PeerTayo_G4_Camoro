import { useLayoutEffect, useRef } from 'react';

/** A row of choices with one highlight that slides to whichever is picked. */
export default function Tabs({ value, onChange, options, label }) {
  const ref = useRef(null);

  useLayoutEffect(() => {
    const row = ref.current;
    const fit = () => {
      const on = row.querySelector('[aria-pressed="true"]');
      row.style.setProperty('--x', `${on?.offsetLeft ?? 0}px`);
      row.style.setProperty('--y', `${on?.offsetTop ?? 0}px`);
      row.style.setProperty('--w', `${on?.offsetWidth ?? 0}px`);
      row.style.setProperty('--h', `${on?.offsetHeight ?? 0}px`);
    };
    fit();
    const watch = new ResizeObserver(fit);
    watch.observe(row);
    return () => watch.disconnect();
  }, [value, options.length]);

  return (
    <div className="tabs" role="group" aria-label={label} ref={ref}>
      <span className="tabs__pill" aria-hidden="true" />
      {options.map((o) => (
        <button key={o.value} type="button" aria-pressed={value === o.value} onClick={() => onChange(o.value)}>
          {o.label}{o.count > 0 && <span className="tabs__count num">{o.count}</span>}
        </button>
      ))}
    </div>
  );
}
