import { useCallback } from 'react';
import { Link } from 'react-router-dom';
import { CaretRight } from '@phosphor-icons/react';
import { useAuth } from '../auth/context/AuthContext';
import { getCompletedForms, listPendingEvaluations } from '../evaluation/submission/evaluationSubmissionService';
import { listCreatedEvaluations } from '../evaluation/form/evaluationFormService';
import { getMyResults } from '../evaluation/results/evaluationResultsService';
import { toCommentList, toScoreMap } from '../evaluation/results/scores';
import { AvatarStack, LoadError, Loading, Progress, ScoreChart, ScoreDots, Tag } from '../../shared/components/ui';
import RollNumber from '../../shared/motion/RollNumber';
import { formStatus, groupPending, isFacilitator, parseProgress, ratedCounts } from '../../shared/lib/forms';
import { dueText, isDueSoon, isPast, plural } from '../../shared/lib/format';
import { useLoad } from '../../shared/lib/useLoad';
import Banner from './Banner';
import FirstSteps from './FirstSteps';
import '../evaluation/evaluation.css';
import './DashboardPage.css';

const Head = ({ title, to, link }) => <div className="section-head"><h2>{title}</h2>{to && <Link to={to}>{link}</Link>}</div>;

function Rail({ results, dates }) {
  const comments = toCommentList(results?.comments).slice(0, 3);
  return (
    <aside className="rail">
      <section className="on-blue">
        <h2>Your average</h2>
        {results?.totalResponses ? (
          <div className="rail__score"><b className="num"><RollNumber value={results.overallAverage} /></b><div><ScoreDots value={results.overallAverage} size={18} showNumber={false} /><span className="muted">from {plural(results.totalResponses, 'rating')}</span></div></div>
        ) : <p className="muted">{results?.waiting?.length ? 'Your group has rated you. The results aren’t released yet.' : 'No results yet.'}</p>}
      </section>
      <section className="sheet">
        <h2>Coming up</h2>
        {dates.length ? (
          <ul className="rail__dates">
            {dates.map((d) => (
              <li key={d.key}>
                <span className="day" aria-hidden="true"><small>{new Date(d.deadline).toLocaleDateString('en-US', { month: 'short' })}</small>{new Date(d.deadline).getDate()}</span>
                <span><Link to={d.to}>{d.title}</Link><span className="muted">{d.note}</span><span className="sr-only">, {dueText(d.deadline)}</span></span>
              </li>
            ))}
          </ul>
        ) : <p className="muted">No deadlines.</p>}
      </section>
      {comments.length > 0 && (
        <section className="sheet">
          <h2>What they said</h2>
          <ul className="rail__said">{comments.map((c, i) => <li key={i}>{c.comment}</li>)}</ul>
          <Link to="/my-results">Read all comments</Link>
        </section>
      )}
    </aside>
  );
}

export default function DashboardPage() {
  const { user } = useAuth();
  const facilitator = isFacilitator(user);

  const load = useCallback(async () => {
    const [pending, results, completed, created] = await Promise.all([
      listPendingEvaluations(), getMyResults(), getCompletedForms(), facilitator ? listCreatedEvaluations() : [],
    ]);
    return { todo: groupPending(pending).filter((f) => !isPast(f.deadline)), completed, rated: ratedCounts(completed), results, created };
  }, [facilitator]);
  const { data, failed, loading, reload } = useLoad(load, 'home');

  if (loading) return <Loading rows={8} />;
  if (failed && !data) return <LoadError what="your home page" onRetry={reload} />;

  const { todo, rated, results, completed, created } = data;
  const running = created.map((form) => ({ form, status: formStatus(form) })).filter(({ status }) => status.ready || ['open', 'attention'].includes(status.key))
    .sort((a, b) => !!b.status.ready - !!a.status.ready);
  const dates = [
    ...todo.map((f) => ({ key: `r${f.id}`, deadline: f.deadline, title: f.title, note: `${plural(f.people.length, 'person', 'people')} left to rate`, to: `/evaluate?form=${f.id}` })),
    ...running.filter(({ form }) => !isPast(form.deadline) && !todo.some((t) => t.id === form.id)).map(({ form }) => {
      const p = parseProgress(form.submissionProgress);
      return { key: `f${form.id}`, deadline: form.deadline, title: form.title, note: `${p.done} of ${p.total} ratings in`, to: `/forms-created/${form.id}/results` };
    }),
  ].filter((d) => d.deadline).sort((a, b) => new Date(a.deadline) - new Date(b.deadline)).slice(0, 4);

  return (
    <>
      <Banner name={user?.firstName ?? 'there'} todo={todo} average={results?.overallAverage} isNew={!completed?.totalSubmitted} />
      <FirstSteps facilitator={facilitator} email={user?.email} todo={todo} completed={completed} results={results} created={created} />
      <div className="home">
        <div className="home__main">
          {todo.length > 0 && (
            <section className="sheet">
              <Head title="To rate" to="/pending-evaluations" link={todo.length > 4 ? `See all ${todo.length} forms` : 'See everyone'} />
              <ul className="rows">
                {todo.slice(0, 4).map((f) => (
                  <li key={f.id}>
                    <Link to={`/evaluate?form=${f.id}`} className="rows__link">
                      <span className="rows__title"><b>{f.title}</b><span className={isDueSoon(f.deadline) ? 'due-soon' : 'muted'}>{dueText(f.deadline)}</span></span>
                      <AvatarStack names={f.people.map((p) => p.name)} max={3} />
                      <Progress done={rated[f.id] ?? 0} total={(rated[f.id] ?? 0) + f.people.length} />
                      <CaretRight size={18} weight="bold" aria-hidden="true" />
                    </Link>
                  </li>
                ))}
              </ul>
            </section>
          )}
          {results?.totalResponses > 0 && (
            <section className="sheet"><Head title="How your group rated you" to="/my-results" link="See by form" /><ScoreChart scores={toScoreMap(results.questionAverages)} /></section>
          )}
          {running.length > 0 && (
            <section className="sheet">
              <Head title="Forms you're running" to="/forms-created" link={running.length > 5 ? `See all ${running.length}` : 'See all'} />
              <ul className="rows">
                {running.slice(0, 5).map(({ form, status }) => (
                  <li key={form.id}>
                    <Link to={`/forms-created/${form.id}/results`} className="rows__link">
                      <span className="rows__title"><b>{form.title}</b><span className="muted">{dueText(form.deadline)}</span></span>
                      <Tag tone={status.tone}>{status.label}</Tag>
                      <Progress {...parseProgress(form.submissionProgress)} />
                      <CaretRight size={18} weight="bold" aria-hidden="true" />
                    </Link>
                  </li>
                ))}
              </ul>
            </section>
          )}
        </div>
        <Rail results={results} dates={dates} />
      </div>
    </>
  );
}
