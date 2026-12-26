import { isPast } from './format';

export const isFacilitator = (user) =>
  !!user?.roles?.some((r) => (typeof r === 'string' ? r : r?.name)?.toUpperCase() === 'FACILITATOR');

/** Who made a form, worded so it can't be mistaken for who gave the ratings. */
export const madeBy = (user, makerId, name) => (makerId && makerId === user?.id ? 'You made this form' : `Form by ${name}`);

/** Ratings are in, but only the person who made the form can see them. */
export const isUnreleased = (form) => form?.resultsReleased === false && form.submissionCount > 0;

/** One reading of a created form's state, shared by every facilitator screen. */
export function formStatus(form) {
  const status = form?.status?.toUpperCase() ?? 'ACTIVE';
  if (status === 'ARCHIVED') return { key: 'archived', label: 'Archived', tone: 'plain' };
  // Once nobody has anything left to rate, what matters is whether the group can see the results
  const finished = form?.submissionCount > 0 && !ratingsLeft(form);
  const outcome = !finished || form.resultsReleased === undefined ? null
    : form.resultsReleased ? { label: 'Released', tone: 'green' } : { label: 'Ready to release', tone: 'yellow', ready: true };
  if (status === 'CLOSED' || isPast(form?.deadline)) {
    if (!form?.submissionCount && !form?.permanentlyClosed) {
      return { key: 'attention', label: 'No responses', tone: 'red', stalled: status === 'CLOSED' };
    }
    return { key: 'closed', label: 'Closed', tone: 'plain', ...outcome };
  }
  if (status === 'NEEDS_ATTENTION') return { key: 'attention', label: 'Due soon, incomplete', tone: 'yellow' };
  return { key: 'open', label: 'Open', tone: 'green', ...outcome };
}

export function parseProgress(progress) {
  const [done = 0, total = 0] = String(progress ?? '0/0').split('/').map(Number);
  return { done, total };
}

/** Ratings a form is still waiting for. None once it has closed, since nobody can add one then. */
export function ratingsLeft(form) {
  const { done, total } = parseProgress(form.submissionProgress);
  return isPast(form.deadline) || form.status?.toUpperCase() === 'CLOSED' ? 0 : total - done;
}

/** Open forms first, soonest deadline on top; closed ones sink to the end. */
const byDeadline = (a, b) => isPast(a.deadline) - isPast(b.deadline) || new Date(a.deadline ?? 8.64e15) - new Date(b.deadline ?? 8.64e15);

/** The pending list arrives as one row per person; group it back into forms. */
export function groupPending(rows = []) {
  const forms = new Map();
  for (const row of rows) {
    if (!forms.has(row.id)) {
      forms.set(row.id, {
        id: row.id, title: row.title, deadline: row.deadline, creatorName: row.creatorName, creatorId: row.creatorId,
        identified: row.evaluationMode === 'IDENTIFIED', archived: row.archived, people: [],
      });
    }
    forms.get(row.id).people.push({ assignmentId: row.assignmentId, name: row.evaluateeName });
  }
  return [...forms.values()].sort(byDeadline);
}

/** How many people were already rated on each form: { evaluationId: count } */
export const ratedCounts = (completed) => Object.fromEntries((completed?.forms ?? []).map((f) => [f.evaluationId, f.evaluatees?.length ?? 0]));
