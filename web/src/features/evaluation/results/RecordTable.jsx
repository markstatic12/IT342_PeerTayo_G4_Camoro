import { CRITERIA, LOW_SCORE } from '../../../shared/lib/criteria';
import { hasScore, score } from '../../../shared/lib/format';
import { Avatar } from '../../../shared/components/ui';
import { CRITERIA_ICONS } from '../../../shared/components/ui/criteriaIcons';

/** A score on a tint that deepens towards 5, so high and low stand out before you read the numbers. */
function Mark({ value, digits }) {
  if (!hasScore(value)) return null;
  const low = value < LOW_SCORE;
  return <span className={`record__mark${low ? ' is-low' : ''}`} style={{ '--t': low ? 1 : (value - LOW_SCORE) / 2 }}>{score(value, digits)}</span>;
}

/**
 * Class-record style grid: one row per person, one column per criterion.
 * rows: [{ key, name, overall, scores: {criteriaId: n}, ratings? }]
 */
export default function RecordTable({ rows, caption, digits = 1, nameHead = 'Name' }) {
  const showRatings = rows.some((r) => r.ratings);
  return (
    <div className={`record${rows.length > 10 ? ' record--long' : ''}`} tabIndex={0} role="region" aria-label={caption}>
      <table>
        <caption className="sr-only">{caption}</caption>
        <thead>
          <tr>
            <th scope="col" className="record__name">{nameHead}</th>
            <th scope="col" className="record__avg">Average</th>
            {CRITERIA.map((c) => {
              const Icon = CRITERIA_ICONS[c.id];
              return <th key={c.id} scope="col" className="record__crit" title={`${c.name}: ${c.desc}`}><Icon size={22} weight="duotone" aria-hidden="true" /><span>{c.tick}</span></th>;
            })}
            {showRatings && <th scope="col" className="record__in">Ratings in</th>}
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.key}>
              <th scope="row" className="record__name"><span><Avatar name={r.name} size={32} />{r.label ?? r.name}</span></th>
              <td className="record__avg num">{hasScore(r.overall) ? <span className={r.overall < LOW_SCORE ? 'is-low' : ''}>{score(r.overall, 2)}</span> : <span className="muted">None</span>}</td>
              {CRITERIA.map((c) => <td key={c.id} className="num"><Mark value={r.scores?.[c.id]} digits={digits} /></td>)}
              {showRatings && <td className="num record__in">{r.ratings}</td>}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
