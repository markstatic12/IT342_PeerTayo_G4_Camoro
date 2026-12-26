import { useState } from 'react';
import { Avatar, Button, Tabs } from '../../shared/components/ui';
import { GroupLineup } from '../../shared/illustrations/scenes';
import Logo from '../../shared/brand/Logo';
import RecordTable from '../evaluation/results/RecordTable';
import { Scene } from '../../shared/motion/motion';
import { Dots, Loop } from '../../shared/illustrations/shapes';

const RECORD = [
  ['Mika Torres', [4.8, 5, 4.8, 4.5, 4.8, 4.5, 5, 4.8, 4.5, 5]],
  ['Paolo Reyes', [4.3, 4, 4.5, 4.3, 3.8, 4.5, 4.8, 4, 4.3, 4.3]],
  ['Aisha Macaraeg', [4.5, 4.8, 4.3, 4, 4.5, 4.8, 4.8, 4.5, 4.3, 4.5]],
  ['Jude Villanueva', [2.8, 1.8, 2.5, 2, 1.5, 2.8, 3.8, 1.8, 2.5, 1.8]],
].map(([name, marks], i) => ({
  key: i, name, overall: marks.reduce((a, b) => a + b, 0) / 10, ratings: '3 of 3',
  scores: Object.fromEntries(marks.map((m, c) => [c + 1, m])),
}));

const COMMENTS = [
  { by: 'Mika Torres', tone: 'yellow', text: 'You always finished your part early. Tell us sooner when you’re stuck, because we could have helped with the database.' },
  { by: 'Paolo Reyes', tone: 'sky', text: 'Best at explaining things during the defense. Please reply in the group chat, even just “seen”.' },
  { by: 'Aisha Macaraeg', tone: 'coral', text: 'You caught the bug nobody else could find. Next sprint, let’s split the documentation evenly.' },
];

export function ClassRecord() {
  return (
    <Scene className="l-record" id="teachers">
      <div className="l-record__head">
        <h2 className="a-rise">Teachers get one table for the whole group</h2>
        <p className="a-rise" style={{ '--d': '100ms' }}>Sort it, open a name to read comments, or download it for your grade sheet. Marks below 3 show in red.</p>
      </div>
      <div className="l-record__stage">
        <span className="shape l-record__shape a-grow" aria-hidden="true" />
        <Dots className="l-record__dots" delay={300} />
        <div className="sheet a-rise" style={{ '--d': '180ms' }}><RecordTable caption="Example results for a group of four" rows={RECORD} /></div>
      </div>
      <p className="muted a-rise" style={{ '--d': '700ms' }}>Example data. These students are made up.</p>
    </Scene>
  );
}

export function Comments() {
  const [names, setNames] = useState('hidden');
  return (
    <section className="says">
      <Scene as="div" className="says__text">
        <h2 className="a-rise">Say it kindly, with or without your name</h2>
        <p className="a-rise" style={{ '--d': '100ms' }}>Whoever sends the form chooses if names show. Everyone sees that choice before they answer.</p>
        <div className="a-rise" style={{ '--d': '200ms' }}>
          <Tabs label="Name setting" value={names} onChange={setNames} options={[{ value: 'hidden', label: 'Names hidden' }, { value: 'shown', label: 'Names shown' }]} />
        </div>
      </Scene>
      <Scene as="div" className="says__cards">
        <Loop kind="right" className="says__loop" delay={700} />
        {COMMENTS.map((c) => (
          <figure key={c.by} className={`note note--${c.tone} a-toss`}>
            <blockquote>{c.text}</blockquote>
            <figcaption key={names}><Avatar name={names === 'shown' ? c.by : '?'} size={34} />{names === 'shown' ? c.by : 'A groupmate'}</figcaption>
          </figure>
        ))}
      </Scene>
      <p className="muted says__fine">Example comments, written to show how they look.</p>
    </section>
  );
}

export function Ending({ start }) {
  return (
    <Scene as="footer" className="end">
      <span className="shape end__a a-grow" aria-hidden="true" /><span className="shape end__b a-grow" style={{ '--d': '120ms' }} aria-hidden="true" />
      <div className="end__copy">
        <h2 className="a-rise">Group work due soon?</h2>
        <p className="a-rise" style={{ '--d': '100ms' }}>Get everyone to make an account, then send the form today.</p>
        <div className="a-rise" style={{ '--d': '200ms' }}><Button to={start.to} variant="light" size="lg">{start.label}</Button></div>
      </div>
      <Scene as="div" margin="10%" className="end__stage"><span className="end__sun a-grow" aria-hidden="true" /><GroupLineup className="end__art" /></Scene>
      <div className="end__base"><Logo size={24} /><span>A student project for IT342 at Cebu Institute of Technology University</span></div>
    </Scene>
  );
}
