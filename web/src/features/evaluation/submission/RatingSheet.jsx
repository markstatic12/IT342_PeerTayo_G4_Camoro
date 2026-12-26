import { CRITERIA, SCALE } from '../../../shared/lib/criteria';
import { RatingInput } from '../../../shared/components/ui';

/** The ten-criteria rating form. `missing` marks unanswered lines after a failed submit. */
export default function RatingSheet({ name, ratings, onRate, missing }) {
  return (
    <div className="rating">
      <div className="rating__scale" aria-hidden="true">
        {SCALE.map((s) => <span key={s.value}>{s.label}</span>)}
      </div>
      <ol>
        {CRITERIA.map((c) => {
          const unanswered = missing && !ratings[c.id];
          return (
            <li key={c.id} id={`${name}-${c.id}`} className={`rating__row${unanswered ? ' is-missing' : ''}`}>
              <span className="rating__num num" aria-hidden="true">{c.id}</span>
              <div>
                <h3>{c.name}</h3>
                <p>{c.desc}</p>
                {unanswered && <p className="rating__need">Choose a number</p>}
              </div>
              <RatingInput name={`${name}-c${c.id}`} legend={c.name} value={ratings[c.id]} onChange={(v) => onRate(c.id, v)} />
            </li>
          );
        })}
      </ol>
    </div>
  );
}
