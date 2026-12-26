import { useState } from 'react';
import { archiveEvaluation, deleteEvaluation, releaseResults } from './evaluationFormService';
import { closePermanently, extendDeadline } from '../results/evaluationResultsService';
import { Button, ConfirmDialog, Dialog } from '../../../shared/components/ui';
import { isUnreleased, ratingsLeft } from '../../../shared/lib/forms';
import { errorMessage, isPast, plural } from '../../../shared/lib/format';
import { useToast } from '../../../shared/toast/toastContext';
import DeadlineField from './DeadlineField';

/** The dialogs behind Release, Extend, Close, Archive and Delete. `action` is { kind, form }. */
export default function FormActions({ action, onClose, onDone }) {
  const { kind, form } = action;
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const [deadline, setDeadline] = useState('');
  const [error, setError] = useState('');

  const run = async (work, message) => {
    setBusy(true);
    try {
      await work();
      toast(message);
      onClose();
      onDone(kind);
    } catch (err) {
      setBusy(false);
      toast(errorMessage(err, 'That didn’t go through. Try again.'), 'error');
    }
  };

  if (kind === 'extend') {
    const save = () => {
      if (!deadline || isPast(deadline)) { setError('Pick a time that hasn’t passed yet.'); return; }
      run(() => extendDeadline(form.id, new Date(deadline).toISOString()), 'Deadline extended. We told everyone who still has ratings to do.');
    };
    return (
      <Dialog title="Extend the deadline" onClose={onClose} footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button busy={busy} onClick={save}>Extend</Button></>}>
        <DeadlineField label="New deadline" value={deadline} error={error} onChange={(v) => { setDeadline(v); setError(''); }} />
      </Dialog>
    );
  }
  if (kind === 'close') {
    return <ConfirmDialog title={`Close ${form.title} for good?`} confirmLabel="Close form" busy={busy} onClose={onClose}
      body="Nobody submitted a rating, so there won't be any results. Choose Extend instead if the group needs more time."
      onConfirm={() => run(() => closePermanently(form.id), `${form.title} closed`)} />;
  }
  if (kind === 'release') {
    const left = ratingsLeft(form);
    return <ConfirmDialog title={`Release results for ${form.title}?`} confirmLabel="Release results" busy={busy} onClose={onClose}
      body={`Everyone who was rated gets notified and can see their averages and comments.${left ? ` ${plural(left, 'rating')} ${left === 1 ? 'is' : 'are'} still to come, and new ones will show up as they’re submitted.` : ''} You can’t hide the results again.`}
      onConfirm={() => run(() => releaseResults(form.id), 'Results released. We told everyone who was rated.')} />;
  }
  if (kind === 'archive') {
    return <ConfirmDialog title={`Archive ${form.title}?`} confirmLabel="Archive" busy={busy} onClose={onClose}
      body={`It moves to the Archived tab and you can still open its results. It can't be moved back.${isUnreleased(form) ? ' Your group hasn’t seen these results yet, but you can still release them later.' : ''}`}
      onConfirm={() => run(() => archiveEvaluation(form), `${form.title} archived`)} />;
  }
  return <ConfirmDialog danger title={`Delete ${form.title}?`} confirmLabel="Delete form" busy={busy} onClose={onClose}
    body="The form and its results disappear for you and the whole group. This can't be undone."
    onConfirm={() => run(() => deleteEvaluation(form.id), `${form.title} deleted`)} />;
}
