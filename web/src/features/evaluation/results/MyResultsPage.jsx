import { useState } from 'react';
import { archiveMyResult, getMyResults, unarchiveMyResult } from './evaluationResultsService';
import { ChartBar, ListMagnifyingGlass } from '@phosphor-icons/react';
import { Button, Empty, FormIcon, LoadError, Loading, Notice, PageHead, Tabs } from '../../../shared/components/ui';
import { madeBy } from '../../../shared/lib/forms';
import { useAuth } from '../../auth/context/AuthContext';
import { plural, score } from '../../../shared/lib/format';
import { useLoad } from '../../../shared/lib/useLoad';
import { useToast } from '../../../shared/toast/toastContext';
import FormBrowser from './FormBrowser';
import ResultView from './ResultView';
import { toScoreMap } from './scores';
import '../evaluation.css';

/** More forms than this and the row of cards becomes the latest few plus a way to browse the rest. */
const FEW = 3;

const notOut = (forms, many) => (forms.length === 1 ? `${forms[0].title} isn’t out yet` : `${forms.length} ${many} aren’t out yet`);

/** Forms with ratings about you that nobody has released. If you made one, you're the one everyone is waiting for. */
function Waiting({ forms, userId }) {
  const mine = forms.filter((f) => f.createdById === userId);
  const others = forms.filter((f) => f.createdById !== userId);
  return (
    <div className="release">
      {mine.length > 0 && (
        <Notice tone="blue" title={notOut(mine, 'of your forms')} action={<Button to={mine.length === 1 ? `/forms-created/${mine[0].evaluationId}/results` : '/forms-created'}>See and release</Button>}>
          You made {mine.length === 1 ? 'this form' : 'them'}, so you decide when everyone sees the results.
        </Notice>
      )}
      {others.length > 0 && <Notice tone="blue" title={notOut(others, 'forms')}>Your groupmates have rated you. We’ll notify you when the results are released.</Notice>}
    </div>
  );
}

export default function MyResultsPage() {
  const { user } = useAuth();
  const { data, failed, loading, reload } = useLoad(getMyResults, 'my-results');
  const [view, setView] = useState('current');
  const [pickedId, setPickedId] = useState('all');
  const [browsing, setBrowsing] = useState(false);
  const toast = useToast();

  const forms = data?.evaluations ?? [];
  const archived = forms.filter((f) => f.archived);
  const listed = view === 'archived' ? archived : forms.filter((f) => !f.archived);
  const picked = listed.find((f) => f.evaluationId === pickedId) ?? (view === 'archived' || listed.length === 1 ? listed[0] : null);
  const overall = { title: 'All forms together', overallAverage: data?.overallAverage, responses: data?.totalResponses, criteriaAverages: data?.questionAverages, comments: data?.comments };
  const shown = picked ?? (view === 'current' && listed.length > 0 ? overall : null);
  const many = listed.length > FEW;
  const latest = listed.slice(0, view === 'archived' ? FEW : FEW - 1);
  const cards = !many ? listed : picked && !latest.includes(picked) ? [picked, ...latest.slice(0, -1)] : latest;
  const hasResults = data?.totalResponses > 0;
  const waiting = data?.waiting ?? [];

  const archive = async () => {
    try {
      await (picked.archived ? unarchiveMyResult : archiveMyResult)(picked.evaluationId);
      toast(picked.archived ? `${picked.title} restored` : `${picked.title} archived`);
      setPickedId('all');
      reload();
    } catch { toast('That didn’t go through. Try again.', 'error'); }
  };

  return (
    <>
      <PageHead title="My results" sub="How your groupmates rated you" />
      {loading && <Loading rows={8} />}
      {failed && !data && <LoadError what="your results" onRetry={reload} />}
      {((data && !hasResults) || (!loading && !failed && !data)) && (
        waiting.length === 0 && <Empty title="No ratings yet">After your groupmates rate you, your averages show up here once the results are released.</Empty>
      )}
      {waiting.length > 0 && <Waiting forms={waiting} userId={user?.id} />}
      {hasResults && (
        <>
          {archived.length > 0 && (
            <div className="toolbar"><Tabs label="Show" value={view} onChange={(v) => { setView(v); setPickedId('all'); }}
              options={[{ value: 'current', label: 'Current', count: forms.length - archived.length }, { value: 'archived', label: 'Archived', count: archived.length }]} /></div>
          )}
          {listed.length === 0 && <Empty title={view === 'archived' ? 'No archived results' : 'All your results are archived'}>Open the other tab to see the rest.</Empty>}
          {shown && listed.length > 1 && (
            <div className={`choices${many ? ' choices--many' : ''}`} role="group" aria-label="Choose a form">
              {[...(view === 'current' ? [{ ...overall, title: 'All forms', evaluationId: 'all' }] : []), ...cards].map((f) => (
                <button key={f.evaluationId} type="button" className="sheet" aria-pressed={(picked?.evaluationId ?? 'all') === f.evaluationId} onClick={() => setPickedId(f.evaluationId)}>
                  {f.evaluationId === 'all' ? <span className="form-icon choices__all" aria-hidden="true"><ChartBar size={22} weight="fill" /></span> : <FormIcon id={f.evaluationId} size={40} />}
                  <span><b>{f.title}</b><small>{plural(f.responses, 'rating')}</small></span>
                  <b className="num">{score(f.overallAverage)}</b>
                </button>
              ))}
              {many && (
                <button type="button" className="sheet choices__browse" aria-haspopup="dialog" onClick={() => setBrowsing(true)}>
                  <span className="form-icon" aria-hidden="true"><ListMagnifyingGlass size={24} weight="bold" /></span>
                  <span><b>See all {listed.length} forms</b><small>Search or sort them</small></span>
                </button>
              )}
            </div>
          )}
          {browsing && <FormBrowser forms={listed} pickedId={picked?.evaluationId} onPick={setPickedId} onClose={() => setBrowsing(false)} />}
          {shown && (
            <ResultView title={shown.title} by={picked ? madeBy(user, picked.createdById, picked.createdByName) : plural(listed.length, 'form')} average={shown.overallAverage} count={shown.responses}
              scores={toScoreMap(shown.criteriaAverages)} comments={shown.comments} showNames={shown.evaluationMode === 'IDENTIFIED'}
              action={picked && <Button variant="light" size="sm" onClick={archive}>{picked.archived ? 'Restore' : 'Archive'}</Button>} />
          )}
        </>
      )}
    </>
  );
}
