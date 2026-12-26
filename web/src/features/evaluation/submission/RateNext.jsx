import { ArrowRight } from '@phosphor-icons/react';
import { Avatar, AvatarStack, Button } from '../../../shared/components/ui';
import { dueText, plural } from '../../../shared/lib/format';

/** Answers "who first?" so nobody has to work it out from the list. */
export default function RateNext({ next }) {
  const { form, person, started, others } = next;
  return (
    <section className="on-blue next" aria-labelledby="next-name">
      <Avatar name={person.name} size={72} />
      <div className="next__who">
        <span>{started ? 'Pick up where you left off' : 'Rate next'}</span>
        <h2 id="next-name">{person.name}</h2>
        <p>{form.title}. {dueText(form.deadline)}.</p>
      </div>
      {others.length > 0 && <div className="next__then"><AvatarStack names={others.map((p) => p.name)} max={3} size={34} /><span>{plural(others.length, 'more person', 'more people')} on this form</span></div>}
      <Button size="lg" variant="light" to={`/evaluate?form=${form.id}&person=${person.assignmentId}`}>{started ? 'Continue' : 'Start rating'} <ArrowRight size={18} weight="bold" /></Button>
    </section>
  );
}
