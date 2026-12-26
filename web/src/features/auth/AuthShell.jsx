import { useCallback, useMemo, useState } from 'react';
import { ArrowLeft } from '@phosphor-icons/react';
import { Link, Navigate, NavLink, Outlet, useLocation } from 'react-router-dom';
import Logo from '../../shared/brand/Logo';
import { Dots, Loop } from '../../shared/illustrations/shapes';
import { useAuth } from './context/AuthContext';
import IdPass from './IdPass';
import './AuthShell.css';

const EMPTY = { firstName: '', lastName: '', email: '', password: '' };

/** Frame for sign-in and sign-up. It holds what's typed so the ID can show it and so switching pages keeps the email. */
export default function AuthShell() {
  const { isAuthenticated } = useAuth();
  const { pathname } = useLocation();
  const [draft, setDraft] = useState(EMPTY);
  const [notLooking, setNotLooking] = useState(false);
  const [slips, setSlips] = useState(0);

  const bind = useCallback((key) => ({
    value: draft[key], required: true, onChange: (e) => { const { value } = e.target; setDraft((d) => ({ ...d, [key]: value })); },
  }), [draft]);
  const slip = useCallback(() => setSlips((n) => n + 1), []);
  const context = useMemo(() => ({ draft, bind, slip }), [draft, bind, slip]);

  if (isAuthenticated && pathname !== '/auth/callback') return <Navigate to="/dashboard" replace />;

  const mode = pathname === '/register' ? 'register' : 'login';
  const onPassword = (e) => !!e.target.autocomplete?.includes('password');
  const clearPassword = () => setDraft((d) => ({ ...d, password: '' }));

  return (
    <div className={`auth auth--${mode}`}>
      <header className="auth__head">
        <Link to="/" className="auth__back" aria-label="Back to the home page"><ArrowLeft size={24} weight="bold" aria-hidden="true" /></Link>
        <Link to="/" className="auth__logo"><Logo size={29} /></Link>
        {pathname !== '/auth/callback' && (
          <nav className="auth__tabs" aria-label="Account">
            <NavLink to="/login" onClick={clearPassword}>Sign in</NavLink>
            <NavLink to="/register" onClick={clearPassword}>Create account</NavLink>
          </nav>
        )}
      </header>
      <main className="auth__main" onFocus={(e) => setNotLooking(onPassword(e))} onBlur={() => setNotLooking(false)}>
        <div key={mode} className="auth__form is-in"><Outlet context={context} /></div>
      </main>
      <aside className="auth__side is-in" aria-hidden="true">
        <span className="shape auth__quarter a-grow" />
        <span className="shape auth__corner a-grow" style={{ '--d': '120ms' }} />
        <Dots className="auth__dots" delay={400} />
        <Loop kind="right" className="auth__loop" delay={700} />
        <IdPass mode={mode} draft={draft} notLooking={notLooking} slips={slips} />
      </aside>
    </div>
  );
}
