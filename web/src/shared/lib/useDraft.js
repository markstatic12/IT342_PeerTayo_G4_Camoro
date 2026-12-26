import { useCallback, useEffect, useState } from 'react';

const PREFIX = 'peertayo-draft:';

const read = (key) => {
  try { return JSON.parse(sessionStorage.getItem(PREFIX + key)); } catch { return null; }
};

export const hasDraft = (key) => read(key) !== null;

/** State that survives leaving the page, kept in this browser tab only. */
export function useDraft(key, initial) {
  const [restored, setRestored] = useState(() => read(key) !== null);
  const [value, setValue] = useState(() => read(key) ?? initial);
  const [touched, setTouched] = useState(false);

  useEffect(() => {
    if (touched) sessionStorage.setItem(PREFIX + key, JSON.stringify(value));
  }, [key, value, touched]);

  const update = useCallback((next) => { setTouched(true); setValue(next); }, []);
  const clear = useCallback((resetTo) => {
    sessionStorage.removeItem(PREFIX + key);
    setTouched(false);
    setRestored(false);
    if (resetTo !== undefined) setValue(resetTo);
  }, [key]);

  return { value, update, clear, restored };
}

export function clearAllDrafts() {
  Object.keys(sessionStorage).filter((k) => k.startsWith(PREFIX)).forEach((k) => sessionStorage.removeItem(k));
}
