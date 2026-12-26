import { useState } from 'react';
import { DotsThree, Trash, TrayArrowUp } from '@phosphor-icons/react';
import { archiveCompletedForm, deleteCompletedForm, getCompletedForms, listPendingEvaluations, unarchiveCompletedForm } from './evaluationSubmissionService';
import { Avatar, AvatarStack, Button, ConfirmDialog, Empty, FormIcon, LoadError, Loading, Menu, More, PageHead, ScoreChart, SearchBox, Tabs } from '../../../shared/components/ui';
import { groupPending, madeBy } from '../../../shared/lib/forms';
import { errorMessage, formatDate, isPast, plural, score } from '../../../shared/lib/format';
import { useAuth } from '../../auth/context/AuthContext';
import { useLoad } from '../../../shared/lib/useLoad';
import { useToast } from '../../../shared/toast/toastContext';
import { smooth } from '../../../shared/motion/smooth';
import ArchiveItem from '../ArchiveItem';
import '../evaluation.css';

/** What was submitted, and how many people are still to be rated on each form that's open. */
const loadSubmitted = async () => {
  const [completed, todo] = await Promise.all([getCompletedForms(), listPendingEvaluations()]);
  return { ...completed, left: Object.fromEntries(groupPending(todo).filter((f) => !isPast(f.deadline)).map((f) => [f.id, f.people.length])) };
};

const toScores = (person) => Object.fromEntries((person.criteria ?? []).map((c) => [c.criteriaId, c.rating]));
const mean = (scores) => { const v = Object.values(scores); return v.length ? v.reduce((a, b) => a + b, 0) / v.length : null; };

function Given({ form, menu }) {
  const [personId, setPersonId] = useState(null);
  const person = form.evaluatees.find((p) => p.assignmentId === personId) ?? form.evaluatees[0];
  const scores = toScores(person);
  return (
    <section className="sheet given">
      <header>
        <FormIcon id={form.evaluationId} size={48} />
        <div><h2>{form.title}</h2><p className="muted">Submitted {formatDate(form.submittedAt)}, {form.evaluationMode === 'IDENTIFIED' ? 'with your name' : 'without your name'}</p></div>
        {menu}
      </header>
      <div>
        <More items={form.evaluatees} first={8} step={20}>
          {(people) => (
            <div className="given__people" role="group" aria-label="Who you rated">
              {people.map((p) => (
                <button key={p.assignmentId} type="button" aria-pressed={p === person} onClick={() => setPersonId(p.assignmentId)}>
                  <Avatar name={p.evaluateeName} size={32} /><span>{p.evaluateeName}</span><b className="num">{score(mean(toScores(p)))}</b>
                </button>
              ))}
            </div>
          )}
        </More>
      </div>
      <div className="given__chart"><ScoreChart digits={0} scores={scores} /></div>
      <div className="given__note"><h3>Your comment</h3><p>{person.comment || 'You didn’t leave one.'}</p></div>
    </section>
  );
}

export default function MyCompletedFormsPage() {
  const { user } = useAuth();
  const { data, failed, loading, reload } = useLoad(loadSubmitted, 'submitted');
  const [view, setView] = useState('current');
  const [search, setSearch] = useState('');
  const [pickedId, setPickedId] = useState(null);
  const [deleting, setDeleting] = useState(null);
  const [busy, setBusy] = useState(false);
  const toast = useToast();

  const all = data?.forms ?? [];
  const archivedCount = all.filter((f) => f.archived).length;
  const shown = all.filter((f) => f.archived === (view === 'archived') && f.title.toLowerCase().includes(search.trim().toLowerCase()));

  const picked = shown.find((f) => f.evaluationId === pickedId) ?? shown[0];
  const leftOn = (form) => data?.left[form.evaluationId] ?? 0;

  const run = async (work, message) => {
    setBusy(true);
    try { await work(); toast(message); reload(); } catch (err) { toast(errorMessage(err, 'That didn’t go through. Try again.'), 'error'); }
    setBusy(false);
    setDeleting(null);
  };

  return (
    <>
      <PageHead title="Submitted" sub={data?.totalSubmitted > 0 && `You've submitted ${plural(data.totalSubmitted, 'rating')}. Ratings can't be changed once they're in.`} />
      {all.length > 0 && (
        <div className="toolbar">
          <Tabs label="Show" value={view} onChange={(v) => smooth(() => setView(v))} options={[{ value: 'current', label: 'Submitted', count: all.length - archivedCount }, { value: 'archived', label: 'Archived', count: archivedCount }]} />
          {all.length > 3 && <SearchBox value={search} onChange={setSearch} placeholder="Find a form" />}
        </div>
      )}
      {loading && <Loading />}
      {failed && !data && <LoadError what="your submitted forms" onRetry={reload} />}
      {picked && (
        <div className="split">
          <ul className="picker">
            {shown.map((form) => (
              <li key={form.evaluationId}>
                <button type="button" className="sheet" aria-pressed={form === picked} onClick={() => smooth(() => setPickedId(form.evaluationId))}>
                  <b>{form.title}</b>
                  <span className="muted">{madeBy(user, form.creatorId, form.creatorName)}</span>
                  <AvatarStack names={form.evaluatees.map((p) => p.evaluateeName)} size={26} />
                </button>
              </li>
            ))}
          </ul>
          <Given key={picked.evaluationId} form={picked} menu={(
            <Menu label={`Options for ${picked.title}`} trigger={<DotsThree size={26} weight="bold" />}>
              {(close) => (
                <>
                  {picked.archived
                    ? <button type="button" onClick={() => { close(); run(() => unarchiveCompletedForm(picked.evaluationId), `${picked.title} restored`); }}><TrayArrowUp size={20} /> Restore</button>
                    : <ArchiveItem wait={leftOn(picked) > 0 && `Rate ${plural(leftOn(picked), 'more person', 'more people')} first`}
                      onClick={() => { close(); run(() => archiveCompletedForm(picked.evaluationId), `${picked.title} archived`); }} />}
                  <button type="button" className="is-danger" onClick={() => { close(); setDeleting(picked); }}><Trash size={20} /> Delete my ratings</button>
                </>
              )}
            </Menu>
          )} />
        </div>
      )}
      {data && shown.length === 0 && (
        search ? <p>No forms match “{search}”.</p>
          : view === 'archived' ? <Empty title="No archived forms">Archive old forms to keep this page short.</Empty>
            : <Empty title="Nothing submitted yet" action={<Button to="/pending-evaluations">See who I need to rate</Button>}>After you rate a groupmate, you can look back at what you gave them here.</Empty>
      )}
      {deleting && (
        <ConfirmDialog danger busy={busy} title={`Delete your ratings for ${deleting.title}?`} confirmLabel="Delete ratings"
          body={`This removes what you gave ${plural(deleting.evaluatees.length, 'person', 'people')}, and their averages will change.${leftOn(deleting) || deleting.archived ? '' : ' To clear it from this page only, archive it instead.'} Deleting can’t be undone.`}
          onClose={() => setDeleting(null)} onConfirm={() => run(() => deleteCompletedForm(deleting.evaluationId), 'Your ratings were deleted')} />
      )}
    </>
  );
}
