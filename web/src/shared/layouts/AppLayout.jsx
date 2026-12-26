import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { CaretDown, ChartBar, Checks, ClipboardText, Gear, House, Plus, SignOut, UserCheck } from '@phosphor-icons/react';
import { useAuth } from '../../features/auth/context/AuthContext';
import FacilitatorDialog from '../../features/dashboard/FacilitatorDialog';
import { listPendingEvaluations } from '../../features/evaluation/submission/evaluationSubmissionService';
import GuideButton from '../guide/GuideButton';
import Logo from '../brand/Logo';
import { Avatar, Menu } from '../components/ui';
import { fullName, isPast } from '../lib/format';
import { isFacilitator } from '../lib/forms';
import GlobalSearch from './GlobalSearch';
import NotificationMenu from './NotificationMenu';
import './AppLayout.css';
import '../guide/guide.css';

const NAV = [
  { to: '/dashboard', label: 'Home', icon: House },
  { to: '/pending-evaluations', label: 'To rate', icon: UserCheck, badge: true },
  { to: '/my-results', label: 'My results', icon: ChartBar },
  { to: '/completed', label: 'Submitted', icon: Checks },
  { to: '/forms-created', label: 'Forms', icon: ClipboardText, facilitator: true },
];

export default function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const { pathname, state } = useLocation();
  const facilitator = isFacilitator(user);
  const name = fullName(user);
  const panel = useRef(null);
  const [left, setLeft] = useState(0);
  const [asking, setAsking] = useState(false);
  const sentBack = !facilitator && !!state?.upgradeRequired;

  useEffect(() => {
    window.scrollTo(0, 0);
    panel.current?.scrollTo(0, 0);
    let alive = true;
    listPendingEvaluations().then((rows) => alive && setLeft(rows.filter((r) => !isPast(r.deadline)).length), () => {});
    return () => { alive = false; };
  }, [pathname]);

  const items = NAV.filter((n) => !n.facilitator || facilitator);
  const at = items.findIndex((n) => pathname.startsWith(n.to));

  const closeDialog = () => {
    setAsking(false);
    if (sentBack) navigate(pathname, { replace: true, state: null });
  };

  return (
    <div className="app">
      <a className="skip-link" href="#main">Skip to content</a>
      <header className="side">
        <Link to="/dashboard" className="side__logo"><Logo size={27} /></Link>
        <nav className="mainnav" aria-label="Main" style={{ '--at': at, '--n': items.length }}>
          <span className={`mainnav__tab${at < 0 ? ' is-off' : ''}`} aria-hidden="true" />
          {items.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink key={item.to} to={item.to}>
                {({ isActive }) => (
                  <>
                    <Icon size={22} weight={isActive ? 'fill' : 'regular'} aria-hidden="true" /><span>{item.label}</span>
                    {item.badge && left > 0 && <i className="num"><span className="sr-only">, </span>{left}<span className="sr-only"> left</span></i>}
                  </>
                )}
              </NavLink>
            );
          })}
        </nav>
        <div className="side__new">
          {facilitator
            ? <Link to="/forms-created/new"><i><Plus size={18} weight="bold" /></i>New form</Link>
            : <><p>Teaching a class or leading a group?</p><button type="button" onClick={() => setAsking(true)}><i><Plus size={18} weight="bold" /></i>Make a form</button></>}
        </div>
      </header>
      <div className="app__body" ref={panel}>
        <div className="tools">
          <Link to="/dashboard" className="tools__logo"><Logo size={25} /></Link>
          <GlobalSearch />
          <GuideButton />
          <NotificationMenu />
          <Menu label="Your account" triggerClass="tools__user" trigger={<><Avatar name={name} size={38} /><span>{name}</span><CaretDown size={14} weight="bold" /></>}>
            {(close) => (
              <>
                <div className="menu__who"><strong>{name}</strong><span className="muted">{user?.email}</span></div>
                {!facilitator && <button type="button" onClick={() => { close(); setAsking(true); }}><Plus size={20} /> Make a form</button>}
                <button type="button" onClick={() => { close(); navigate('/settings'); }}><Gear size={20} /> Settings</button>
                <button type="button" onClick={logout}><SignOut size={20} /> Sign out</button>
              </>
            )}
          </Menu>
        </div>
        <main id="main" className="page"><Outlet /></main>
      </div>
      {(asking || sentBack) && <FacilitatorDialog onClose={closeDialog} />}
    </div>
  );
}
