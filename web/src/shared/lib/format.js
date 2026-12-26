const DAY = 86_400_000;

export const plural = (n, one, many = `${one}s`) => `${n} ${n === 1 ? one : many}`;

export const fullName = (u) => [u?.firstName, u?.lastName].filter(Boolean).join(' ');

export function initials(name = '') {
  const words = name.split(' ').filter(Boolean);
  if (words.length === 0) return '?';
  return (words[0][0] + (words.length > 1 ? words[words.length - 1][0] : '')).toUpperCase();
}

export function formatDate(iso) {
  if (!iso) return 'No date';
  return new Date(iso).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
}

export function formatDateTime(iso) {
  if (!iso) return 'No date';
  return new Date(iso).toLocaleString('en-US', {
    month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit',
  });
}

export const isPast = (iso) => !!iso && new Date(iso).getTime() <= Date.now();

export const isDueSoon = (iso) => {
  if (!iso) return false;
  const left = new Date(iso).getTime() - Date.now();
  return left > 0 && left <= 3 * DAY;
};

/** Whole days until a date, counted by the calendar: today is 0, tomorrow is 1. */
export function daysLeft(iso) {
  const midnight = new Date();
  midnight.setHours(0, 0, 0, 0);
  return Math.floor((new Date(iso).getTime() - midnight.getTime()) / DAY);
}

export const countdown = (iso) => ['Last day', '1 day left'][daysLeft(iso)] ?? `${daysLeft(iso)} days left`;

/** "Due today, 11:59 PM", "Due tomorrow, ...", "Due Jan 2, ...", "Closed Jan 2, ..." */
export function dueText(iso) {
  if (!iso) return 'No deadline';
  const due = new Date(iso);
  if (isPast(iso)) return `Closed ${formatDateTime(iso)}`;
  const days = daysLeft(iso);
  const time = due.toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' });
  if (days === 0) return `Due today, ${time}`;
  if (days === 1) return `Due tomorrow, ${time}`;
  return `Due ${formatDateTime(iso)}`;
}

export function timeAgo(iso) {
  if (!iso) return '';
  const mins = Math.max(0, Math.round((Date.now() - new Date(iso).getTime()) / 60_000));
  if (mins < 1) return 'just now';
  if (mins < 60) return `${mins} min ago`;
  if (mins < 1440) return `${Math.floor(mins / 60)} hr ago`;
  return formatDate(iso);
}

/** Date -> "YYYY-MM-DDTHH:mm" in local time, for datetime-local inputs and the API. */
export function toLocalInput(date) {
  const d = new Date(date);
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

export const hasScore = (v) => Number.isFinite(Number(v)) && Number(v) > 0;
export const score = (v, digits = 1) => (hasScore(v) ? Number(v).toFixed(digits) : 'n/a');

export const errorMessage = (err, fallback) => {
  const error = err?.response?.data?.error;
  if (!error || err.response.status >= 500) return fallback;
  if (error.details && typeof error.details === 'object') return Object.values(error.details)[0] ?? fallback;
  return error.message ?? fallback;
};
