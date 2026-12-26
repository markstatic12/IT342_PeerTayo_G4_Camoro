import { useCallback, useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { useAuth } from '../../features/auth/context/AuthContext';
import { listCreatedEvaluations } from '../../features/evaluation/form/evaluationFormService';
import { getCompletedForms } from '../../features/evaluation/submission/evaluationSubmissionService';
import { isFacilitator } from '../lib/forms';
import { guideFor, markShown, onAskTayo, wasShown } from './guides';
import Tour from './Tour';
import { find } from './place';

const pause = (ms) => new Promise((done) => { setTimeout(done, ms); });

/** Waits until the screen has its data and has finished easing in. */
async function screenReady() {
  await pause(500);
  for (let i = 0; i < 60 && (!document.querySelector('h1') || document.querySelector('.loading')); i += 1) await pause(100);
  await pause(500);
}

/** Opens Tayo by himself for people who are new to a screen, and for anyone who presses "?". */
export default function Guide() {
  const { user, isAuthenticated } = useAuth();
  const { pathname } = useLocation();
  const [tour, setTour] = useState(null);
  const guide = isAuthenticated ? guideFor(pathname) : null;
  const facilitator = isFacilitator(user);
  const userId = user?.id;
  const name = user?.firstName ?? 'there';

  const open = useCallback(() => {
    if (!guide || document.querySelector('dialog[open]')) return;
    const steps = guide.steps({ name, facilitator }).filter((s) => !s.at || find(s.at));
    if (steps.length) setTour({ pathname, steps });
  }, [guide, name, facilitator, pathname]);

  useEffect(() => onAskTayo(open), [open]);

  useEffect(() => {
    if (!guide?.fresh || !userId || wasShown(userId, guide.id)) return undefined;
    let alive = true;
    (async () => {
      const [completed, created] = await Promise.all([getCompletedForms(), facilitator ? listCreatedEvaluations() : [], screenReady()]);
      if (!alive) return;
      if (guide.fresh({ submitted: completed?.totalSubmitted ?? 0, made: created?.length ?? 0 })) open();
      else markShown(userId, guide.id);
    })().catch(() => {}); // no guide is better than an error over it
    return () => { alive = false; };
  }, [guide, userId, facilitator, open]);

  if (!tour || tour.pathname !== pathname) return null;
  return <Tour steps={tour.steps} onClose={() => { markShown(userId, guide.id); setTour(null); }} />;
}
