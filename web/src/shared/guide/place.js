const EDGE = 12;
const GAP = 18;
const PAD = 8;

/** First match that's really on screen. */
export const find = (selector) => [...document.querySelectorAll(selector)].find((el) => el.getClientRects().length && getComputedStyle(el).visibility !== 'hidden');

/** Scrolls a target's top to just under the header. */
export function raise(target) {
  target.style.scrollMarginTop = '92px';
  target.scrollIntoView({ block: 'start', inline: 'nearest' });
  target.style.scrollMarginTop = '';
}

const clamp = (v, min, max) => Math.max(min, Math.min(v, Math.max(min, max)));

/** Lights up the target and stands Tayo beside it, on whichever side has room. False when there was none and he had to overlap. */
export function place(target, spot, host) {
  const [W, H] = [window.innerWidth, window.innerHeight];
  const [w, h] = [host.offsetWidth, host.offsetHeight];
  const put = (x, y, side) => { host.style.left = `${clamp(x, EDGE, W - w - EDGE)}px`; host.style.top = `${clamp(y, EDGE, H - h - EDGE)}px`; host.dataset.side = side; };

  if (!target) {
    spot.style.cssText = `left:${W / 2}px;top:${H / 2}px;width:0;height:0`;
    put((W - w) / 2, (H - h) / 2, 'none');
    return true;
  }
  const r = target.getBoundingClientRect();
  const left = clamp(r.left - PAD, 4, W);
  const top = clamp(r.top - PAD, 4, H);
  const right = Math.min(r.right + PAD, W - 4);
  const bottom = Math.min(r.bottom + PAD, H - 4);
  spot.style.cssText = `left:${left}px;top:${top}px;width:${right - left}px;height:${bottom - top}px`;

  const x = clamp((left + right) / 2 - w / 2, EDGE, W - w - EDGE);
  const y = (top + bottom) / 2 - h / 2;
  if (right + GAP + w + EDGE <= W) put(right + GAP, y, 'right');
  else if (left - GAP - w >= EDGE) put(left - GAP - w, y, 'left');
  else if (bottom + GAP + h + EDGE <= H) put(x, bottom + GAP, 'below');
  else if (top - GAP - h >= EDGE) put(x, top - GAP - h, 'above');
  else {
    // Keep off the top of a tall target: that's where its title is
    put(x, top > H / 2 ? 0 : H, top > H / 2 ? 'above' : 'below');
    return false;
  }
  return true;
}
