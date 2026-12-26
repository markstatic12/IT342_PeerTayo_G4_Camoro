import { hasScore, score } from '../../lib/format';
import { LOW_SCORE, SCALE } from '../../lib/criteria';

/** The visible part of a rating radio button. */
export const RatingDot = ({ on, label }) => <span className={`rate-dot${on ? ' is-on' : ''}`} aria-hidden="true">{label}</span>;

/** One criterion as a row of five radio buttons. */
export function RatingInput({ name, legend, value, onChange }) {
  return (
    <div className="rate-input" role="radiogroup" aria-label={legend}>
      {SCALE.map((s) => (
        <label key={s.value} className="rate-input__opt">
          <input type="radio" className="sr-only" name={name} value={s.value} checked={value === s.value}
            onChange={() => onChange(s.value)} aria-label={`${s.value}, ${s.label}`} />
          <RatingDot on={value === s.value} label={s.value} />
        </label>
      ))}
    </div>
  );
}

/** Read-only average: five dots filled up to the score, plus the number itself. */
export function ScoreDots({ value, size = 14, digits = 1, showNumber = true }) {
  const v = hasScore(value) ? Number(value) : 0;
  return (
    <span className="score-dots" role="img" aria-label={v ? `${score(v, digits)} out of 5` : 'No score yet'}>
      <span className="score-dots__row" aria-hidden="true">
        {[0, 1, 2, 3, 4].map((i) => (
          <span key={i} className="score-dots__b" style={{ width: size, height: size }}>
            <span style={{ width: `${Math.max(0, Math.min(1, v - i)) * 100}%` }} />
          </span>
        ))}
      </span>
      {showNumber && <b className={`num${v && v < LOW_SCORE ? ' is-low' : ''}`} aria-hidden="true">{score(v, digits)}</b>}
    </span>
  );
}
