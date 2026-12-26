import { Avatar, Button, Progress, ScoreDots } from '../../shared/components/ui';
import { HeroStudent } from '../../shared/illustrations/scenes';
import { CountUp, MaskedLines } from '../../shared/motion/motion';
import { Dots, Loop } from '../../shared/illustrations/shapes';
import { usePointerDepth } from '../../shared/motion/usePointerDepth';

const Layer = ({ className, depth, delay, children }) => (
  <div className={`layer ${className}`} style={{ '--z': `${depth}px` }}><div className="a-pop" style={{ '--d': `${delay}ms` }}>{children}</div></div>
);

export default function Hero({ start, onTry }) {
  const stage = usePointerDepth();
  return (
    <section className="hero is-in">
      <div className="hero__copy">
        <h1><MaskedLines lines={['Ask the group', 'who did', 'the work.']} delay={120} /></h1>
        <p className="a-rise" style={{ '--d': '480ms' }}>Everyone rates their groupmates on the same ten criteria. Teachers see how the work was shared, and students see how their group rated them.</p>
        <div className="btn-row a-rise" style={{ '--d': '600ms' }}>
          <Button to={start.to} size="lg">{start.label}</Button>
          <a className="btn btn--secondary btn--lg" href="#how" onClick={onTry}>Try rating someone</a>
        </div>
        <Dots className="hero__dots-l" delay={900} />
      </div>

      <div className="stage" ref={stage} aria-hidden="true">
        <span className="shape stage__coral a-grow" style={{ '--d': '150ms' }} />
        <span className="shape stage__sky a-grow" style={{ '--d': '280ms' }} />
        <Dots className="stage__dots" delay={500} />
        <Loop kind="hero" className="stage__loop" delay={900} />

        <Layer className="stage__student" depth={-14} delay={420}><HeroStudent /></Layer>

        <Layer className="stage__score" depth={26} delay={760}>
          <div className="card card--blue">
            <b>Your results</b>
            <span className="card__big"><CountUp to={4.4} run delay={900} /></span>
            <ScoreDots value={4.4} size={17} showNumber={false} />
            <small>from 4 groupmates</small>
          </div>
        </Layer>
        <Layer className="stage__comment" depth={-22} delay={900}>
          <div className="card card--coral"><b>New comment</b><p>Your slides saved our defense. Speak up more in meetings!</p></div>
        </Layer>
        <Layer className="stage__left" depth={34} delay={1020}>
          <div className="card card--yellow"><b>Ratings in</b><Progress done={16} total={20} /></div>
        </Layer>
        <Layer className="stage__main" depth={16} delay={580}>
          <div className="card card--blue">
            <b>Capstone midterm review</b>
            <small className="due-soon">Due tomorrow, 11:59 PM</small>
            {['Paolo Reyes', 'Aisha Macaraeg', 'Jude Villanueva'].map((n) => (
              <div key={n} className="card__person"><Avatar name={n} size={30} /><span>{n}</span><i>Rate</i></div>
            ))}
          </div>
        </Layer>
      </div>
    </section>
  );
}
