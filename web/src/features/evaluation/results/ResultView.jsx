import { ScoreChart, ScoreDots } from '../../../shared/components/ui';
import RollNumber from '../../../shared/motion/RollNumber';
import { plural } from '../../../shared/lib/format';
import Comments from './Comments';
import { highLow } from './scores';

/** One set of results: the average, the ten criteria, and the comments. */
export default function ResultView({ title, by, average, count, scores, comments, showNames, action }) {
  return (
    <div className="result">
      <section className="on-blue result__score">
        <header><h2>{title}</h2>{by && <p>{by}</p>}</header>
        <b className="num"><RollNumber value={average} digits={2} /></b>
        <div className="result__of"><ScoreDots value={average} size={24} showNumber={false} /><p>out of 5, from {plural(count, 'rating')}</p></div>
        {highLow(scores) && <p className="result__note">{highLow(scores)}</p>}
        {action}
      </section>
      <section className="sheet"><h2>By criterion</h2><ScoreChart scores={scores} /></section>
      <section className="sheet"><h2>Comments</h2><Comments key={title} comments={comments} showNames={showNames} /></section>
    </div>
  );
}
