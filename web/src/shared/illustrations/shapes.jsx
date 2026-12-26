/** Flat decorations: a line that draws itself, dot grids, and three small objects. */
const LOOPS = {
  hero: ['0 0 300 112', 'M6 108C4 60 40 16 84 22s40 60 4 54S92 4 168 4s112 22 130 44'],
  left: ['0 0 200 320', 'M2 6c70 4 92 70 40 104S-6 92 30 90c70-4 150 60 128 150-8 34-30 58-60 74'],
  right: ['0 0 220 260', 'M214 4C150 20 96 60 118 110s80 20 60-14S40 90 22 160s30 92 70 96'],
  under: ['0 0 260 130', 'M4 6c10 60 60 110 108 84s8-70-16-44 24 88 160 74'],
};

export function Loop({ kind, className = '', delay = 0 }) {
  const [viewBox, d] = LOOPS[kind];
  return (
    <svg className={`loop ${className}`} viewBox={viewBox} aria-hidden="true">
      <path className="a-draw" style={{ '--d': `${delay}ms` }} pathLength="1" d={d} />
    </svg>
  );
}

export const Dots = ({ className = '', delay = 0 }) => <span className={`dots a-wipe ${className}`} style={{ '--d': `${delay}ms` }} aria-hidden="true" />;

export const Plane = ({ className }) => (
  <svg className={className} viewBox="0 0 120 110" aria-hidden="true">
    <path d="M4 52 116 4 74 104 50 70z" fill="#1556e8" /><path d="M116 4 50 70l-4 32 16-20z" fill="#0c3aa0" /><path d="M4 52 116 4 50 70z" fill="#4f86ff" />
  </svg>
);
export const BigCheck = ({ className }) => (
  <svg className={className} viewBox="0 0 120 100" aria-hidden="true">
    <path d="M16 56 46 86 106 22" fill="none" stroke="#b98900" strokeWidth="24" strokeLinecap="round" strokeLinejoin="round" transform="translate(4 5)" />
    <path d="M16 56 46 86 106 22" fill="none" stroke="#ffc629" strokeWidth="24" strokeLinecap="round" strokeLinejoin="round" />
    <path d="M16 50 45 79 103 17" fill="none" stroke="#ffe08a" strokeWidth="5" strokeLinecap="round" strokeLinejoin="round" />
  </svg>
);
