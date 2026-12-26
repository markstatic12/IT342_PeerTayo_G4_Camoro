import { useEffect, useState } from 'react';
import { MagnifyingGlass, Trash } from '@phosphor-icons/react';
import { searchUsers } from '../../user/search/userService';
import { Avatar, Button, Field } from '../../../shared/components/ui';
import { fullName } from '../../../shared/lib/format';

/** One list for the whole group: search to add, then tick who rates and who gets rated. */
export default function PeoplePicker({ people, onChange, error }) {
  const [query, setQuery] = useState('');
  const [found, setFound] = useState({ query: null, users: [] });
  const q = query.trim();

  useEffect(() => {
    if (!q) return undefined;
    let alive = true;
    const timer = setTimeout(() => {
      searchUsers(q).then((users) => alive && setFound({ query: q, users }), () => alive && setFound({ query: q, users: [], failed: true }));
    }, 250);
    return () => { alive = false; clearTimeout(timer); };
  }, [q]);

  const added = new Set(people.map((p) => p.id));
  const add = (u) => {
    onChange([...people, { id: u.id, name: fullName(u), email: u.email, rates: true, rated: true }]);
    setQuery('');
  };
  const toggle = (id, key) => onChange(people.map((p) => (p.id === id ? { ...p, [key]: !p[key] } : p)));
  const options = found.users.filter((u) => !added.has(u.id)).slice(0, 8);
  const ready = q && found.query === q;

  return (
    <div className="picker-box">
      <Field label="Add people" error={error} hint="They need a PeerTayo account. Search by name or email.">
        {(a11y) => (
          <div className="picker-box__search">
            <MagnifyingGlass size={20} aria-hidden="true" />
            <input className="input" type="search" autoComplete="off" value={query} onChange={(e) => setQuery(e.target.value)} {...a11y}
              onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); if (ready && options[0]) add(options[0]); } if (e.key === 'Escape') setQuery(''); }} />
            {q && (
              <ul className="picker-box__found pop">
                {ready && options.map((u) => (
                  <li key={u.id}><button type="button" onClick={() => add(u)}><Avatar name={fullName(u)} size={32} /><span><b>{fullName(u)}</b><span className="muted">{u.email}</span></span></button></li>
                ))}
                {!ready && <li className="picker-box__note" role="status">Searching</li>}
                {ready && options.length === 0 && (
                  <li className="picker-box__note" role="status">{found.failed ? 'Search isn’t working right now. Try again.' : found.users.length ? 'Everyone who matches is already on the list.' : `Nobody matches “${q}”. Check the spelling or ask them to sign up.`}</li>
                )}
              </ul>
            )}
          </div>
        )}
      </Field>
      {people.length > 0 && (
        <table className="group-list">
          <thead><tr><th scope="col">{people.length === 1 ? '1 person' : `${people.length} people`}</th><th scope="col">Rates others</th><th scope="col">Gets rated</th><th><span className="sr-only">Remove</span></th></tr></thead>
          <tbody>
            {people.map((p) => (
              <tr key={p.id}>
                <th scope="row"><Avatar name={p.name} /><span><b>{p.name}</b><span className="muted">{p.email}</span></span></th>
                <td><label><input type="checkbox" checked={p.rates} onChange={() => toggle(p.id, 'rates')} aria-label={`${p.name} rates others`} /></label></td>
                <td><label><input type="checkbox" checked={p.rated} onChange={() => toggle(p.id, 'rated')} aria-label={`${p.name} gets rated`} /></label></td>
                <td><Button variant="quiet" size="sm" aria-label={`Remove ${p.name}`} onClick={() => onChange(people.filter((x) => x.id !== p.id))}><Trash size={20} /></Button></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}
