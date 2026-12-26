import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Archive, CalendarPlus, ClipboardText, DotsThree, LockSimple, LockSimpleOpen, SlidersHorizontal, PaperPlaneTilt, Plus, Trash, WarningCircle } from '@phosphor-icons/react';
import { listCreatedEvaluations } from './evaluationFormService';
import { Button, Empty, LoadError, Loading, Menu, More, PageHead, Progress, SearchBox, Tag } from '../../../shared/components/ui';
import { formStatus, isUnreleased, parseProgress, ratingsLeft } from '../../../shared/lib/forms';
import { dueText, plural } from '../../../shared/lib/format';
import { useLoad } from '../../../shared/lib/useLoad';
import { smooth } from '../../../shared/motion/smooth';
import ArchiveItem from '../ArchiveItem';
import FormActions from './FormActions';
import '../evaluation.css';
import './forms.css';

const VIEWS = [['all', 'All', ClipboardText], ['open', 'Open', LockSimpleOpen], ['attention', 'Needs a look', WarningCircle], ['closed', 'Closed', LockSimple], ['archived', 'Archived', Archive]];

export default function FormsCreatedPage() {
  const { data, failed, loading, reload } = useLoad(listCreatedEvaluations, 'forms');
  const [view, setView] = useState('all');
  const [search, setSearch] = useState('');
  const [action, setAction] = useState(null);
  const navigate = useNavigate();

  const forms = (data ?? []).map((form) => ({ form, status: formStatus(form) }));
  const inView = (key) => forms.filter(({ status }) => (key === 'all' ? status.key !== 'archived' : status.key === key));
  const shown = inView(view).filter(({ form }) => form.title.toLowerCase().includes(search.trim().toLowerCase()));

  return (
    <>
      <PageHead title="Forms" sub="Forms you've sent to a class or group">
        <Button to="/forms-created/new" className="only-small"><Plus size={18} weight="bold" /> New form</Button>
      </PageHead>
      {loading && <Loading />}
      {failed && !data && <LoadError what="your forms" onRetry={reload} />}
      {data?.length === 0 && (
        <Empty title="Send your first form" action={<Button to="/forms-created/new">New form</Button>}>
          Add the group, set a deadline, and the averages fill in here as people submit.
        </Empty>
      )}
      {data?.length > 0 && (
        <>
          <div className="stats stats--pick" role="group" aria-label="Show">
            {VIEWS.map(([value, label, icon]) => {
              const Icon = icon;
              return (
              <button key={value} type="button" className="sheet" aria-pressed={view === value} onClick={() => smooth(() => setView(value))}>
                <Icon size={24} weight="fill" aria-hidden="true" /><b className="num">{inView(value).length}</b><span>{label}</span>
              </button>
              );
            })}
          </div>
          {data.length > 6 && <div className="toolbar"><SearchBox value={search} onChange={setSearch} placeholder="Find a form" /></div>}
          {shown.length > 0 ? (
            <div className="sheet form-table">
              <div className="form-table__head" aria-hidden="true"><span>Form</span><span>Status</span><span>Ratings in</span><span /></div>
              <More key={view + search} items={shown} first={10}>{(some) => <ul>
                {some.map(({ form, status }) => (
                  <li key={form.id}>
                    <div className="form-table__title"><Link to={`/forms-created/${form.id}/results`}>{form.title}</Link><span className="muted">{dueText(form.deadline)}</span></div>
                    <Tag tone={status.tone}>{status.label}</Tag>
                    <Progress {...parseProgress(form.submissionProgress)} />
                    <Menu label={`Options for ${form.title}`} trigger={<DotsThree size={26} weight="bold" />}>
                      {(close) => {
                        const act = (kind) => () => { close(); setAction({ kind, form }); };
                        const live = !['closed', 'archived'].includes(status.key);
                        return (
                          <>
                            {isUnreleased(form) && <button type="button" onClick={act('release')}><PaperPlaneTilt size={20} /> Release results</button>}
                            {live && !status.stalled && <button type="button" onClick={() => navigate(`/forms-created/${form.id}/edit`)}><SlidersHorizontal size={20} /> Edit</button>}
                            {live && <button type="button" onClick={act('extend')}><CalendarPlus size={20} /> Extend deadline</button>}
                            {status.stalled && <button type="button" onClick={act('close')}><LockSimple size={20} /> Close for good</button>}
                            {status.key !== 'archived' && <ArchiveItem wait={ratingsLeft(form) > 0 && `${plural(ratingsLeft(form), 'rating')} still to come`} onClick={act('archive')} />}
                            <button type="button" className="is-danger" onClick={act('delete')}><Trash size={20} /> Delete</button>
                          </>
                        );
                      }}
                    </Menu>
                  </li>
                ))}
              </ul>}</More>
            </div>
          ) : <Empty title={search ? 'No forms match that' : 'No forms here'}>{search ? 'Try part of the title.' : 'Forms move between these tabs as they open, close or get archived.'}</Empty>}
        </>
      )}
      {action && <FormActions action={action} onClose={() => setAction(null)} onDone={reload} />}
    </>
  );
}
