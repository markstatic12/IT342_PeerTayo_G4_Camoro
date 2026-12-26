import { useCallback, useState } from 'react';
import { DotsThree, TrayArrowUp } from '@phosphor-icons/react';
import { archivePendingEvaluation, getCompletedForms, listPendingEvaluations, unarchivePendingEvaluation } from './evaluationSubmissionService';
import { Button, Empty, LoadError, Loading, Menu, More, PageHead, SearchBox, Tabs } from '../../../shared/components/ui';
import { groupPending, ratedCounts } from '../../../shared/lib/forms';
import { errorMessage, isPast, plural } from '../../../shared/lib/format';
import { useLoad } from '../../../shared/lib/useLoad';
import { useToast } from '../../../shared/toast/toastContext';
import ArchiveItem from '../ArchiveItem';
import PendingForm from './PendingForm';
import RateNext from './RateNext';
import { byUrgency, nextUp } from './priority';
import { smooth } from '../../../shared/motion/smooth';
import '../evaluation.css';

const loadBoth = async () => {
  const [todo, archived, completed] = await Promise.all([listPendingEvaluations(), listPendingEvaluations({ archived: true }), getCompletedForms()]);
  return { todo: groupPending(todo), archived: groupPending(archived), rated: ratedCounts(completed) };
};

export default function PendingEvaluationsPage() {
  const { data, failed, loading, reload } = useLoad(loadBoth, 'to-rate');
  const [view, setView] = useState('todo');
  const [search, setSearch] = useState('');
  const toast = useToast();
  const all = data?.[view] ?? [];
  const q = search.trim().toLowerCase();
  const forms = all.filter((f) => [f.title, f.creatorName, ...f.people.map((p) => p.name)].some((t) => t?.toLowerCase().includes(q)));
  const people = data?.todo.filter((f) => !isPast(f.deadline)).reduce((n, f) => n + f.people.length, 0) ?? 0;

  const move = useCallback(async (form, close) => {
    close();
    try {
      await (form.archived ? unarchivePendingEvaluation : archivePendingEvaluation)(form.id);
      toast(form.archived ? `${form.title} is back in To rate` : `${form.title} archived`);
      reload();
    } catch (err) { toast(errorMessage(err, 'That didn’t go through. Try again.'), 'error'); }
  }, [reload, toast]);

  const next = nextUp(data?.todo ?? []);
  const groups = view === 'todo' ? byUrgency(forms) : forms.length ? [{ key: 'archived', forms }] : [];
  const renderForm = (form) => (
      <PendingForm key={form.id} form={form} rated={data.rated[form.id]} action={(
        <Menu label={`Options for ${form.title}`} trigger={<DotsThree size={26} weight="bold" />}>
          {(close) => (form.archived
            ? <button type="button" onClick={() => move(form, close)}><TrayArrowUp size={20} /> Move back to To rate</button>
            : <ArchiveItem wait={!isPast(form.deadline) && 'Rate everyone first'} onClick={() => move(form, close)} />)}
        </Menu>
      )} />
  );

  return (
    <>
      <PageHead title="To rate" sub={data && (people ? `${plural(people, 'rating')} left to give` : 'Nobody left to rate')} />
      {(data?.archived.length > 0 || view === 'archived' || all.length > 4) && (
        <div className="toolbar">{(data.archived.length > 0 || view === 'archived') && <Tabs label="Show" value={view} onChange={(v) => smooth(() => { setView(v); setSearch(''); })} options={[
          { value: 'todo', label: 'To rate', count: data.todo.length }, { value: 'archived', label: 'Archived', count: data.archived.length },
        ]} />}{all.length > 4 && <SearchBox value={search} onChange={setSearch} placeholder="Find a form or groupmate" />}</div>
      )}
      {loading && <Loading />}
      {failed && !data && <LoadError what="your forms" onRetry={reload} />}
      {view === 'todo' && !q && all.length > 1 && next && <RateNext next={next} />}
      {groups.map((g) => (
        <section key={g.key} className="urgency">
          {groups.length > 1 && <h2>{g.title} <span className="num">{plural(g.forms.length, 'form')}</span></h2>}
          <More key={view + q} items={g.forms} first={4} step={6}>{(shown) => <div className="todos">{shown.map(renderForm)}</div>}</More>
        </section>
      ))}
      {q && !forms.length && all.length > 0 && <p>Nothing matches “{search.trim()}”.</p>}
      {data && all.length === 0 && (view === 'todo' ? (
        <Empty done title="You're all caught up" action={<Button to="/my-results" variant="secondary">See my results</Button>}>
          When someone sends your group a form, the people you need to rate will be listed here.
        </Empty>
      ) : <Empty title="No archived forms">You can archive a form once its deadline has passed. It stays here until you move it back.</Empty>)}
    </>
  );
}
