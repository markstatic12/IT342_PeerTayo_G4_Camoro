import { CRITERIA } from '../../lib/criteria';
import { ScoreDots } from './Rating';

/** Ten criteria with a score each. `scores` maps criteria id -> number. */
export default function CriteriaScores({ scores, digits = 1, compact }) {
  return (
    <dl className={`criteria${compact ? ' criteria--compact' : ''}`}>
      {CRITERIA.map((c) => (
        <div key={c.id} className="criteria__row">
          <dt>{compact ? c.short : c.name}</dt>
          <dd><ScoreDots value={scores?.[c.id]} digits={digits} /></dd>
        </div>
      ))}
    </dl>
  );
}
