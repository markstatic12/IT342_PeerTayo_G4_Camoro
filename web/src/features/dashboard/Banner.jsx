import { Link } from 'react-router-dom';
import { Avatar, Button } from '../../shared/components/ui';
import Person from '../../shared/illustrations/Person';
import { dueText, isDueSoon, plural } from '../../shared/lib/format';

/** How the student in the banner looks and what they hold, by where the user stands. */
const MOODS = {
  rush: { face: 'worried', item: 'clock', top: '#1556e8', lace: '#ffc629' },
  todo: { face: 'smile', item: 'phone', top: '#ffc629', lace: '#1556e8' },
  done: { face: 'grin', item: 'wave', top: '#f0765a', lace: '#1c3263' },
  fresh: { face: 'smile', item: 'wave', top: '#ffc629', lace: '#1556e8' },
};

const lower = (text) => text[0].toLowerCase() + text.slice(1);

function read({ todo, name, isNew }) {
  const people = todo.reduce((n, f) => n + f.people.length, 0);
  const next = todo[0];
  if (!next) {
    return isNew
      ? { mood: 'fresh', title: `Welcome, ${name}`, text: 'When your group gets a form, the people you need to rate will wait for you right here.' }
      : { mood: 'done', title: `All done, ${name}!`, text: 'Everyone you had to rate is rated. Nobody is waiting on you.' };
  }
  const left = `you have ${plural(people, 'rating')} left`;
  return isDueSoon(next.deadline)
    ? { mood: 'rush', title: `Hurry, ${name}! Y${left.slice(1)}`, text: `${next.title} is ${lower(dueText(next.deadline))}.`, next }
    : { mood: 'todo', title: `Hi ${name}, ${left}`, text: `${next.title} is ${next.deadline ? lower(dueText(next.deadline)) : 'open'}.`, next };
}

export default function Banner({ name, todo, average, isNew }) {
  const { mood, title, text, next } = read({ todo, name, isNew });
  const look = MOODS[mood];
  return (
    <section key={mood} className={`banner banner--${mood}`}>
      <div className="banner__text">
        <h1>{title}</h1>
        <p>{text}</p>
        {next && <Button size="lg" variant={mood === 'todo' ? 'light' : 'primary'} to={`/evaluate?form=${next.id}`}>Start rating</Button>}
        {mood === 'done' && <Button size="lg" to="/my-results">See my results</Button>}
      </div>
      <div className="banner__scene">
        <span className="banner__disc" aria-hidden="true" />
        {!next && <span className="banner__bits" aria-hidden="true">{Array.from({ length: 14 }, (_, i) => <i key={i} style={{ '--i': i }} />)}</span>}
        <svg className={`banner__person alive alive--${mood}`} viewBox="-44 -8 264 268" aria-hidden="true">
          <Person skin="brown" hair="curly" rating={Math.round(average || 0)} {...look} />
        </svg>
        {/* The people still to rate float around; each one opens their sheet. */}
        {next?.people.slice(0, 3).map((p, i) => (
          <Link key={p.assignmentId} className="banner__mate" style={{ '--i': i }} to={`/evaluate?form=${next.id}&person=${p.assignmentId}`} aria-label={`Rate ${p.name}`}>
            <Avatar name={p.name} size={38} /><span>{p.name.split(' ')[0]}</span>
          </Link>
        ))}
      </div>
    </section>
  );
}
