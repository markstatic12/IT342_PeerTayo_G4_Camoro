import { useEffect, useRef, useState } from 'react';
import { Routes, useLocation } from 'react-router-dom';
import { smooth } from './smooth';

const AUTH = ['/login', '/register'];

/** <Routes> that fades from the old screen to the new one, whichever link, button or Back press caused it. */
export default function SmoothRoutes({ children }) {
  const location = useLocation();
  const [shown, setShown] = useState(location);
  const last = useRef(location);

  useEffect(() => {
    const from = last.current;
    if (from === location) return;
    last.current = location;
    const update = () => setShown(location);
    const samePage = from.pathname === location.pathname && from.search === location.search;
    // Sign in and Create account already flip the ID card between them.
    if (samePage || (AUTH.includes(from.pathname) && AUTH.includes(location.pathname))) update();
    else smooth(update, true);
  }, [location]);

  return <Routes location={shown}>{children}</Routes>;
}
