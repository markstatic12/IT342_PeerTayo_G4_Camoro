import { useCallback, useState } from 'react';
import { useParams } from 'react-router-dom';
import { getEvaluateeSubmissions } from './evaluationResultsService';
import { Avatar, Empty, LoadError, Loading, PageHead, Tabs } from '../../../shared/components/ui';
import { plural } from '../../../shared/lib/format';
import { useLoad } from '../../../shared/lib/useLoad';
import RecordTable from './RecordTable';
import ResultView from './ResultView';
import { toScoreMap } from './scores';
import '../evaluation.css';

export default function EvaluateeResultsPage() {
  const { id, userId } = useParams();
  const load = useCallback(() => getEvaluateeSubmissions(id, userId), [id, userId]);
  const { data, failed, loading, reload } = useLoad(load, `person-${id}-${userId}`);
  const [view, setView] = useState('averages');

  const back = { to: `/forms-created/${id}/results`, label: 'Back to the group' };
  if (loading) return <Loading rows={8} />;
  if (!data) return <><PageHead title="Results" back={back} />{failed && <LoadError what="this person's results" onRetry={reload} />}</>;

  const named = data.evaluatorIdentitiesVisible;
  const rows = (data.evaluators ?? []).filter((e) => e.submitted).map((e, i) => ({
    key: i,
    name: e.evaluatorName,
    overall: e.overallAverage,
    scores: Object.fromEntries((e.criteriaRatings ?? []).map((c) => [c.criteriaId, c.score])),
  }));

  return (
    <>
      <PageHead title={data.evaluateeName} back={back} icon={<Avatar name={data.evaluateeName} size={52} />} sub={`${data.submittedCount ?? 0} of ${plural(data.totalCount ?? 0, 'rating')} in`}>
        {named && rows.length > 0 && <Tabs label="Show" value={view} onChange={setView} options={[{ value: 'averages', label: 'Averages' }, { value: 'each', label: 'Each rating' }]} />}
      </PageHead>
      {!data.submittedCount ? <Empty title="No ratings yet">Nobody has rated {data.evaluateeName} on this form so far.</Empty> : view === 'averages' ? (
        <ResultView title="Average" average={data.overallAverage} count={data.submittedCount} scores={toScoreMap(data.criteriaAverages)} comments={data.comments} showNames={named} />
      ) : (
        <div className="sheet"><RecordTable caption={`Each rating for ${data.evaluateeName}`} nameHead="Rated by" digits={0} rows={rows} /></div>
      )}
    </>
  );
}
