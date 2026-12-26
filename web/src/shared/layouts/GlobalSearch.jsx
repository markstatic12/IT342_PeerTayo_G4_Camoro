import { useId, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { MagnifyingGlass } from '@phosphor-icons/react';
import { useAuth } from '../../features/auth/context/AuthContext';
import { listCreatedEvaluations } from '../../features/evaluation/form/evaluationFormService';
import { getMyResults } from '../../features/evaluation/results/evaluationResultsService';
import { getCompletedForms, listPendingEvaluations } from '../../features/evaluation/submission/evaluationSubmissionService';
import { Avatar, FormIcon } from '../components/ui';
import { groupPending, isFacilitator } from '../lib/forms';
import { isPast } from '../lib/format';

/** Everything this person can open, flattened into one list. A source that fails is left out. */
async function loadEntries(facilitator) {
  const [pending, completed, results, created] = await Promise.all([
    listPendingEvaluations().catch(() => []), getCompletedForms().catch(() => null), getMyResults().catch(() => null),
    facilitator ? listCreatedEvaluations().catch(() => []) : [],
  ]);
  const open = groupPending(pending).filter((f) => !isPast(f.deadline));
  return [
    ...open.map((f) => ({ id: f.id, label: f.title, kind: 'To rate', to: `/evaluate?form=${f.id}` })),
    ...open.flatMap((f) => f.people.map((p) => ({ person: p.name, label: p.name, kind: `Rate on ${f.title}`, to: `/evaluate?form=${f.id}&person=${p.assignmentId}` }))),
    ...created.map((f) => ({ id: f.id, label: f.title, kind: 'Group results', to: `/forms-created/${f.id}/results` })),
    ...(results?.evaluations ?? []).map((f) => ({ id: f.evaluationId, label: f.title, kind: 'My results', to: '/my-results' })),
    ...(completed?.forms ?? []).map((f) => ({ id: f.evaluationId, label: f.title, kind: 'Submitted', to: '/completed' })),
  ];
}

export default function GlobalSearch() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const listId = useId();
  const input = useRef(null);
  const [entries, setEntries] = useState(null);
  const [query, setQuery] = useState('');
  const [open, setOpen] = useState(false);
  const [at, setAt] = useState(0);

  const q = query.trim().toLowerCase();
  const matches = q ? (entries ?? []).filter((e) => e.label.toLowerCase().includes(q)) : [];
  const found = matches.slice(0, 7);
  const showing = open && !!q;

  const refresh = () => loadEntries(isFacilitator(user)).then(setEntries);
  const go = (entry) => {
    setQuery('');
    setOpen(false);
    input.current?.blur();
    navigate(entry.to);
  };
  const onKeyDown = (e) => {
    if (e.key === 'Escape') { setQuery(''); setOpen(false); }
    if (!found.length) return;
    if (e.key === 'ArrowDown') { e.preventDefault(); setAt((i) => (i + 1) % found.length); }
    if (e.key === 'ArrowUp') { e.preventDefault(); setAt((i) => (i - 1 + found.length) % found.length); }
    if (e.key === 'Enter') { e.preventDefault(); go(found[at] ?? found[0]); }
  };

  return (
    <div className="find" onBlur={(e) => { if (!e.currentTarget.contains(e.relatedTarget)) setOpen(false); }}>
      <MagnifyingGlass size={20} aria-hidden="true" />
      <input ref={input} type="text" role="combobox" autoComplete="off" placeholder="Search forms and groupmates" aria-label="Search forms and groupmates"
        aria-expanded={showing} aria-controls={listId} aria-activedescendant={showing && found.length ? `${listId}-${at}` : undefined}
        value={query} onKeyDown={onKeyDown}
        onFocus={() => { setOpen(true); refresh(); }}
        onChange={(e) => { if (!entries) refresh(); setQuery(e.target.value); setAt(0); setOpen(true); }} />
      {showing && (
        <div className="find__panel pop">
          <ul id={listId} role="listbox" aria-label="Matches">
            {found.map((e, i) => (
              <li key={`${e.kind}-${e.to}-${i}`} id={`${listId}-${i}`} role="option" aria-selected={i === at}
                onMouseEnter={() => setAt(i)} onMouseDown={(ev) => { ev.preventDefault(); go(e); }}>
                {e.person ? <Avatar name={e.person} size={34} /> : <FormIcon id={e.id} size={34} />}
                <span><b>{e.label}</b><span className="muted">{e.kind}</span></span>
              </li>
            ))}
          </ul>
          {matches.length > found.length && <p>{matches.length - found.length} more. Keep typing to narrow it down.</p>}
          {!found.length && <p role="status">{entries ? `Nothing matches “${query.trim()}”.` : 'Searching'}</p>}
        </div>
      )}
    </div>
  );
}
