import { More } from '../../../shared/components/ui';
import { formatDate } from '../../../shared/lib/format';
import { toCommentList } from './scores';

/** comments: strings, or { evaluatorName, comment, submittedAt } */
export default function Comments({ comments, showNames }) {
  const list = toCommentList(comments);
  if (!list.length) return <p className="muted" style={{ marginTop: 8 }}>No comments were left.</p>;
  return (
    <More items={list} first={6}>
      {(shown) => (
        <ul className="comments">
          {shown.map((c, i) => (
            <li key={i}>
              <p>{c.comment}</p>
              {showNames && c.evaluatorName && <p className="muted">{c.evaluatorName}{c.submittedAt && `, ${formatDate(c.submittedAt)}`}</p>}
            </li>
          ))}
        </ul>
      )}
    </More>
  );
}
