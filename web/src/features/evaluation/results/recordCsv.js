import { CRITERIA } from '../../../shared/lib/criteria';
import { hasScore } from '../../../shared/lib/format';

/** Quote every cell, and stop spreadsheet apps from running a name that starts like a formula. */
const cell = (value) => {
  const text = String(value ?? '');
  return `"${(/^[=+\-@\t\r]/.test(text) ? `'${text}` : text).replaceAll('"', '""')}"`;
};
const mark = (v) => (hasScore(v) ? Number(v).toFixed(2) : '');

export function downloadRecord(title, rows) {
  const lines = [
    ['Name', 'Average', ...CRITERIA.map((c) => c.name), 'Ratings in'],
    ...rows.map((r) => [r.name, mark(r.overall), ...CRITERIA.map((c) => mark(r.scores[c.id])), r.ratings]),
  ];
  const blob = new Blob(['\uFEFF', lines.map((l) => l.map(cell).join(',')).join('\r\n')], { type: 'text/csv;charset=utf-8' });
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = `${title.replace(/[^\p{L}\p{N}]+/gu, '-').replace(/^-|-$/g, '') || 'results'}.csv`;
  link.click();
  setTimeout(() => URL.revokeObjectURL(link.href), 1000);
}
