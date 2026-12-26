import { Check } from '@phosphor-icons/react';

/** The steps of a new form. Each one shows what you've answered so far, and takes you back to it. */
export default function FormSteps({ steps, current, onPick }) {
  return (
    <nav className="on-blue steps" aria-label="Steps">
      <ol>
        {steps.map((s, i) => (
          <li key={s.title} className={s.done ? 'is-done' : ''}>
            <button type="button" aria-current={i === current ? 'step' : undefined} onClick={() => onPick(i)}>
              <span className="steps__dot num" aria-hidden="true">{s.done && i !== current ? <Check size={18} weight="bold" /> : i + 1}</span>
              <span className="steps__text"><b>{s.title}</b><small>{s.note}</small></span>
              {s.done && <span className="sr-only">, done</span>}
            </button>
          </li>
        ))}
      </ol>
    </nav>
  );
}
