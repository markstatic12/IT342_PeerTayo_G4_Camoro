import { useEffect, useRef } from 'react';

/** True when the person has asked their device for less motion. */
export const calm = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches;

/** Moves [style*="--z"] layers a little with the pointer. */
export function usePointerDepth() {
  const ref = useRef(null);
  useEffect(() => {
    const node = ref.current;
    if (calm() || !window.matchMedia('(pointer: fine)').matches) return undefined;
    const move = (e) => {
      node.style.setProperty('--mx', (e.clientX / window.innerWidth - 0.5).toFixed(3));
      node.style.setProperty('--my', (e.clientY / window.innerHeight - 0.5).toFixed(3));
    };
    window.addEventListener('pointermove', move, { passive: true });
    return () => window.removeEventListener('pointermove', move);
  }, []);
  return ref;
}
