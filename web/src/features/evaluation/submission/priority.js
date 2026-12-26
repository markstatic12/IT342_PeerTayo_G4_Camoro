import { daysLeft, isDueSoon, isPast } from '../../../shared/lib/format';
import { hasDraft } from '../../../shared/lib/useDraft';

const GROUPS = [
  { key: 'soon', title: 'Do these first', test: (f) => isDueSoon(f.deadline) },
  { key: 'week', title: 'Due this week', test: (f) => f.deadline && daysLeft(f.deadline) <= 7 },
  { key: 'later', title: 'Later', test: () => true },
];

/** Forms split by how soon they're due. They arrive soonest first and stay in that order. */
export function byUrgency(forms) {
  const groups = GROUPS.map((g) => ({ ...g, forms: [] }));
  const missed = [];
  for (const form of forms) {
    if (isPast(form.deadline)) missed.push(form);
    else groups.find((g) => g.test(form)).forms.push(form);
  }
  return [...groups, { key: 'missed', title: 'Closed before you finished', forms: missed }].filter((g) => g.forms.length);
}

export const isStarted = (person) => hasDraft(`rate:${person.assignmentId}`);

/** The one rating to do now: the form due first, and on it whoever you already started. */
export function nextUp(forms) {
  const form = forms.find((f) => !isPast(f.deadline));
  if (!form) return null;
  const person = form.people.find(isStarted) ?? form.people[0];
  return { form, person, started: isStarted(person), others: form.people.filter((p) => p !== person) };
}
