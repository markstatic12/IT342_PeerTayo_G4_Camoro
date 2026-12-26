import { useEffect, useState } from 'react';
import { useAuth } from '../../auth/context/AuthContext';
import { Link, useSearchParams } from 'react-router-dom';
import { ArrowLeft, CheckCircle } from '@phosphor-icons/react';
import { getCompletedForms, listPendingEvaluations, submitEvaluation } from './evaluationSubmissionService';
import { Avatar, Button, Empty, LoadError, Loading, Progress, TextField } from '../../../shared/components/ui';
import { CRITERIA, MAX_COMMENT } from '../../../shared/lib/criteria';
import { groupPending, ratedCounts } from '../../../shared/lib/forms';
import { dueText, errorMessage, isPast } from '../../../shared/lib/format';
import { useDraft } from '../../../shared/lib/useDraft';
import { useLoad } from '../../../shared/lib/useLoad';
import { useToast } from '../../../shared/toast/toastContext';
import GuideButton from '../../../shared/guide/GuideButton';
import RatingSheet from './RatingSheet';
import '../../../shared/layouts/AppLayout.css';
import '../../../shared/guide/guide.css';
import '../evaluation.css';

const BLANK = { ratings: {}, comment: '' };
const loadAll = async () => {
  const [pending, archived, completed] = await Promise.all([listPendingEvaluations(), listPendingEvaluations({ archived: true }), getCompletedForms()]);
  return { forms: groupPending([...pending, ...archived]), rated: ratedCounts(completed) };
};

function PersonSheet({ form, person, onSubmitted }) {
  const draft = useDraft(`rate:${person.assignmentId}`, BLANK);
  const { ratings, comment } = draft.value;
  const [tried, setTried] = useState(false);
  const [saving, setSaving] = useState(false);
  const toast = useToast();
  const answered = CRITERIA.filter((c) => ratings[c.id]).length;
  const complete = answered === CRITERIA.length;
  const allSame = complete && new Set(Object.values(ratings)).size === 1;

  const submit = async () => {
    if (!complete) {
      setTried(true);
      const first = CRITERIA.find((c) => !ratings[c.id]);
      const row = document.getElementById(`sheet-${first.id}`);
      row?.scrollIntoView({ block: 'center', behavior: 'smooth' });
      row?.querySelector('input')?.focus({ preventScroll: true });
      return;
    }
    setSaving(true);
    try {
      await submitEvaluation(person.assignmentId, {
        responses: CRITERIA.map((c) => ({ criteriaId: c.id, rating: ratings[c.id] })),
        comment: comment.trim() || undefined,
      });
      draft.clear();
      onSubmitted(person);
    } catch (err) {
      setSaving(false);
      toast(errorMessage(err, 'Your ratings weren’t sent. They’re still here, so try again.'), 'error');
    }
  };

  return (
    <div className="rate__sheet">
      <div className="rate__head">
        <Avatar name={person.name} size={50} />
        <div>
          <h1>{person.name}</h1>
          <p>{form.identified ? 'Your name will show next to these ratings.' : 'Your name won’t show next to these ratings.'}</p>
        </div>
      </div>
      <div className="sheet rate__criteria scrolls">
        <RatingSheet name="sheet" ratings={ratings} missing={tried}
          onRate={(id, v) => draft.update((d) => ({ ...d, ratings: { ...d.ratings, [id]: v } }))} />
      </div>
      <div className="rate__side">
        <div className="sheet rate__comment">
          <TextField multiline optional label={`Anything you want to tell ${person.name.split(' ')[0]}?`} maxLength={MAX_COMMENT}
            hint={comment.length > MAX_COMMENT - 200 ? `${MAX_COMMENT - comment.length} characters left` : 'One thing they did well and one thing to work on is plenty.'}
            value={comment} onChange={(e) => { const text = e.target.value; draft.update((d) => ({ ...d, comment: text })); }} />
        </div>
        <div className="on-blue rate__submit">
          <p>
            {!complete && <><b className="num">{answered} of {CRITERIA.length}</b> answered</>}
            {complete && (allSame ? 'You gave the same mark on every line. Check that’s what you mean.' : 'You can’t change this after you submit.')}
          </p>
          <span className="progress__track" aria-hidden="true"><span style={{ width: `${answered * 10}%` }} /></span>
          <Button variant="light" busy={saving} onClick={submit}>{saving ? 'Submitting' : 'Submit'}</Button>
        </div>
      </div>
    </div>
  );
}

export default function EvaluateFormPage() {
  const { user } = useAuth();
  const [params, setParams] = useSearchParams();
  const { data, failed, loading, reload } = useLoad(loadAll, 'evaluate');
  const [done, setDone] = useState([]);
  const toast = useToast();

  const { forms, rated } = data ?? { forms: [], rated: {} };
  const form = forms.find((f) => String(f.id) === params.get('form'));
  const left = form?.people.filter((p) => !done.includes(p.assignmentId)) ?? [];
  const current = left.find((p) => String(p.assignmentId) === params.get('person')) ?? left[0];

  useEffect(() => {
    document.querySelector('.roster [aria-current]')?.scrollIntoView({ block: 'nearest', inline: 'center' });
    window.scrollTo(0, 0);
  }, [current?.assignmentId]);

  const pick = (person) => setParams({ form: form.id, person: person.assignmentId }, { replace: true });
  const submitted = (person) => {
    setDone((d) => [...d, person.assignmentId]);
    toast(`Ratings for ${person.name} submitted`);
  };

  const open = form && !isPast(form.deadline);
  const before = rated[form?.id] ?? 0;

  return (
    <div className="app app--rate">
      <aside className="side">
        <div className="side__top"><Link to="/pending-evaluations" className="side__back"><ArrowLeft size={18} weight="bold" /> To rate</Link>{open && <GuideButton />}</div>
        {form && (
          <div className="side__form">
            <b>{form.title}</b>
            <span>{dueText(form.deadline)}</span>
            <span className="on-blue"><Progress done={before + done.length} total={before + form.people.length} /></span>
          </div>
        )}
        {open && (
          <ul className="roster">
            {form.people.map((p) => {
              const isDone = done.includes(p.assignmentId);
              return (
                <li key={p.assignmentId}>
                  <button type="button" disabled={isDone} aria-current={p === current || undefined} onClick={() => pick(p)}>
                    <Avatar name={p.name} size={36} />
                    <span><b>{p.name}</b><small>{isDone ? 'Submitted' : p === current ? 'Rating now' : 'Not rated yet'}</small></span>
                    {isDone && <CheckCircle size={22} weight="fill" aria-hidden="true" />}
                  </button>
                </li>
              );
            })}
          </ul>
        )}
      </aside>
      <main className="app__body">
        {loading && <div className="rate__done"><Loading rows={8} /></div>}
        {failed && !data && <div className="rate__done"><LoadError what="this form" onRetry={reload} /></div>}
        {data && !form && (
          <div className="rate__done"><Empty title="There's nothing left to rate here" action={<Button to="/pending-evaluations">Back to To rate</Button>}>
            You may have already submitted this form, or it was closed.
          </Empty></div>
        )}
        {form && !open && (
          <div className="rate__done"><Empty title="This form has closed" action={<Button to="/pending-evaluations">Back to To rate</Button>}>
            {form.title} stopped taking ratings. {form.creatorId === user?.id ? 'You made it, so you can extend the deadline from Forms.' : `Ask ${form.creatorName} if you need more time.`}
          </Empty></div>
        )}
        {open && !current && (
          <div className="rate__done"><Empty done title={`That's everyone for ${form.title}`} action={(
            <div className="btn-row"><Button to="/dashboard">Go to Home</Button><Button to="/completed" variant="secondary">Review what I submitted</Button></div>
          )}>Your groupmates see their averages once the results are released.</Empty></div>
        )}
        {open && current && <PersonSheet key={current.assignmentId} form={form} person={current} onSubmitted={submitted} />}
      </main>
    </div>
  );
}
