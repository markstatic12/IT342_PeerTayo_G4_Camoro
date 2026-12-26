import { DateTimePicker, Field } from '../../../shared/components/ui';
import { toLocalInput } from '../../../shared/lib/format';

const PRESETS = [{ label: '3 days', days: 3 }, { label: '1 week', days: 7 }, { label: '2 weeks', days: 14 }];

const endOfDay = (days) => {
  const d = new Date();
  d.setDate(d.getDate() + days);
  d.setHours(23, 59, 0, 0);
  return toLocalInput(d);
};

export default function DeadlineField({ value, onChange, error, label = 'Deadline' }) {
  return (
    <div className="deadline">
      <Field label={label} error={error} hint="Ratings close at this time.">
        {(a11y) => <DateTimePicker value={value} onChange={onChange} {...a11y} />}
      </Field>
      <div className="deadline__presets" role="group" aria-label="Quick deadlines">
        {PRESETS.map((p) => (
          <button key={p.days} type="button" aria-pressed={value === endOfDay(p.days)} onClick={() => onChange(endOfDay(p.days))}>{p.label}</button>
        ))}
      </div>
    </div>
  );
}
