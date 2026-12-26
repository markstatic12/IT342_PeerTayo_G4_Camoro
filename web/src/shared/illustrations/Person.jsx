import './person.css';

/** Hand-drawn SVG students. Each is a 200 x 320 figure cropped at the waist, wearing a school ID lace. */
const SKIN = {
  light: ['#f2c79f', '#dda679'],
  tan: ['#d99e6e', '#bd8052'],
  brown: ['#b87a4b', '#9a6137'],
  deep: ['#8f5a35', '#754626'],
};

const HAIR_BACK = {
  long: 'M54 72C50 30 74 12 100 12s50 18 46 60l7 96c-12 9-25 5-31-2H78c-6 7-19 11-31 2z',
  bob: 'M52 72C48 30 74 12 100 12s52 18 48 60l3 40c0 13-13 15-19 10H68c-6 5-19 3-19-10z',
};
const HAIR_FRONT = {
  crop: 'M60 74c-6-38 14-58 42-58s44 22 38 58c-3-13-9-20-17-24-17 6-36 6-48 0-8 5-12 12-15 24z',
  part: 'M60 76c-7-36 12-60 44-60s43 24 36 60c-2-12-5-20-12-25-19 2-36-5-45-16-4 14-17 24-23 41z',
  long: 'M60 76c1-29 21-31 35-42 14 14 37 18 45 42 5-36-13-57-40-57S55 40 60 76z',
  bun: 'M60 72c-3-36 17-54 40-54s43 18 40 54c-8-22-22-29-40-29s-32 7-40 29z',
  bob: 'M59 80c-4-38 12-58 41-58s45 20 41 58c-4-13-8-19-15-19H75c-7 0-12 6-16 19z',
  curly: null,
};
const CURLS = [[66, 52, 15], [70, 34, 16], [86, 22, 17], [106, 19, 17], [124, 27, 16], [135, 43, 15], [138, 60, 11], [62, 66, 11], [98, 34, 16], [116, 38, 13], [82, 38, 13]];

function Hair({ style, color, layer }) {
  if (style === 'hijab') {
    return layer === 'back'
      ? <path d="M50 78c-2-44 22-66 50-66s52 22 50 66c1 42 14 64 2 92-22 16-82 16-104 0-12-28 1-50 2-92z" fill={color} />
      : (
        <>
          <path d="M60 84c-5-42 13-62 40-62s45 20 40 62c-4-26-19-38-40-38S64 58 60 84z" fill={color} />
          <path d="M61 88c4 26 20 38 39 38s35-12 39-38c10 32 14 58 6 80-20 14-70 14-90 0-8-22-4-48 6-80z" fill={color} />
          <path d="M66 122c18 22 50 26 74 10M62 142c22 18 54 20 80 6" fill="none" stroke="#000" strokeOpacity="0.16" strokeWidth="3" strokeLinecap="round" />
        </>
      );
  }
  if (layer === 'back') {
    return (
      <>
        {HAIR_BACK[style] && <path d={HAIR_BACK[style]} fill={color} />}
        {style === 'bun' && <circle cx="100" cy="10" r="19" fill={color} />}
      </>
    );
  }
  if (style === 'curly') return CURLS.map(([x, y, r]) => <circle key={`${x}-${y}`} cx={x} cy={y} r={r} fill={color} />);
  return <path d={HAIR_FRONT[style]} fill={color} />;
}

const FACES = {
  smile: { eyes: 'open', mouth: 'M88 101c6 8 18 8 24 0' },
  grin: { eyes: 'open', mouth: 'grin' },
  flat: { eyes: 'open', mouth: 'M90 104h19' },
  worried: { eyes: 'open', mouth: 'M87 105c4-6 8-6 12-1s9 4 13-2', brows: 'M78 62c5-1 9-4 13-7M122 62c-5-1-9-4-13-7' },
  asleep: { eyes: 'shut', mouth: 'M96 104c2 4 7 4 9 0' },
};

function Face({ kind, glasses, talks }) {
  const { eyes, mouth, brows = 'M79 66c4-3 9-3 13-1M108 65c4-2 9-2 13 1' } = FACES[kind];
  const line = { fill: 'none', stroke: '#3a241a', strokeWidth: 3.2, strokeLinecap: 'round' };
  return (
    <>
      <g className="p-eyes">
        {eyes === 'shut'
          ? <path d="M79 80c4 4 10 4 14 0M107 80c4 4 10 4 14 0" {...line} />
          : <><ellipse cx="86" cy="79" rx="3.6" ry="4.6" fill="#2a1a13" /><ellipse cx="114" cy="79" rx="3.6" ry="4.6" fill="#2a1a13" /></>}
      </g>
      <path d={brows} {...line} strokeWidth="3" />
      <path d="M100 82c-2 5-4 8-1 9" {...line} strokeWidth="2.6" strokeOpacity="0.55" />
      {talks && (
        <g className="p-mouth">
          <path d="M87 98c4-2 22-2 26 0 1 11-5 17-13 17s-14-6-13-17z" fill="#4a1c17" />
          <path d="M92 111c4-5 12-5 16 0-2 3-5 4-8 4s-6-1-8-4z" fill="#e07a6c" />
        </g>
      )}
      <g className={talks ? 'p-shut' : undefined}>{mouth === 'grin'
        ? <path d="M86 98h28c-1 11-7 15-14 15s-13-4-14-15z" fill="#fff" stroke="#3a241a" strokeWidth="2.6" strokeLinejoin="round" />
        : <path d={mouth} {...line} />}</g>
      {glasses && (
        <g fill="none" stroke="#23282b" strokeWidth="3.4">
          <rect x="72" y="69" width="24" height="20" rx="8" /><rect x="104" y="69" width="24" height="20" rx="8" /><path d="M96 77h8M72 76l-9-2M128 76l9-2" />
        </g>
      )}
    </>
  );
}

function IdCard({ lace, rating }) {
  return (
    <g>
      <path d="M77 148l23 66 23-66" fill="none" stroke={lace} strokeWidth="8" strokeLinejoin="round" />
      <rect x="94" y="208" width="12" height="13" rx="2" fill="#7f8b86" />
      <rect x="68" y="219" width="64" height="76" rx="5" fill="#fff" stroke="#c4cfca" strokeWidth="2" />
      <rect x="68" y="219" width="64" height="12" rx="5" fill={lace} />
      <rect x="86" y="237" width="28" height="30" rx="2" fill="#d5e4ee" />
      <circle cx="100" cy="248" r="6" fill="#7c98ab" /><path d="M89 267c1-14 21-14 22 0z" fill="#7c98ab" />
      {[0, 1, 2, 3, 4].map((i) => (
        <circle key={i} cx={79 + i * 10.5} cy="281" r="3.9" fill={i < rating ? "#1556e8" : "#d5dfef"} />
      ))}
    </g>
  );
}

/** Held up in the arm on the left, which then isn't hanging at the side. */
const RAISED = ['phone', 'clock', 'wave', 'point'];

function Holding({ item, skin, top }) {
  const arm = { fill: 'none', stroke: skin, strokeWidth: 21, strokeLinecap: 'round' };
  if (item === 'tablet') {
    return (
      <g>
        <g transform="rotate(-9 40 236)">
          <rect x="4" y="186" width="72" height="94" rx="8" fill="#1a2438" />
          <rect x="10" y="193" width="60" height="80" rx="3" fill="#fff" />
          {[0, 1, 2, 3, 4].map((r) => (
            <g key={r}>
              <path d={`M16 ${204 + r * 13}h13`} stroke="#b3bfd1" strokeWidth="3" strokeLinecap="round" />
              {[0, 1, 2].map((c) => <circle key={c} cx={40 + c * 10} cy={204 + r * 13} r="3.6" fill={c === (r * 2) % 3 ? '#1556e8' : '#d5dfef'} />)}
            </g>
          ))}
        </g>
        <path d="M16 316l14-36" {...arm} /><path d="M26 278c6-7 16-9 24-6" {...arm} strokeWidth="13" />
      </g>
    );
  }
  if (!RAISED.includes(item)) return null;
  const sleeve = { fill: 'none', stroke: top, strokeWidth: 37, strokeLinecap: 'round' };
  return (
    <g>
      <path d="M66 170L21 189" {...sleeve} />
      <g className={`p-arm${['wave', 'point'].includes(item) ? ` p-arm--${item}` : ''}`}>
        <path d="M15 164l1-56" {...arm} />
        <path d="M21 189l-6-24" {...sleeve} />
        {item === 'phone' && (
          <>
            <g transform="rotate(8 18 62)">
              <rect x="-4" y="22" width="44" height="78" rx="8" fill="#1a2438" />
              <rect x="1" y="28" width="34" height="66" rx="4" fill="#fff" />
              <circle cx="18" cy="56" r="12" fill="#1556e8" />
              <path d="M12.500 56.500l4 4 7.500-8.500" fill="none" stroke="#fff" strokeWidth="3.400" strokeLinecap="round" strokeLinejoin="round" />
              <path d="M9 80h18" stroke="#b3bfd1" strokeWidth="3.500" strokeLinecap="round" />
            </g>
            <path d="M4 92c10 6 22 6 32-1" {...arm} strokeWidth="13" />
          </>
        )}
        {item === 'clock' && (
          <>
            <g className="p-ring">
              <path d="M1 34l-9 8M35 34l9 8" stroke="#c2492a" strokeWidth="11" strokeLinecap="round" />
              <circle cx="18" cy="62" r="29" fill="#f0765a" /><circle cx="18" cy="62" r="21" fill="#fff" />
              <path d="M18 49v13l9 6" fill="none" stroke="#0c1b3d" strokeWidth="4.500" strokeLinecap="round" strokeLinejoin="round" />
            </g>
            <path d="M4 94c10 6 22 6 32-1" {...arm} strokeWidth="13" />
          </>
        )}
        {item === 'point' && (
          <>
            <path d="M12 88l-6-34" {...arm} strokeWidth="9.500" />
            <circle cx="17" cy="92" r="15" fill={skin} />
            <path d="M28 86l5-9" {...arm} strokeWidth="9" />
          </>
        )}
        {item === 'wave' && (
          <>
            <circle cx="17" cy="90" r="16" fill={skin} />
            <path d="M6 82l-7-19M13 76l-2-23M22 76l4-22M29 83l10-16M30 97l12-4" {...arm} strokeWidth="8.500" />
          </>
        )}
      </g>
    </g>
  );
}

export default function Person({ x = 0, y = 0, scale = 1, skin = 'tan', hair = 'crop', hairColor = '#241a17', top = '#fff', collar = true, lace = '#1556e8', face = 'smile', glasses, rating = 4, item, talks }) {
  const [base, shade] = SKIN[skin];
  const up = RAISED.includes(item);
  return (
    <g transform={`translate(${x} ${y}) scale(${scale})`}>
      <g className="p-head"><Hair style={hair} color={hairColor} layer="back" /></g>
      <path d={up ? 'M42 330V200c2-34 12-48 34-54h48c38 8 64 26 64 70v114z' : 'M12 330V216c0-44 26-62 64-70h48c38 8 64 26 64 70v114z'} fill={top} />
      <path d={up ? 'M158 330v-98' : 'M42 330v-98M158 330v-98'} stroke="#000" strokeOpacity="0.13" strokeWidth="3" strokeLinecap="round" />
      <path d="M83 108h34v38c0 16-34 16-34 0z" fill={shade} />
      <g className="p-head">
      {hair !== 'hijab' && <><circle cx="61" cy="80" r="9" fill={shade} /><circle cx="139" cy="80" r="9" fill={shade} /></>}
      <path d="M62 70c0-30 16-44 38-44s38 14 38 44c0 35-16 57-38 57S62 105 62 70z" fill={base} />
      <Face kind={face} glasses={glasses} talks={talks} />
      <Hair style={hair} color={hairColor} layer="front" />
      </g>
      {collar && hair !== 'hijab' && (
        <path d="M80 140l20 23-22 17-14-31zM120 140l-20 23 22 17 14-31z" fill={top} stroke="#000" strokeOpacity="0.16" strokeWidth="2.4" strokeLinejoin="round" />
      )}
      <IdCard lace={lace} rating={rating} />
      <Holding item={item} skin={base} top={top} />
    </g>
  );
}
