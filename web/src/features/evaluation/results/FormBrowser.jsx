import { useState } from 'react';
import { Dialog, SearchBox, Tabs } from '../../../shared/components/ui';
import { madeBy } from '../../../shared/lib/forms';
import { useAuth } from '../../auth/context/AuthContext';
import { formatDate, plural, score } from '../../../shared/lib/format';

const SORTS = {
  newest: () => 0, // the API already sends the latest first
  high: (a, b) => (b.overallAverage ?? 0) - (a.overallAverage ?? 0),
  low: (a, b) => (a.overallAverage ?? 9) - (b.overallAverage ?? 9),
};

/** Every form you have results on, to search and sort when there are too many for a row of cards. */
export default function FormBrowser({ forms, pickedId, onPick, onClose }) {
  const { user } = useAuth();
  const [query, setQuery] = useState('');
  const [sort, setSort] = useState('newest');
  const q = query.trim().toLowerCase();
  const found = forms.filter((f) => `${f.title} ${f.createdByName ?? ''}`.toLowerCase().includes(q)).sort(SORTS[sort]);

  return (
    <Dialog wide title={`Your ${plural(forms.length, 'form')}`} onClose={onClose}>
      <div className="browse__tools">
        <SearchBox value={query} onChange={setQuery} placeholder="Find a form or teacher" />
        <Tabs label="Sort by" value={sort} onChange={setSort} options={[{ value: 'newest', label: 'Newest' }, { value: 'high', label: 'Highest' }, { value: 'low', label: 'Lowest' }]} />
      </div>
      <ul className="browse">
        {found.map((f) => (
          <li key={f.evaluationId}>
            <button type="button" aria-pressed={f.evaluationId === pickedId} onClick={() => { onPick(f.evaluationId); onClose(); }}>
              <span><b>{f.title}</b><small>{[madeBy(user, f.createdById, f.createdByName), f.submittedAt && formatDate(f.submittedAt), plural(f.responses, 'rating')].filter(Boolean).join(', ')}</small></span>
              <b className="num">{score(f.overallAverage)}</b>
            </button>
          </li>
        ))}
      </ul>
      {!found.length && <p role="status">No forms match “{query.trim()}”.</p>}
    </Dialog>
  );
}
