import './Logo.css';

/** A person, and what they have to say about the group. Together they make a P. */
export function LogoMark({ size = 32 }) {
  return (
    <svg className="mark" width={size * 0.86} height={size} viewBox="1 1 55 62" aria-hidden="true">
      <path className="mark__say" d="M28 2h6a21 21 0 0 1 0 42h-6z" />
      <path className="mark__body" d="M2 38a11 11 0 0 1 22 0v13a11 11 0 0 1-22 0z" />
      <circle className="mark__head" cx="13" cy="13" r="11" />
    </svg>
  );
}

export default function Logo({ size = 28 }) {
  return (
    <span className="logo" style={{ fontSize: size }}>
      <LogoMark size={Math.round(size * 1.16)} />
      <span>PeerTayo</span>
    </span>
  );
}
