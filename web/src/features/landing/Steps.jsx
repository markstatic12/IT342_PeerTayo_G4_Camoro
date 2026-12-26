import { useCallback, useState } from 'react';
import { Avatar, Button, RatingInput, ScoreDots } from '../../shared/components/ui';
import { CRITERIA } from '../../shared/lib/criteria';
import { BigCheck, Dots, Loop, Plane } from '../../shared/illustrations/shapes';
import { CountUp, Scene } from '../../shared/motion/motion';

const DAYS = [['14', 'Mon'], ['15', 'Tue'], ['16', 'Wed'], ['17', 'Thu'], ['18', 'Fri']];
const GROUP = ['Mika Torres', 'Paolo Reyes', 'Aisha Macaraeg'];
const RESULTS = [['Quality of Work', 4.5], ['Reliability', 4.8], ['Teamwork', 4.6]];

const STEPS = [
  { tone: 'sky', title: 'Put the group in one form', text: 'Search for your groupmates, pick a deadline, and send. PeerTayo works out who rates whom and reminds anyone who hasn’t finished.' },
  { tone: 'coral', title: 'Everyone rates with a tap', text: 'Same ten criteria and same 1 to 5 scale for everyone, so there’s nothing to print, collect or add up. Go ahead, rate your last groupmate.' },
  { tone: 'yellow', title: 'See where you stand', text: 'Once the results are released, you see your average, your strongest and weakest criteria, and whatever they wrote to you.' },
];

const SendArt = () => (
  <Scene as="div" className="how__art" aria-hidden="true">
    <Loop kind="left" className="how__loop" delay={250} />
    <Dots className="how__dots" delay={600} />
    <div className="ph a-phone">
      <div className="ph__days">{DAYS.map(([d, w]) => <span key={d} className={d === '18' ? 'is-on' : ''}><b>{d}</b>{w}</span>)}</div>
      <div className="ph__gap" />
      {GROUP.map((n) => <div key={n} className="ph__row"><Avatar name={n} size={34} /><b>{n}</b><i className="tick">Added</i></div>)}
    </div>
    <div className="burst burst--send a-burst" style={{ '--d': '520ms' }}>
      <span><b>Capstone group</b><small>5 people, 20 ratings</small></span>
      <Plane className="burst__plane a-fly" />
    </div>
  </Scene>
);

function RateArt({ ratings, onRate }) {
  const marks = Object.values(ratings);
  const average = marks.reduce((a, b) => a + b, 0) / marks.length;
  return (
    <Scene as="div" className="how__art try">
      <Dots className="try__dots" delay={200} />
      <Loop kind="under" className="try__loop" delay={700} />
      {CRITERIA.slice(0, 6).map((c, i) => (
        <div key={c.id} className="try__card a-drop" style={{ '--d': `${100 + i * 80}ms` }}>
          <b>{c.name}</b>
          <RatingInput name={`try-${c.id}`} legend={c.name} value={ratings[c.id]} onChange={(v) => onRate(c.id, v)} />
        </div>
      ))}
      <div className="try__avg a-burst" style={{ '--d': '680ms' }} aria-live="polite">
        <strong key={average}>{average.toFixed(1)}</strong>
        <span>average so far<small>Nothing here is saved</small></span>
      </div>
    </Scene>
  );
}

function ResultsArt() {
  const [run, setRun] = useState(false);
  const enter = useCallback(() => setRun(true), []);
  return (
    <Scene as="div" className="how__art" onEnter={enter} aria-hidden="true">
      <Loop kind="left" className="how__loop" delay={250} />
      <Dots className="how__dots" delay={600} />
      <div className="ph ph--results a-phone">
        <div className="ph__head"><span>Your results</span><strong><CountUp to={4.4} run={run} delay={400} /></strong><span>out of 5</span></div>
        <div className="ph__gap" />
        {RESULTS.map(([n, v]) => <div key={n} className="ph__row"><b>{n}</b><ScoreDots value={v} size={13} /></div>)}
      </div>
      <div className="burst burst--done a-burst" style={{ '--d': '520ms' }}>
        <span><b>Communication</b><small>Your strongest, at 4.9</small></span>
        <BigCheck className="burst__check a-spin" />
      </div>
    </Scene>
  );
}

/** How it works: pick a step on the left, its scene plays on the right. */
export default function Steps({ start, step, onStep }) {
  const [ratings, setRatings] = useState({ 1: 5, 3: 4 });
  const rate = (id, v) => setRatings((r) => ({ ...r, [id]: v }));
  return (
    <section className={`how how--${STEPS[step].tone}`} id="how">
      <div className="how__in">
        <Scene as="div" className="how__list">
          <h2 className="a-rise">How it works</h2>
          <ol>
            {STEPS.map((s, i) => (
              <li key={s.title} className={`a-rise${i === step ? ' is-open' : ''}`} style={{ '--d': `${100 + i * 90}ms` }}>
                <button type="button" aria-expanded={i === step} aria-controls={`step-${i}`} onClick={() => onStep(i)}><i>{i + 1}</i>{s.title}</button>
                <div className="how__more" id={`step-${i}`} inert={i !== step}><p>{s.text}</p></div>
              </li>
            ))}
          </ol>
          <div className="a-rise" style={{ '--d': '420ms' }}><Button to={start.to}>{start.label}</Button></div>
        </Scene>
        {step === 0 && <SendArt />}
        {step === 1 && <RateArt ratings={ratings} onRate={rate} />}
        {step === 2 && <ResultsArt />}
      </div>
    </section>
  );
}
