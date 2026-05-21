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
const SvgCheckCircle = () => (
  <svg viewBox="0 0 24 24" strokeWidth="2" fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round">
    <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14" /><polyline points="22 4 12 14.01 9 11.01" />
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

/* ─── Main page ─────────────────────────────────────────────── */
export default function EvaluateFormPage() {
  const navigate = useNavigate();
  const location = useLocation();

  const { form, evaluatee } = location.state ?? {};

  const [ratings,    setRatings]    = useState({});
  const [comment,    setComment]    = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [submitted,  setSubmitted]  = useState(false);
  const [error,      setError]      = useState('');
  const [exitModal,  setExitModal]  = useState({ open: false, path: '' });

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
      setSubmitted(true);
    } catch (err) {
      console.error('Submission error:', err);
      setError(err?.response?.data?.message ?? 'Submission failed. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  /* ── Success state ── */
  if (submitted) {
    return (
      <div className="efv-screen animate-page">
        <div className="efv-success">
          <div className="efv-success-icon"><SvgCheckCircle /></div>
          <div className="efv-success-title">Evaluation Submitted</div>
          <div className="efv-success-sub">Your response for {evaluateeName} has been recorded.</div>
          <button className="efv-btn efv-btn-primary" onClick={() => navigate('/pending-evaluations')}>
            Back to Pending Evaluations
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="efv-screen animate-page">

      {/* ── Top bar ── */}
      <div className="efv-topbar">
        <div className="efv-topbar-left">
          <button className="efv-back-btn" onClick={() => guardedNavigate('/pending-evaluations')}>
            <SvgChevLeft />
            Pending Evaluations
          </button>
          <span className="efv-breadcrumb">/ {formTitle} / {evaluateeName}</span>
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
            <div className="efv-eval-label">Evaluating</div>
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

        {/* Card wraps scale header + rows — gives bounded rounded container */}
        <div className="efv-assessment-card">

          {/* Scale column headers — aligned with radio columns below */}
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
                {/* Left: criterion info */}
                <div className="efv-row-left">
                  <div className="efv-crit-num">{String(i + 1).padStart(2, '0')}</div>
                  <div className="efv-crit-info">
                    <div className="efv-crit-name" id={`efv-cn-${i}`}>{c.name}</div>
                    <div className="efv-crit-desc">{c.desc}</div>
                  </div>
                </div>

                {/* Right: radio buttons (5 → 1) */}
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
        </div>{/* end efv-assessment-card */}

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
