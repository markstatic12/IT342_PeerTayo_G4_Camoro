import { useState, useCallback, useEffect } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { submitEvaluation } from './evaluationSubmissionService';
import { useNavigationGuard } from '../../../shared/context/NavigationGuardContext';
import ExitConfirmModal from '../../../shared/components/ui/ExitConfirmModal';
import './EvaluateFormPage.css';

/* ─── Criteria ──────────────────────────────────────────────── */
const CRITERIA = [
  { name: 'Quality of Work',             desc: 'Produces accurate, thorough, and well-organized outputs that meet or exceed expectations.' },
  { name: 'Reliability & Dependability', desc: 'Consistently delivers on commitments and can be counted on to follow through on tasks.' },
  { name: 'Collaboration & Teamwork',    desc: 'Works effectively with others and contributes constructively to group efforts.' },
  { name: 'Communication Skills',        desc: 'Expresses ideas clearly, listens actively, and communicates updates in a timely manner.' },
  { name: 'Initiative & Proactiveness',  desc: 'Identifies and acts on opportunities without being prompted; goes beyond minimum requirements.' },
  { name: 'Problem Solving',             desc: 'Approaches challenges analytically and proposes practical, effective solutions.' },
  { name: 'Professionalism & Conduct',   desc: 'Maintains a respectful, ethical, and positive demeanor in all interactions.' },
  { name: 'Time Management',             desc: 'Prioritizes tasks effectively, meets deadlines, and manages workload without compromising quality.' },
  { name: 'Adaptability & Learning',     desc: 'Responds positively to change, accepts feedback constructively, and continuously improves.' },
  { name: 'Overall Contribution',        desc: "Holistic assessment of the individual's net positive impact on the team or group outcome." },
];

/* ─── Rating scale — ordered 5 → 1 (left to right) ─────────── */
const RATING_OPTIONS = [
  { value: 5, label: 'Excellent',     short: 'Excellent'  },
  { value: 4, label: 'Good',          short: 'Good'       },
  { value: 3, label: 'Fair',          short: 'Fair'       },
  { value: 2, label: 'Below Average', short: 'Below Avg'  },
  { value: 1, label: 'Poor',          short: 'Poor'       },
];

/* ─── Confetti pieces (deterministic, no random) ────────────── */
const CONFETTI_PIECES = [
  { '--tx': '-80px',  '--ty': '-90px',  '--rot': '-45deg',  '--color': '#10B981', '--delay': '0.05s', '--sz': '8px'  },
  { '--tx': '80px',   '--ty': '-90px',  '--rot': '45deg',   '--color': '#3B82F6', '--delay': '0.05s', '--sz': '7px'  },
  { '--tx': '-110px', '--ty': '-20px',  '--rot': '-90deg',  '--color': '#F59E0B', '--delay': '0.1s',  '--sz': '9px'  },
  { '--tx': '110px',  '--ty': '-20px',  '--rot': '90deg',   '--color': '#EF4444', '--delay': '0.1s',  '--sz': '6px'  },
  { '--tx': '-75px',  '--ty': '80px',   '--rot': '-135deg', '--color': '#A78BFA', '--delay': '0.15s', '--sz': '8px'  },
  { '--tx': '75px',   '--ty': '80px',   '--rot': '135deg',  '--color': '#F97316', '--delay': '0.15s', '--sz': '7px'  },
  { '--tx': '0px',    '--ty': '-110px', '--rot': '0deg',    '--color': '#EAB308', '--delay': '0.08s', '--sz': '9px'  },
  { '--tx': '0px',    '--ty': '110px',  '--rot': '180deg',  '--color': '#10B981', '--delay': '0.2s',  '--sz': '7px'  },
  { '--tx': '-95px',  '--ty': '50px',   '--rot': '-120deg', '--color': '#3B82F6', '--delay': '0.12s', '--sz': '6px'  },
  { '--tx': '95px',   '--ty': '50px',   '--rot': '120deg',  '--color': '#EF4444', '--delay': '0.12s', '--sz': '8px'  },
  { '--tx': '-50px',  '--ty': '-100px', '--rot': '-30deg',  '--color': '#F97316', '--delay': '0.18s', '--sz': '7px'  },
  { '--tx': '50px',   '--ty': '-100px', '--rot': '30deg',   '--color': '#A78BFA', '--delay': '0.18s', '--sz': '6px'  },
  { '--tx': '-100px', '--ty': '20px',   '--rot': '-60deg',  '--color': '#EAB308', '--delay': '0.22s', '--sz': '9px'  },
  { '--tx': '100px',  '--ty': '20px',   '--rot': '60deg',   '--color': '#10B981', '--delay': '0.22s', '--sz': '8px'  },
  { '--tx': '-40px',  '--ty': '105px',  '--rot': '-150deg', '--color': '#3B82F6', '--delay': '0.28s', '--sz': '7px'  },
  { '--tx': '40px',   '--ty': '105px',  '--rot': '150deg',  '--color': '#EF4444', '--delay': '0.28s', '--sz': '6px'  },
  { '--tx': '-65px',  '--ty': '-70px',  '--rot': '-75deg',  '--color': '#F59E0B', '--delay': '0.35s', '--sz': '8px'  },
  { '--tx': '65px',   '--ty': '-70px',  '--rot': '75deg',   '--color': '#10B981', '--delay': '0.35s', '--sz': '7px'  },
  { '--tx': '-115px', '--ty': '-50px',  '--rot': '-105deg', '--color': '#F97316', '--delay': '0.4s',  '--sz': '6px'  },
  { '--tx': '115px',  '--ty': '-50px',  '--rot': '105deg',  '--color': '#A78BFA', '--delay': '0.4s',  '--sz': '8px'  },
];

/* ─── Helpers ───────────────────────────────────────────────── */
function getInitials(name = '') {
  return name.split(' ').filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join('');
}

function formatDue(raw) {
  if (!raw || raw === '—') return raw ?? '—';
  try {
    return new Date(raw).toLocaleString([], {
      month: 'short', day: 'numeric', year: 'numeric',
      hour: '2-digit', minute: '2-digit',
    });
  } catch { return raw; }
}

/* ─── SVG icons ─────────────────────────────────────────────── */
const SvgChevLeft = () => (
  <svg viewBox="0 0 24 24" strokeWidth="2" fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round">
    <polyline points="15 18 9 12 15 6" />
  </svg>
);
const SvgChevRight = () => (
  <svg viewBox="0 0 24 24" strokeWidth="2" fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round">
    <polyline points="9 18 15 12 9 6" />
  </svg>
);
const SvgAlert = () => (
  <svg viewBox="0 0 24 24" strokeWidth="2" fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round">
    <circle cx="12" cy="12" r="10" /><line x1="12" y1="8" x2="12" y2="12" /><line x1="12" y1="16" x2="12.01" y2="16" />
  </svg>
);
const SvgCheckFull = () => (
  <svg viewBox="0 0 24 24" strokeWidth="2" fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round">
    <polyline points="20 6 9 17 4 12" />
  </svg>
);
const SvgLock = () => (
  <svg viewBox="0 0 24 24" strokeWidth="2" fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round">
    <rect x="3" y="11" width="18" height="11" rx="2" ry="2" /><path d="M7 11V7a5 5 0 0 1 10 0v4" />
  </svg>
);
const SvgEye = () => (
  <svg viewBox="0 0 24 24" strokeWidth="2" fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round">
    <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" /><circle cx="12" cy="12" r="3" />
  </svg>
);

/* ─── Confetti particles ─────────────────────────────────────── */
function ConfettiParticles() {
  return (
    <div className="efv-conf-container" aria-hidden="true">
      {CONFETTI_PIECES.map((p, i) => (
        <div key={i} className="efv-conf" style={p} />
      ))}
    </div>
  );
}

/* ─── Success screen ─────────────────────────────────────────── */
function SuccessScreen({ submittedName, formTitle, isLast, position, total, nextEvaluatee, onNext, onBack }) {
  return (
    <div className="efv-screen efv-success-screen">
      {isLast && <ConfettiParticles />}

      <div className="efv-success-content">
        {/* Ambient glow */}
        <div className="efv-sc-glow" />

        {/* Animated checkmark */}
        <div className="efv-sc-icon-wrap">
          <div className="efv-sc-ring efv-sc-ring-1" />
          <div className="efv-sc-ring efv-sc-ring-2" />
          <div className="efv-sc-circle">
            <svg viewBox="0 0 52 52" className="efv-sc-svg" aria-hidden="true">
              <circle className="efv-sc-bg-circle" cx="26" cy="26" r="24" />
              <polyline className="efv-sc-check" points="14,27 22,35 38,17" />
            </svg>
          </div>
        </div>

        {/* "Done evaluating [Name]" */}
        <div className="efv-sc-done-block">
          <span className="efv-sc-done-label">Done evaluating</span>
          <span className="efv-sc-done-name">{submittedName}</span>
        </div>

        {/* Progress dots — shows queue position when evaluating multiple people */}
        {total > 1 && (
          <div className="efv-sc-dots" aria-label={`${position} of ${total} evaluated`}>
            {Array.from({ length: total }, (_, i) => (
              <div
                key={i}
                className={`efv-sc-dot${i < position ? ' efv-sc-dot-done' : i === position ? ' efv-sc-dot-next' : ''}`}
              />
            ))}
          </div>
        )}

        {/* The key question or completion message */}
        {!isLast && nextEvaluatee ? (
          <p className="efv-sc-question">
            Proceed with <strong>{nextEvaluatee.name}</strong>?
          </p>
        ) : (
          <p className="efv-sc-question efv-sc-question-done">
            {total > 1
              ? `All ${total} evaluations submitted!`
              : 'Evaluation submitted successfully.'}
          </p>
        )}

        {/* Actions */}
        <div className="efv-sc-actions">
          {!isLast && nextEvaluatee && (
            <button className="efv-btn efv-btn-primary efv-sc-proceed-btn" onClick={onNext}>
              Yes, Proceed <SvgChevRight />
            </button>
          )}
          <button
            className={`efv-btn ${isLast ? 'efv-btn-primary' : 'efv-btn-ghost'}`}
            onClick={onBack}
          >
            {isLast ? 'Back to Pending Evaluations' : 'No, go back'}
          </button>
        </div>
      </div>
    </div>
  );
}

/* ─── Main page ─────────────────────────────────────────────── */
export default function EvaluateFormPage() {
  const navigate = useNavigate();
  const location = useLocation();

  // Support both new queue format and legacy single-evaluatee format
  const {
    form,
    evaluatees: queueFromState = [],
    startIndex = 0,
    evaluatee: legacySingle,
  } = location.state ?? {};

  const queue = queueFromState.length > 0 ? queueFromState : (legacySingle ? [legacySingle] : []);

  const [currentIndex, setCurrentIndex] = useState(startIndex);
  const [ratings,      setRatings]      = useState({});
  const [comment,      setComment]      = useState('');
  const [submitting,   setSubmitting]   = useState(false);
  const [submitted,    setSubmitted]    = useState(false);
  const [successData,  setSuccessData]  = useState(null);
  const [error,        setError]        = useState('');
  const [exitModal,    setExitModal]    = useState({ open: false, path: '' });

  const evaluatee = queue[currentIndex] ?? legacySingle;

  const isDirty = (Object.keys(ratings).length > 0 || comment.trim().length > 0) && !submitted;

  const { registerGuard, clearGuard } = useNavigationGuard();

  useEffect(() => {
    if (isDirty) {
      registerGuard({
        title: 'Leave this evaluation?',
        body:  "You have unsaved ratings. Leaving now will discard your progress and you'll need to start over.",
      });
    } else {
      clearGuard();
    }
    return () => clearGuard();
  }, [isDirty, registerGuard, clearGuard]);

  useEffect(() => {
    if (!isDirty) return;
    const handlePop = () => { window.history.pushState(null, '', window.location.href); };
    window.history.pushState(null, '', window.location.href);
    window.addEventListener('popstate', handlePop);
    return () => window.removeEventListener('popstate', handlePop);
  }, [isDirty]);

  const guardedNavigate = useCallback((path) => {
    if (isDirty) { setExitModal({ open: true, path }); }
    else         { navigate(path); }
  }, [isDirty, navigate]);

  const ratedCount = Object.keys(ratings).length;
  const total      = CRITERIA.length;
  const pct        = Math.round((ratedCount / total) * 100);
  const allRated   = ratedCount === total;

  const evaluateeName  = evaluatee?.name ?? evaluatee?.evaluateeName ?? 'Unknown';
  const formTitle      = form?.title ?? '—';
  const formDue        = formatDue(form?.due ?? form?.deadline ?? null);
  const formDaysLeft   = form?.daysLeft ?? null;
  const evaluationMode = form?.evaluationMode ?? 'ANONYMOUS';
  const isIdentified   = evaluationMode === 'IDENTIFIED';
  const urgent         = form?.urgent || (formDaysLeft !== null && formDaysLeft <= 3);

  const handleRate = useCallback((idx, value) => {
    setRatings((prev) => ({ ...prev, [idx]: value }));
  }, []);

  const handleNext = useCallback(() => {
    setCurrentIndex((i) => i + 1);
    setRatings({});
    setComment('');
    setSubmitted(false);
    setSuccessData(null);
    setError('');
  }, []);

  const handleSubmit = async () => {
    if (!allRated) return;
    setSubmitting(true);
    setError('');
    try {
      const payload = {
        responses: CRITERIA.map((_, i) => ({ criteriaId: i + 1, rating: ratings[i] })),
        comment:   comment.trim() || undefined,
      };
      const assignmentId = evaluatee?.assignmentId;
      if (!assignmentId) {
        console.error('EvaluateFormPage: Missing assignmentId', { form, evaluatee });
        setError('Missing assignment ID. Please return to the pending list and try again.');
        setSubmitting(false);
        return;
      }
      await submitEvaluation(assignmentId, payload);
      clearGuard();
      const nextIdx = currentIndex + 1;
      const isLast  = nextIdx >= queue.length;
      setSuccessData({
        submittedName: evaluateeName,
        nextEvaluatee: isLast ? null : queue[nextIdx],
        isLast,
        position: currentIndex + 1,
        total:    queue.length,
      });
      setSubmitted(true);
    } catch (err) {
      console.error('Submission error:', err);
      setError(err?.response?.data?.message ?? 'Submission failed. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  /* ── Success state ── */
  if (submitted && successData) {
    return (
      <SuccessScreen
        submittedName={successData.submittedName}
        formTitle={formTitle}
        isLast={successData.isLast}
        position={successData.position}
        total={successData.total}
        nextEvaluatee={successData.nextEvaluatee}
        onNext={handleNext}
        onBack={() => navigate('/pending-evaluations')}
      />
    );
  }

  const queuePosition = queue.length > 1 ? `(${currentIndex + 1} of ${queue.length})` : '';

  return (
    <div className="efv-screen animate-page">

      {/* ── Top bar ── */}
      <div className="efv-topbar">
        <div className="efv-topbar-left">
          <button className="efv-back-btn" onClick={() => guardedNavigate('/pending-evaluations')}>
            <SvgChevLeft />
            Pending Evaluations
          </button>
          <span className="efv-breadcrumb">
            / {formTitle} / {evaluateeName}
            {queuePosition && <span className="efv-breadcrumb-pos"> {queuePosition}</span>}
          </span>
        </div>
        {urgent && formDaysLeft !== null && (
          <div className="efv-urgent-badge">
            <SvgAlert />
            Urgent — {formDaysLeft} day{formDaysLeft !== 1 ? 's' : ''} left
          </div>
        )}
      </div>

      {/* ── Header ── */}
      <div className="efv-header">
        <div className="efv-header-left">
          <div className="efv-avatar">{getInitials(evaluateeName)}</div>
          <div className="efv-header-info">
            <div className="efv-eval-label">
              Evaluating
              {queue.length > 1 && (
                <span className="efv-queue-badge">{currentIndex + 1} / {queue.length}</span>
              )}
            </div>
            <div className="efv-eval-name">{evaluateeName}</div>
            <div className="efv-eval-meta">
              <span>{formTitle}</span>
              {formDue && formDue !== '—' && (
                <><span className="efv-meta-dot" /><span>Due {formDue}</span></>
              )}
            </div>
          </div>
          <div className={`efv-privacy-badge${isIdentified ? ' efv-priv-id' : ' efv-priv-anon'}`}>
            {isIdentified ? <SvgEye /> : <SvgLock />}
            {isIdentified ? 'Responses visible to evaluator' : 'Responses are anonymous'}
          </div>
        </div>

        <div className="efv-header-right">
          <div className={`efv-prog-count${allRated ? ' efv-prog-done' : ''}`}>
            <span className="efv-prog-n">{ratedCount}</span>
            <span className="efv-prog-sep">/</span>
            <span className="efv-prog-t">{total}</span>
          </div>
          <div className="efv-prog-lbl">criteria rated</div>
          <div className="efv-prog-track-wrap">
            <div className="efv-prog-track">
              <div className="efv-prog-fill" style={{ width: `${pct}%` }} />
            </div>
            <span className="efv-prog-pct">{pct}%</span>
          </div>
        </div>
      </div>

      {/* ── Assessment panel ── */}
      <div className="efv-panel">

        <div className="efv-assessment-card">

          {/* Scale column headers */}
          <div className="efv-scale-head">
            <div className="efv-sh-left">Criteria</div>
            <div className="efv-sh-right">
              {RATING_OPTIONS.map((opt) => (
                <div key={opt.value} className="efv-sh-col">
                  <span className="efv-sh-num">{opt.value}</span>
                  <span className="efv-sh-text">{opt.short}</span>
                </div>
              ))}
            </div>
          </div>

          {/* Criteria rows */}
          <div className="efv-rows">
            {CRITERIA.map((c, i) => {
            const selected = ratings[i];
            return (
              <div
                key={c.name}
                className={`efv-row${selected ? ` efv-rated-${selected}` : ''}`}
                role="group"
                aria-labelledby={`efv-cn-${i}`}
              >
                <div className="efv-row-left">
                  <div className="efv-crit-num">{String(i + 1).padStart(2, '0')}</div>
                  <div className="efv-crit-info">
                    <div className="efv-crit-name" id={`efv-cn-${i}`}>{c.name}</div>
                    <div className="efv-crit-desc">{c.desc}</div>
                  </div>
                </div>

                <div className="efv-row-right">
                  {RATING_OPTIONS.map((opt) => {
                    const isSel = selected === opt.value;
                    return (
                      <div key={opt.value} className="efv-radio-cell">
                        <label
                          className={`efv-rb${isSel ? ` efv-rb-sel efv-rb-v${opt.value}` : ''}`}
                          title={opt.label}
                        >
                          <input
                            type="radio"
                            name={`efv-c-${i}`}
                            value={opt.value}
                            checked={isSel}
                            onChange={() => handleRate(i, opt.value)}
                            className="efv-sr-only"
                            aria-label={`${c.name}: ${opt.label}`}
                          />
                          <span className="efv-circle" aria-hidden="true" />
                        </label>
                      </div>
                    );
                  })}
                </div>
              </div>
            );
          })}
          </div>
        </div>

        {/* ── Footer: comment + submit ── */}
        <div className="efv-footer">
          <div className="efv-comment-bar">
            <span className="efv-comment-label">
              Feedback
              <span className="efv-opt-tag">Optional</span>
            </span>
            <textarea
              className="efv-comment-input"
              placeholder="Provide constructive feedback to help this peer improve…"
              value={comment}
              onChange={(e) => setComment(e.target.value)}
              rows={1}
            />
          </div>

          <div className="efv-submit-bar">
            <div className={`efv-status-note${allRated ? ' efv-note-ready' : ' efv-note-partial'}`}>
              {allRated ? <SvgCheckFull /> : <SvgAlert />}
              <span>
                {allRated
                  ? `All ${total} criteria answered — ready to submit`
                  : `${ratedCount} of ${total} criteria rated`}
              </span>
            </div>

            <div className="efv-actions">
              <button className="efv-btn efv-btn-ghost" onClick={() => guardedNavigate('/pending-evaluations')}>
                Cancel
              </button>
              <button
                className="efv-btn efv-btn-primary"
                disabled={!allRated || submitting}
                onClick={handleSubmit}
              >
                {submitting ? 'Submitting…' : 'Submit Evaluation'}
                {!submitting && <SvgCheckFull />}
              </button>
            </div>
          </div>

          {error && <div className="efv-error-msg" role="alert">{error}</div>}
        </div>
      </div>

      <ExitConfirmModal
        isOpen={exitModal.open}
        onCancel={() => setExitModal({ open: false, path: '' })}
        onConfirm={() => {
          const path = exitModal.path;
          setExitModal({ open: false, path: '' });
          clearGuard();
          navigate(path);
        }}
        title="Leave this evaluation?"
        body="You have unsaved ratings. Leaving now will discard your progress and you'll need to start over."
      />
    </div>
  );
}
