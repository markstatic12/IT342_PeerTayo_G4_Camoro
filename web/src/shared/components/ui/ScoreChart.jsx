import { CRITERIA, LOW_SCORE } from '../../lib/criteria';
import { hasScore, score } from '../../lib/format';

/** Ten criteria as bars on the 5-point scale. Every value is written out; narrow spaces turn the bars sideways. */
export default function ScoreChart({ scores, digits = 1 }) {
  return (
    <div className="chart">
      <ul className="chart__plot">
        {CRITERIA.map((c, i) => {
          const v = hasScore(scores?.[c.id]) ? Number(scores[c.id]) : 0;
          return (
            <li key={c.id} className={v && v < LOW_SCORE ? 'is-low' : ''} style={{ '--v': v / 5, '--i': i }}>
              <span className="sr-only">{c.name}: {v ? `${score(v, digits)} out of 5` : 'no score yet'}</span>
              <span className="chart__track" aria-hidden="true"><span className="chart__bar" /><b className="num">{v ? score(v, digits) : ''}</b></span>
              <span className="chart__name" aria-hidden="true">{c.tick}</span>
              <span className="chart__tip" aria-hidden="true"><b>{c.name}</b>{c.desc}</span>
            </li>
          );
        })}
      </ul>
    </div>
  );
}
