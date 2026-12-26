import { Link } from 'react-router-dom';
import { Check } from '@phosphor-icons/react';
import { parseProgress } from '../../shared/lib/forms';

/** What a new account does first. Ticks itself off from real activity and disappears once it's all done. */
export default function FirstSteps({ facilitator, email, todo, completed, results, created }) {
  const rated = completed?.totalSubmitted > 0;
  const gotRated = results?.totalResponses > 0;
  const making = facilitator && !rated && !todo.length && !gotRated;
  const ratingsIn = created.some((f) => parseProgress(f.submissionProgress).done > 0);

  const steps = making
    ? [
      { title: 'Ask your group to sign up', note: 'You can only add people who have an account.', done: created.length > 0 },
      { title: 'Send your first form', note: 'Four short steps. The criteria are ready.', done: created.length > 0, to: '/forms-created/new', link: 'Make a form' },
      { title: 'See the class results', note: 'Averages fill in as your group submits. Only you see them until you release them.', done: ratingsIn, to: '/forms-created', link: 'Open forms' },
    ]
    : [
      { title: 'Get added to a form', note: <>Your teacher or leader adds you by name or by <b>{email}</b>.</>, done: todo.length > 0 || rated || gotRated },
      { title: 'Rate your groupmates', note: 'Ten lines each, one click per line.', done: rated, to: todo.length ? '/pending-evaluations' : null, link: 'See who' },
      { title: 'See how they rated you', note: 'Your averages show up once the results are released.', done: gotRated, to: gotRated ? '/my-results' : null, link: 'My results' },
    ];
  if (steps.every((s) => s.done) || (facilitator && ratingsIn)) return null;
  const now = steps.findIndex((s) => !s.done);

  return (
    <section className="sheet first" aria-labelledby="first-title">
      <h2 id="first-title">Your first steps</h2>
      <ol>
        {steps.map((s, i) => (
          <li key={s.title} className={s.done ? 'is-done' : i === now ? 'is-now' : ''}>
            <span className="first__dot num" aria-hidden="true">{s.done ? <Check size={18} weight="bold" /> : i + 1}</span>
            <div><b>{s.title}</b>{s.done && <span className="sr-only">, done</span>}<p>{s.note}</p>{s.to && <Link to={s.to}>{s.link}</Link>}</div>
          </li>
        ))}
      </ol>
    </section>
  );
}
