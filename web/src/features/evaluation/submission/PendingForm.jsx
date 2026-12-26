import { CaretRight, Eye, EyeSlash } from '@phosphor-icons/react';
import { Link } from 'react-router-dom';
import { Avatar, FormIcon, More, Progress, Tag } from '../../../shared/components/ui';
import { madeBy } from '../../../shared/lib/forms';
import { useAuth } from '../../auth/context/AuthContext';
import { countdown, daysLeft, dueText, isDueSoon, isPast } from '../../../shared/lib/format';
import { isStarted } from './priority';

/** One form and the people still to be rated on it. */
export default function PendingForm({ form, rated = 0, action }) {
  const { user } = useAuth();
  const closed = isPast(form.deadline);
  return (
    <article className="sheet todo">
      <header>
        <FormIcon id={form.id} size={48} />
        <div>
          <h2>{form.title}</h2>
          {form.deadline && !closed && <Tag tone={daysLeft(form.deadline) <= 1 ? 'red' : isDueSoon(form.deadline) ? 'yellow' : 'plain'}>{countdown(form.deadline)}</Tag>}
          <p className={isDueSoon(form.deadline) ? 'due-soon' : ''}>{dueText(form.deadline)}</p>
          <p className="muted">{madeBy(user, form.creatorId, form.creatorName)}</p>
          <Progress done={rated} total={rated + form.people.length} />
          <p className="muted todo__names">
            {form.identified ? <><Eye size={20} aria-hidden="true" /> Your name shows</> : <><EyeSlash size={20} aria-hidden="true" /> Your name is hidden</>}
          </p>
        </div>
        {action}
      </header>
      <More items={form.people} first={5}>{(people) => <ul>
        {people.map((p) => {
          const who = <><Avatar name={p.name} size={42} /><b>{p.name}</b></>;
          return (
            <li key={p.assignmentId}>
              {closed ? <span className="todo__person">{who}<span className="muted">Not rated</span></span> : (
                <Link className="todo__person" to={`/evaluate?form=${form.id}&person=${p.assignmentId}`} aria-label={`${isStarted(p) ? 'Continue rating' : 'Rate'} ${p.name}`}>{who}<span className="todo__go">{isStarted(p) ? 'Continue' : 'Rate'} <CaretRight size={16} weight="bold" /></span></Link>
              )}
            </li>
          );
        })}
      </ul>}</More>
    </article>
  );
}
