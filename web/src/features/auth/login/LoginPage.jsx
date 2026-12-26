import { useState } from 'react';
import { useOutletContext, useSearchParams } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Button, Notice, PasswordField, TextField } from '../../../shared/components/ui';
import GoogleButton from '../GoogleButton';

export default function LoginPage() {
  const { login, loading } = useAuth();
  const { draft, bind, slip } = useOutletContext();
  const [params] = useSearchParams();
  const [error, setError] = useState('');

  // AuthShell moves signed-in people on to /dashboard, so success needs nothing here.
  const submit = async (e) => {
    e.preventDefault();
    setError('');
    const result = await login(draft.email.trim(), draft.password);
    if (!result.success) { setError(result.message); slip(); }
  };

  return (
    <>
      <h1 className="a-rise">Back to your group</h1>
      <p className="auth__sub a-rise">Sign in to rate groupmates and see your results.</p>
      {error && <Notice tone="red">{error}</Notice>}
      {!error && params.get('expired') && <Notice>You were signed out after a while away. Sign in again to continue.</Notice>}
      <form className="a-rise" style={{ '--d': '80ms' }} onSubmit={submit}>
        <TextField label="Email" type="email" autoComplete="email" {...bind('email')} />
        <PasswordField label="Password" autoComplete="current-password" {...bind('password')} />
        <Button type="submit" size="lg" block busy={loading}>{loading ? 'Signing in' : 'Sign in'}</Button>
      </form>
      <div className="a-rise" style={{ '--d': '160ms' }}><div className="auth__or">or</div><GoogleButton /></div>
    </>
  );
}
