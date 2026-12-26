import { useState } from 'react';
import { Bell, ClipboardText, LockKey, UserCircle } from '@phosphor-icons/react';
import { useAuth } from '../auth/context/AuthContext';
import { changePassword, updateProfile } from './settingsService';
import { getNotificationPreferences, updateNotificationPreferences } from '../notification/preferences/notificationPreferencesService';
import FacilitatorDialog from '../dashboard/FacilitatorDialog';
import { Button, LoadError, Loading, PageHead, Panel, PasswordField, TextField } from '../../shared/components/ui';
import { isFacilitator } from '../../shared/lib/forms';
import { errorMessage } from '../../shared/lib/format';
import { useLoad } from '../../shared/lib/useLoad';
import { useToast } from '../../shared/toast/toastContext';
import '../evaluation/form/forms.css';
import './SettingsPage.css';

const PREFS = [
  { key: 'evaluationAssigned', label: 'Someone sends me a form' },
  { key: 'deadlineReminder', label: 'A deadline is close and I still have people to rate' },
  { key: 'resultsPublished', label: 'My results are released' },
  { key: 'formCreated', label: 'My form was sent', facilitator: true },
  { key: 'submissionReceived', label: 'Someone submits a rating on my form', facilitator: true },
  { key: 'systemAnnouncements', label: 'News about PeerTayo itself' },
];

function Details() {
  const { user, applySession } = useAuth();
  const toast = useToast();
  const saved = { firstName: user?.firstName ?? '', lastName: user?.lastName ?? '', email: user?.email ?? '' };
  const [form, setForm] = useState(saved);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const dirty = Object.keys(saved).some((k) => form[k] !== saved[k]);
  const bind = (key) => ({ value: form[key], onChange: (e) => setForm((f) => ({ ...f, [key]: e.target.value })), required: true });

  const save = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    const next = { firstName: form.firstName.trim(), lastName: form.lastName.trim(), email: form.email.trim() };
    try {
      applySession(await updateProfile(next));
      setForm(next);
      toast('Your details are saved');
    } catch (err) { setError(errorMessage(err, 'Your details weren’t saved. Try again.')); }
    setBusy(false);
  };

  return (
    <form className="part__fields" onSubmit={save}>
      <div className="settings__pair">
        <TextField label="First name" maxLength={100} autoComplete="given-name" {...bind('firstName')} />
        <TextField label="Last name" maxLength={100} autoComplete="family-name" {...bind('lastName')} />
      </div>
      <TextField label="Email" type="email" autoComplete="email" hint="For signing in and reminders." error={error} {...bind('email')} />
      <div><Button type="submit" busy={busy} disabled={!dirty}>Save details</Button></div>
    </form>
  );
}

function Password() {
  const toast = useToast();
  const [current, setCurrent] = useState('');
  const [next, setNext] = useState('');
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);

  const save = async (e) => {
    e.preventDefault();
    if (next.length < 6) { setErrors({ next: 'Use at least 6 characters.' }); return; }
    setBusy(true);
    setErrors({});
    try {
      await changePassword({ currentPassword: current, newPassword: next });
      setCurrent('');
      setNext('');
      toast('Password changed');
    } catch (err) { setErrors({ current: errorMessage(err, 'Your password wasn’t changed. Try again.') }); }
    setBusy(false);
  };

  return (
    <form className="part__fields" onSubmit={save}>
      <PasswordField label="Current password" autoComplete="current-password" value={current} onChange={(e) => setCurrent(e.target.value)} error={errors.current} required />
      <PasswordField label="New password" autoComplete="new-password" maxLength={100} hint="At least 6 characters" value={next} onChange={(e) => setNext(e.target.value)} error={errors.next} required />
      <div><Button type="submit" busy={busy} disabled={!current || !next}>Change password</Button></div>
    </form>
  );
}

function Preferences({ facilitator }) {
  const toast = useToast();
  const { data, failed, loading, reload } = useLoad(getNotificationPreferences);
  const [changes, setChanges] = useState({});
  const [busy, setBusy] = useState(false);
  if (loading) return <Loading />;
  if (failed || !data) return <LoadError what="your notification choices" onRetry={reload} />;
  const prefs = { ...data, ...changes };

  const toggle = async (key) => {
    const next = { ...prefs, [key]: !prefs[key] };
    setChanges(next);
    setBusy(true);
    try { await updateNotificationPreferences(next); } catch {
      setChanges(prefs);
      toast('That change wasn’t saved. Try again.', 'error');
    }
    setBusy(false);
  };

  return (
    <div className="prefs" aria-busy={busy}>
      {PREFS.filter((p) => facilitator || !p.facilitator).map((p) => (
        <label key={p.key}><input type="checkbox" role="switch" checked={!!prefs[p.key]} disabled={busy} onChange={() => toggle(p.key)} /><span>{p.label}</span></label>
      ))}
    </div>
  );
}

export default function SettingsPage() {
  const { user } = useAuth();
  const facilitator = isFacilitator(user);
  const [asking, setAsking] = useState(false);
  return (
    <>
      <PageHead title="Settings" />
      <div className="settings">
        <div>
          <Panel icon={UserCircle} title="Your details" sub="Your name appears on every form you're part of."><Details /></Panel>
          <Panel icon={LockKey} tone={2} title="Password" sub="If you sign in with Google, there's nothing to change here."><Password /></Panel>
        </div>
        <div>
          <Panel icon={Bell} tone={1} title="Notifications" sub="Tell me here and by email when:"><Preferences facilitator={facilitator} /></Panel>
          {!facilitator && <Panel icon={ClipboardText} tone={3} title="Your own forms" sub="For teaching a class or leading a group."><Button variant="secondary" onClick={() => setAsking(true)}>Make a form</Button></Panel>}
        </div>
      </div>
      {asking && <FacilitatorDialog onClose={() => setAsking(false)} />}
    </>
  );
}
