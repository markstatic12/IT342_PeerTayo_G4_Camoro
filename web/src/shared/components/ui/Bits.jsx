import { ArrowLeft, CheckCircle, ClipboardText, MagnifyingGlass, WarningCircle } from '@phosphor-icons/react';
import { Link } from 'react-router-dom';
import { initials } from '../../lib/format';
import Button from './Button';

const TILE = ['#cfe1ff', '#ffe6a3', '#d6ecdf', '#ffd9cf', '#dfdcfb', '#cdeaf3', '#f7d9e8'];

/** Initials on a small ID-photo tile. */
export function Avatar({ name = '', size = 36 }) {
  let hash = 0;
  for (const ch of name) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0;
  return (
    <span className="avatar" aria-hidden="true"
      style={{ width: size, height: size, fontSize: size * 0.4, background: TILE[hash % TILE.length] }}>
      {initials(name)}
    </span>
  );
}

const FILE = [['#dbe8ff', '#1556e8'], ['#ffe9ad', '#8a6100'], ['#ffdcd2', '#c2492a'], ['#d3f0e2', '#17694a'], ['#e5e1fd', '#5a47c9']];

/** Coloured document tile for a form. The colour follows the form's id, so it's the same on every screen. */
export function FormIcon({ id, size = 42 }) {
  const [background, color] = FILE[Number(id) % FILE.length || 0];
  return <span className="form-icon" style={{ width: size, height: size, background, color }} aria-hidden="true"><ClipboardText size={size * 0.56} weight="fill" /></span>;
}

export function AvatarStack({ names, max = 4, size = 30 }) {
  const extra = names.length - max;
  return (
    <span className="avatars" aria-hidden="true">
      {names.slice(0, max).map((n, i) => <Avatar key={i} name={n} size={size} />)}
      {extra > 0 && <span className="avatar avatars__more" style={{ width: size, height: size }}>+{extra}</span>}
    </span>
  );
}

export const Tag = ({ tone = 'plain', children }) => <span className={`tag tag--${tone}`}>{children}</span>;

export function Notice({ tone = 'yellow', title, children, action }) {
  return (
    <div className={`notice notice--${tone}`} role={tone === 'red' ? 'alert' : undefined}>
      <div>{title && <strong>{title}</strong>}{children && <div>{children}</div>}</div>
      {action}
    </div>
  );
}

export function SearchBox({ value, onChange, placeholder }) {
  return (
    <label className="search">
      <MagnifyingGlass size={18} aria-hidden="true" />
      <input type="search" value={value} onChange={(e) => onChange(e.target.value)} placeholder={placeholder} aria-label={placeholder} />
    </label>
  );
}

export function PageHead({ title, sub, back, icon, children }) {
  return (
    <header className="page-head">
      {back && <Link className="page-head__back" to={back.to} aria-label={back.label} title={back.label}><ArrowLeft size={20} weight="bold" /></Link>}
      {icon}
      <div className="page-head__text">
        <h1>{title}</h1>
        {sub && <div className="page-head__sub">{sub}</div>}
      </div>
      {children && <div className="page-head__actions">{children}</div>}
    </header>
  );
}

/** A card with a coloured picture beside its title. tone picks from the same set as the form tiles. */
export function Panel({ icon, tone = 0, title, sub, children }) {
  const Icon = icon;
  const [background, color] = FILE[tone];
  return (
    <section className="sheet panel">
      <header>
        <span className="form-icon" style={{ width: 46, height: 46, background, color }} aria-hidden="true"><Icon size={26} weight="fill" /></span>
        <div><h2>{title}</h2>{sub && <p>{sub}</p>}</div>
      </header>
      {children}
    </section>
  );
}

export function Empty({ done, title, children, action }) {
  return (
    <div className="empty">
      {done && <CheckCircle size={52} weight="fill" aria-hidden="true" />}
      <div>
        <h2>{title}</h2>
        {children && <p>{children}</p>}
        {action}
      </div>
    </div>
  );
}

export function Loading({ rows = 4 }) {
  return (
    <div className="loading sheet" role="status" aria-label="Loading">
      {Array.from({ length: rows }, (_, i) => <span key={i} style={{ width: `${88 - (i % 3) * 17}%` }} />)}
    </div>
  );
}

export function LoadError({ what, onRetry }) {
  return (
    <div className="load-error sheet" role="alert">
      <WarningCircle size={28} color="var(--red)" weight="fill" />
      <div><strong>We couldn&apos;t load {what}.</strong><p>Check your connection, then try again.</p></div>
      <Button variant="secondary" onClick={onRetry}>Try again</Button>
    </div>
  );
}

export function Progress({ done, total }) {
  return (
    <span className="progress">
      <span className="progress__track" aria-hidden="true"><span style={{ width: `${total ? (done / total) * 100 : 0}%` }} /></span>
      <span className="num">{done} of {total}</span>
    </span>
  );
}
