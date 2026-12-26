import { useCallback, useEffect, useState } from 'react';
import { authSession } from '../../features/auth/shared/AuthSession';

/* What each screen showed last, so coming back to it is instant while it refreshes.
   Emptied whenever something is saved, and never shared between accounts. */
let cache = new Map();
let owner = null;
const shelf = () => {
  const id = authSession.getUser()?.id ?? null;
  if (id !== owner) { cache = new Map(); owner = id; }
  return cache;
};
export const forgetLoaded = () => cache.clear();

/** Runs a stable async loader on mount and on reload(). Keeps old data on screen while refreshing. */
export function useLoad(load, key) {
  const [state, setState] = useState(() => ({ data: key ? shelf().get(key) : undefined, failed: false }));
  const [version, setVersion] = useState(0);

  useEffect(() => {
    let alive = true;
    load().then(
      (data) => {
        if (!alive) return;
        if (key) shelf().set(key, data ?? null);
        setState({ data: data ?? null, failed: false });
      },
      () => alive && setState((s) => ({ ...s, failed: true })),
    );
    return () => { alive = false; };
  }, [load, key, version]);

  const reload = useCallback(() => setVersion((v) => v + 1), []);
  return { data: state.data, failed: state.failed, loading: state.data === undefined && !state.failed, reload };
}
