import Logo from '../../shared/brand/Logo';
import Person from '../../shared/illustrations/Person';
import { BigCheck } from '../../shared/illustrations/shapes';

const LOOKS = {
  login: { skin: 'brown', hair: 'curly', top: '#ffc629', face: 'grin' },
  register: { skin: 'tan', hair: 'part', top: '#1556e8', face: 'smile', glasses: true },
};

/** A school ID on a lace that fills itself in as the form is typed. Decorative: it only repeats the fields. */
export default function IdPass({ mode, draft, notLooking, slips }) {
  const signingUp = mode === 'register';
  const done = [
    ...(signingUp ? [draft.firstName.trim(), draft.lastName.trim()] : []),
    /^\S+@\S+\.\S+$/.test(draft.email.trim()),
    signingUp ? draft.password.length >= 6 : draft.password,
  ].map(Boolean);
  const count = done.filter(Boolean).length;
  const ready = count === done.length;
  const name = signingUp ? `${draft.firstName} ${draft.lastName}`.trim() : 'Welcome back';
  const look = LOOKS[mode];

  return (
    <div className="pass" aria-hidden="true">
      <div key={slips} className={`pass__swing${slips ? ' is-slip' : ''}`}>
        <svg className="pass__lace" viewBox="0 0 200 400" preserveAspectRatio="none">
          <path d="M34 0 92 400h16L62 0z" fill="#0f41b4" /><path d="M166 0 108 400H92L138 0z" fill="#1556e8" />
        </svg>
        <span className="pass__clip" />
        <div key={mode} className="pass__card">
          <div className="pass__top"><span className="pass__slot" /><Logo size={21} /></div>
          <svg className="pass__photo" viewBox="38 -6 124 150">
            <rect x="38" y="-6" width="124" height="150" fill={signingUp ? '#ffe6a0' : '#d3e5ff'} />
            <Person {...look} face={notLooking ? 'asleep' : look.face} rating={5} />
          </svg>
          <div className="pass__who">
            <b className={name ? '' : 'is-blank'}>{name || 'Your name'}</b>
            <span className={draft.email ? '' : 'is-blank'}>{draft.email || 'Your email'}</span>
            <div className="pass__dots">{done.map((on, i) => <i key={i} className={on ? 'is-on' : ''} />)}<small>{ready ? 'All set' : `${count} of ${done.length} filled in`}</small></div>
          </div>
          {ready && <BigCheck className="pass__check" />}
        </div>
      </div>
    </div>
  );
}
