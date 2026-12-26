import { Link } from 'react-router-dom';

/** variant: primary | secondary | quiet | danger | light. Renders a link when `to` is given. */
export default function Button({ variant = 'primary', size, block, to, busy, className = '', children, disabled, ...rest }) {
  const cls = ['btn', `btn--${variant}`, size && `btn--${size}`, block && 'btn--block', className].filter(Boolean).join(' ');
  if (to) return <Link to={to} className={cls} {...rest}>{children}</Link>;
  return <button type="button" className={cls} disabled={disabled || busy} aria-busy={busy || undefined} {...rest}>{children}</button>;
}
