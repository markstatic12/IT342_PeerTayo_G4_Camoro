import { flushSync } from 'react-dom';

/* Plain fades between two states of the page, on the browser's View Transitions. Nothing travels. */

const still = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches;
const wait = (ms) => new Promise((done) => { setTimeout(done, ms); });

/** Give a new screen its data before it's drawn, but never hold it for long. */
async function settled() {
  const limit = performance.now() + 450;
  while (document.querySelector('.loading') && performance.now() < limit) await wait(16);
}

/** Runs a state update as a soft fade. newPage: also wait briefly for the screen's data. */
export function smooth(update, newPage = false) {
  if (!document.startViewTransition || document.hidden || still()) { update(); return; }
  const transition = document.startViewTransition(async () => {
    flushSync(update);
    if (newPage) await settled();
  });
  transition.ready.catch(() => {});
  transition.finished.catch(() => {});
}

const HIDDEN = { opacity: 0, transform: 'translateY(-8px) scale(0.97)' };
const SHOWN = { opacity: 1, transform: 'none' };

/** Menus and dialogs ease in... */
export const easeIn = (panel, duration = 220) => { if (!still()) panel.animate([HIDDEN, SHOWN], { duration, easing: 'cubic-bezier(0.16, 1, 0.3, 1)' }); };

/** ...and out. Resolves when the panel is gone. */
export async function easeOut(panel, duration = 140) {
  if (still() || !panel) return;
  await panel.animate([SHOWN, HIDDEN], { duration, easing: 'ease-in', fill: 'forwards' }).finished.catch(() => {});
}
