import { useCallback, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, ArrowRight, ClipboardText, Eye, PaperPlaneTilt, UsersThree } from '@phosphor-icons/react';
import { useAuth } from '../../auth/context/AuthContext';
import { createEvaluation, getEvaluation, getEvaluationParticipants, updateEvaluation } from './evaluationFormService';
import { Avatar, AvatarStack, Button, LoadError, Loading, Notice, PageHead, Panel, TextField } from '../../../shared/components/ui';
import { dueText, errorMessage, fullName, isPast, plural, toLocalInput } from '../../../shared/lib/format';
import { useDraft } from '../../../shared/lib/useDraft';
import { useLoad } from '../../../shared/lib/useLoad';
import { useToast } from '../../../shared/toast/toastContext';
import { smooth } from '../../../shared/motion/smooth';
import DeadlineField from './DeadlineField';
import FormSteps from './FormSteps';
import PeoplePicker from './PeoplePicker';
import '../evaluation.css';
import './forms.css';

const BLANK = { title: '', description: '', deadline: '', evaluationMode: 'ANONYMOUS', people: [] };
const MODES = [
  { value: 'ANONYMOUS', label: 'Hide names', desc: 'Nobody sees who gave which rating, but a small group may still guess.' },
  { value: 'IDENTIFIED', label: 'Show names', desc: 'Each rating and comment carries a name.' },
];

/** Which step of a new form each answer belongs to. */
const STEP_OF = { title: 0, description: 0, deadline: 0, people: 1 };
const LAST_STEP = 3;

const countPairs = (people) => people.reduce((n, p) => n + (p.rates ? people.filter((o) => o.rated && o.id !== p.id).length : 0), 0);

function validate(form, isEdit) {
  const errors = {};
  if (!form.title.trim()) errors.title = 'Give the form a title.';
  if (!form.description.trim()) errors.description = 'Tell the group what this is for.';
  if (!form.deadline) errors.deadline = 'Set a deadline.';
  else if (isPast(form.deadline)) errors.deadline = 'Pick a time that hasn’t passed yet.';
  if (!isEdit) {
    if (form.people.length < 2) errors.people = 'Add at least two people.';
    else if (countPairs(form.people) === 0) errors.people = 'Nobody is set to rate anyone else. Tick at least one person in each column.';
  }
  return errors;
}

function PeopleLocked({ participants }) {
  const names = (list) => (list ?? []).map((u) => <li key={u.id}><Avatar name={fullName(u)} size={28} />{fullName(u)}</li>);
  return (
    <div className="locked">
      <p className="muted">The group can&apos;t be changed after a form is sent. To add someone, make a new form.</p>
      <div><h3>Rates others</h3><ul>{names(participants?.evaluators)}</ul></div>
      <div><h3>Gets rated</h3><ul>{names(participants?.evaluatees)}</ul></div>
    </div>
  );
}

function FormEditor({ id, initial, participants }) {
  const { user } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const isEdit = !!id;
  const draft = useDraft(isEdit ? `form:${id}` : `new-form:${user?.id}`, initial);
  const form = draft.value;
  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [saving, setSaving] = useState(false);
  const [step, setStep] = useState(0);
  const [reached, setReached] = useState(0);
  const panel = useRef(null);
  const set = (key, value) => {
    draft.update((d) => ({ ...d, [key]: value }));
    setErrors((e) => ({ ...e, [key]: undefined }));
  };
  const leaveTo = isEdit ? `/forms-created/${id}/results` : '/forms-created';
  const pairs = countPairs(form.people);

  const focusError = () => requestAnimationFrame(() => document.querySelector('.maker [aria-invalid="true"]')?.focus());

  /** Back is always fine. Forward stops at the first step that still needs something. */
  const goTo = (next) => {
    const found = validate(form, isEdit);
    const stuck = Math.min(next, ...Object.keys(found).map((k) => STEP_OF[k]));
    setErrors(stuck < next ? Object.fromEntries(Object.entries(found).filter(([k]) => STEP_OF[k] === stuck)) : {});
    if (stuck === step) { focusError(); return; }
    setApiError('');
    setReached((r) => Math.max(r, stuck));
    smooth(() => setStep(stuck));
    setTimeout(() => {
      if (stuck < next) focusError();
      else panel.current?.focus({ preventScroll: true });
      panel.current?.closest('form').scrollIntoView();
    }, 60);
  };

  const submit = async (e) => {
    e.preventDefault();
    if (!isEdit && step < LAST_STEP) { goTo(step + 1); return; }
    const found = validate(form, isEdit);
    if (!isEdit && Object.keys(found).length) { goTo(LAST_STEP); return; }
    setErrors(found);
    if (Object.keys(found).length) {
      focusError();
      return;
    }
    setSaving(true);
    setApiError('');
    const body = { title: form.title.trim(), description: form.description.trim(), deadline: form.deadline, evaluationMode: form.evaluationMode };
    try {
      if (isEdit) await updateEvaluation(id, body);
      else await createEvaluation({ ...body, evaluatorIds: form.people.filter((p) => p.rates).map((p) => p.id), evaluateeIds: form.people.filter((p) => p.rated).map((p) => p.id) });
      draft.clear();
      toast(isEdit ? 'Changes saved' : `${body.title} sent to the group`);
      navigate(leaveTo);
    } catch (err) {
      setSaving(false);
      setApiError(errorMessage(err, 'The form wasn’t saved. Everything you typed is still here, so try again.'));
    }
  };

  const about = (
    <Panel icon={ClipboardText} title="About the form" sub="What the group sees when it lands in their list.">
      <div className="part__fields">
        <TextField label="Title" maxLength={200} placeholder="Capstone midterm review" value={form.title} onChange={(e) => set('title', e.target.value)} error={errors.title} />
        <TextField label="Instructions" multiline maxLength={4000} placeholder="Rate each member on the work since the last checkpoint." value={form.description} onChange={(e) => set('description', e.target.value)} error={errors.description} />
        <DeadlineField value={form.deadline} onChange={(v) => set('deadline', v)} error={errors.deadline} />
      </div>
    </Panel>
  );
  const group = (
    <Panel icon={UsersThree} tone={3} title="The group" sub={!isEdit && 'Everyone rates everyone else unless you untick them. Nobody rates themselves.'}>
      {isEdit ? <PeopleLocked participants={participants} /> : <PeoplePicker people={form.people} onChange={(v) => set('people', v)} error={errors.people} />}
    </Panel>
  );
  const names = (
    <Panel icon={Eye} tone={4} title="Names" sub={isEdit ? 'You can’t change this after sending.' : 'You can’t change this after you send.'}>
      <fieldset className="modes" disabled={isEdit}>
        <legend className="sr-only">Show or hide the names of people who rate</legend>
        {MODES.map((m) => (
          <label key={m.value}>
            <input type="radio" name="mode" value={m.value} checked={form.evaluationMode === m.value} onChange={() => set('evaluationMode', m.value)} />
            <span><b>{m.label}</b><span className="muted">{m.desc}</span></span>
          </label>
        ))}
      </fieldset>
    </Panel>
  );
  const mode = MODES.find((m) => m.value === form.evaluationMode);
  const raters = form.people.filter((p) => p.rates).length;
  const missing = Object.keys(validate(form, isEdit)).map((k) => STEP_OF[k]);
  const steps = [
    { title: 'About', note: form.title.trim() || 'Title, instructions, deadline' },
    { title: 'The group', note: pairs ? `${plural(form.people.length, 'person', 'people')}, ${plural(pairs, 'rating')}` : 'Who rates who' },
    { title: 'Names', note: reached > 1 ? mode.label : 'Hide or show them' },
    { title: 'Check and send', note: form.deadline ? dueText(form.deadline) : 'One last look' },
  ].map((s, i) => ({ ...s, done: i < reached && !missing.includes(i) }));

  const review = (
    <Panel icon={PaperPlaneTilt} title="Check and send" sub="Everyone who rates hears about it as soon as you send. They see results only after you release them.">
      <dl className="review">
        {[
          ['Title', form.title, 0],
          ['Instructions', form.description, 0],
          ['Deadline', form.deadline && dueText(form.deadline), 0],
          ['The group', <><AvatarStack key="who" names={form.people.map((p) => p.name)} max={8} /> {plural(raters, 'person rates', 'people rate')}, {plural(pairs, 'rating')} in all</>, 1],
          ['Names', `${mode.label}. ${mode.desc}`, 2],
        ].map(([label, answer, at]) => (
          <div key={label}><dt>{label}</dt><dd>{answer}</dd><button type="button" className="text-btn" aria-label={`Change ${label.toLowerCase()}`} onClick={() => goTo(at)}>Change</button></div>
        ))}
      </dl>
    </Panel>
  );

  return (
    <form className="maker" onSubmit={submit} noValidate>
      <PageHead title={isEdit ? 'Edit form' : 'New form'} back={{ to: leaveTo, label: isEdit ? 'Back to results' : 'Back to Forms' }} />
      {draft.restored && (
        <Notice action={<Button variant="secondary" size="sm" onClick={() => { draft.clear(initial); setErrors({}); setStep(0); setReached(0); }}>Start over</Button>}>
          We kept what you had typed earlier.
        </Notice>
      )}

      {isEdit ? (
      <div className="maker__grid">
        <div className="maker__main">{about}{group}{names}</div>
        <aside className="maker__side">
          <section className="on-blue maker__send">
            <div className="maker__sum">
              <b>{form.title.trim() || 'Untitled form'}</b>
              <p>{form.deadline ? dueText(form.deadline) : 'No deadline yet'}</p>
              <p>Ten criteria, 1 to 5</p>
            </div>
            <div className="btn-row">
              <Button className="btn--ghost" onClick={() => { draft.clear(); navigate(leaveTo); }}>Discard</Button>
              <Button type="submit" variant="light" busy={saving}>{saving ? 'Saving' : 'Save changes'}</Button>
            </div>
          </section>
          {apiError && <Notice tone="red">{apiError}</Notice>}
        </aside>
      </div>
      ) : (
        <div className="maker__flow">
          <FormSteps steps={steps} current={step} onPick={goTo} />
          <div className="maker__step" ref={panel} tabIndex={-1}>
            {[about, group, names, review][step]}
            {apiError && <Notice tone="red">{apiError}</Notice>}
            <div className="maker__nav">
              {step > 0
                ? <Button variant="secondary" onClick={() => goTo(step - 1)}><ArrowLeft size={18} weight="bold" /> Back</Button>
                : <Button variant="secondary" onClick={() => { draft.clear(); navigate(leaveTo); }}>Discard</Button>}
              <Button key={step === LAST_STEP ? 'send' : 'next'} type="submit" busy={saving}>
                {step < LAST_STEP ? <>Next <ArrowRight size={18} weight="bold" /></> : (saving ? 'Sending' : 'Send form')}
              </Button>
            </div>
          </div>
        </div>
      )}
    </form>
  );
}

export default function CreateEvaluationPage() {
  const { id } = useParams();
  const load = useCallback(async () => {
    if (!id) return { initial: BLANK };
    const [form, participants] = await Promise.all([getEvaluation(id), getEvaluationParticipants(id)]);
    return {
      participants,
      initial: { ...BLANK, title: form.title ?? '', description: form.description ?? '', deadline: form.deadline ? toLocalInput(form.deadline) : '', evaluationMode: form.evaluationMode ?? 'ANONYMOUS' },
    };
  }, [id]);
  const { data, failed, loading, reload } = useLoad(load);

  if (loading) return <Loading rows={8} />;
  if (failed && !data) return <LoadError what="this form" onRetry={reload} />;
  return <FormEditor id={id} {...data} />;
}
