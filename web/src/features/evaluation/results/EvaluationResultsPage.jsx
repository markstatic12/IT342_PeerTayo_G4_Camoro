import { useCallback, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { DownloadSimple } from '@phosphor-icons/react';
import { listCreatedEvaluations } from '../form/evaluationFormService';
import { getEvaluationResults } from './evaluationResultsService';
import FormActions from '../form/FormActions';
import { Button, Empty, FormIcon, LoadError, Loading, Notice, PageHead, Progress, ScoreDots, SearchBox, Tabs, Tag } from '../../../shared/components/ui';
import { formStatus, isUnreleased, parseProgress, ratingsLeft } from '../../../shared/lib/forms';
import { CRITERIA } from '../../../shared/lib/criteria';
import { dueText, hasScore, plural } from '../../../shared/lib/format';
import { useLoad } from '../../../shared/lib/useLoad';
import { smooth } from '../../../shared/motion/smooth';
import RollNumber from '../../../shared/motion/RollNumber';
import RecordTable from './RecordTable';
import { downloadRecord } from './recordCsv';
import { toScoreMap } from './scores';
import '../evaluation.css';
import '../form/forms.css';

const SORTS = {
  name: (a, b) => a.name.localeCompare(b.name),
  high: (a, b) => (b.overall ?? 0) - (a.overall ?? 0),
  low: (a, b) => (a.overall || 9) - (b.overall || 9),
};

const mean = (values) => (values.length ? values.reduce((a, b) => a + b, 0) / values.length : null);

export default function EvaluationResultsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [sort, setSort] = useState('name');
  const [search, setSearch] = useState('');
  const [action, setAction] = useState(null);

  const load = useCallback(async () => {
    const [results, created] = await Promise.all([getEvaluationResults(id), listCreatedEvaluations()]);
    return { results, form: created.find((f) => String(f.id) === id) };
  }, [id]);
  const { data, failed, loading, reload } = useLoad(load, `class-${id}`);

  const back = { to: '/forms-created', label: 'Back to Forms' };
  if (loading) return <Loading rows={7} />;
  if (failed && !data) return <><PageHead title="Results" back={back} /><LoadError what="these results" onRetry={reload} /></>;

  const form = data.form ?? { id, title: 'Results' };
  const status = formStatus(form);
  const progress = parseProgress(form.submissionProgress);
  const unreleased = isUnreleased(form);
  const left = ratingsLeft(form);
  const live = status.key === 'open' || status.key === 'attention';
  const rows = (data.results?.evaluatees ?? []).map((p) => ({
    key: p.userId,
    name: p.evaluateeName,
    label: <Link to={`/forms-created/${id}/evaluatee/${p.userId}`}>{p.evaluateeName}</Link>,
    overall: p.overallAverage,
    scores: toScoreMap(p.criteriaAverages),
    ratings: `${p.submittedResponses ?? 0} of ${p.totalResponses ?? 0}`,
  })).sort(SORTS[sort]);

  const found = rows.filter((r) => r.name.toLowerCase().includes(search.trim().toLowerCase()));

  const groupAverage = mean(rows.map((r) => Number(r.overall)).filter(hasScore));
  const byCriterion = CRITERIA.map((c) => ({ name: c.short, average: mean(rows.map((r) => Number(r.scores[c.id])).filter(hasScore)) }))
    .filter((c) => c.average).sort((a, b) => b.average - a.average);

  const best = byCriterion[0];
  const worst = byCriterion.at(-1);
  const level = best && best.average.toFixed(2) === worst.average.toFixed(2);

  return (
    <>
      <PageHead title={form.title} back={back} icon={<FormIcon id={id} size={52} />} sub={(
        <div className="form-card__meta">
          <Tag tone={status.tone}>{status.label}</Tag>
          <span>{dueText(form.deadline)}</span>
          <span>{form.evaluationMode === 'IDENTIFIED' ? 'Names shown' : 'Names hidden'}</span>
          {form.resultsReleased && status.label !== 'Released' && <span>Results released</span>}
        </div>
      )}>
        {live && !status.stalled && <Button variant="secondary" to={`/forms-created/${id}/edit`}>Edit</Button>}
        {live && <Button variant="secondary" onClick={() => setAction({ kind: 'extend', form })}>Extend deadline</Button>}
        {progress.done > 0 && <Button variant={unreleased ? 'secondary' : 'primary'} onClick={() => downloadRecord(form.title, rows)}><DownloadSimple size={20} weight="bold" /> Download CSV</Button>}
      </PageHead>

      {status.stalled && (
        <div style={{ marginBottom: 20 }}>
          <Notice tone="red" title="The deadline passed and nobody submitted." action={<Button variant="secondary" size="sm" onClick={() => setAction({ kind: 'close', form })}>Close for good</Button>}>
            Extend it to give the group another chance.
          </Notice>
        </div>
      )}

      {unreleased && (
        <div className="release">
          <Notice tone="blue" title="Only you can see these results" action={<Button onClick={() => setAction({ kind: 'release', form })}>Release results</Button>}>
            {left ? `${plural(left, 'rating')} still to come. You can release now or wait for the rest.` : 'Everything is in. Release them when you’re ready for the group to see.'}
          </Notice>
        </div>
      )}

      {progress.done === 0 ? (
        <Empty title="No ratings yet">
          {live && !status.stalled ? `Averages for ${plural(rows.length, 'person', 'people')} fill in here as the group submits. PeerTayo reminds them before the deadline.` : 'This form closed without any ratings.'}
        </Empty>
      ) : (
        <>
          <dl className="stats">
            <div className="sheet on-blue"><dt>Group average</dt><dd className="num"><RollNumber value={groupAverage} digits={2} /></dd><dd><ScoreDots value={groupAverage} showNumber={false} /></dd></div>
            <div className="sheet"><dt>Ratings in</dt><dd className="num"><RollNumber value={(progress.done / progress.total) * 100} digits={0} />%</dd><dd><Progress {...progress} /></dd></div>
            {level ? <div className="sheet"><dt>By criterion</dt><dd className="num"><RollNumber value={best.average} digits={2} /></dd><dd>The same on all ten</dd></div> : (
              <>
                <div className="sheet"><dt>Strongest</dt><dd className="num"><RollNumber value={best?.average} digits={2} /></dd><dd>{best?.name}</dd></div>
                <div className="sheet"><dt>Lowest</dt><dd className="num"><RollNumber value={worst?.average} digits={2} /></dd><dd>{worst?.name}</dd></div>
              </>
            )}
          </dl>
          <div className="toolbar">
            {rows.length > 10 ? <SearchBox value={search} onChange={setSearch} placeholder={`Find one of ${rows.length} people`} /> : <p className="muted">{form.evaluationMode === 'IDENTIFIED' ? 'Open a name for comments and individual ratings.' : 'Open a name for comments.'}</p>}
            <Tabs label="Sort by" value={sort} onChange={(v) => smooth(() => setSort(v))} options={[{ value: 'name', label: 'By name' }, { value: 'high', label: 'Highest first' }, { value: 'low', label: 'Lowest first' }]} />
          </div>
          {found.length > 0 ? <div className="sheet"><RecordTable caption={`Averages for ${form.title}`} rows={found} /></div> : <p>Nobody here matches “{search.trim()}”.</p>}
        </>
      )}
      {action && <FormActions action={action} onClose={() => setAction(null)} onDone={(kind) => (kind === 'close' ? navigate('/forms-created') : reload())} />}
    </>
  );
}
