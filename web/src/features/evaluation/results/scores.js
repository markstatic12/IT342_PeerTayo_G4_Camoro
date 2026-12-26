import { CRITERIA } from '../../../shared/lib/criteria';
import { hasScore, score } from '../../../shared/lib/format';

/** API criteria averages -> { criteriaId: average } */
export const toScoreMap = (averages) => Object.fromEntries((averages ?? []).map((c) => [c.criteriaId, c.average]));

/** Comments arrive as strings or as { evaluatorName, comment, submittedAt }. */
export const toCommentList = (comments) => (comments ?? []).map((c) => (typeof c === 'string' ? { comment: c } : c)).filter((c) => c.comment?.trim());

/** Plain summary of the strongest and weakest criteria. Skips a side when more than two tie for it. */
export function highLow(scores) {
  const rated = CRITERIA.filter((c) => hasScore(scores[c.id]));
  const values = rated.map((c) => Number(scores[c.id]));
  const [low, high] = [Math.min(...values), Math.max(...values)];
  if (!rated.length || high - low < 0.05) return null;
  const say = (word, target) => {
    const names = rated.filter((c) => Math.abs(scores[c.id] - target) < 0.005).map((c) => c.name);
    return names.length <= 2 ? `${word}: ${names.join(' and ')} at ${score(target)}.` : '';
  };
  return [say('Strongest', high), say('Lowest', low)].filter(Boolean).join(' ') || null;
}
