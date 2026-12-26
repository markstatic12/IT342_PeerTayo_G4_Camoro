import { useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Button, Notice, PasswordField, TextField } from '../../../shared/components/ui';
import GoogleButton from '../GoogleButton';

export default function RegisterPage() {
  const { register, loading } = useAuth();
  const { draft, bind, slip } = useOutletContext();
  const [error, setError] = useState('');
  const left = 6 - draft.password.length;

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    if (left > 0) { setError('Your password needs at least 6 characters.'); slip(); return; }
    const result = await register(draft.firstName.trim(), draft.lastName.trim(), draft.email.trim(), draft.password);
    if (!result.success) { setError(result.message); slip(); }
  };

  return (
    <>
      <h1 className="a-rise">First, who are you?</h1>
      <p className="auth__sub a-rise">Use the name your groupmates know. They&apos;ll see it on their forms.</p>
      {error && <Notice tone="red">{error}</Notice>}
      <form className="a-rise" style={{ '--d': '80ms' }} onSubmit={submit}>
        <div className="auth__pair">
          <TextField label="First name" autoComplete="given-name" maxLength={100} {...bind('firstName')} />
          <TextField label="Last name" autoComplete="family-name" maxLength={100} {...bind('lastName')} />
        </div>
        <TextField label="Email" type="email" autoComplete="email" {...bind('email')} />
        <PasswordField label="Password" autoComplete="new-password" maxLength={100}
          hint={left > 0 && left < 6 ? `${left} more to go` : 'At least 6 characters'} {...bind('password')} />
        <Button type="submit" size="lg" block busy={loading}>{loading ? 'Creating account' : 'Create account'}</Button>
      </form>
      <div className="a-rise" style={{ '--d': '160ms' }}><div className="auth__or">or</div><GoogleButton /></div>
    </>
  );
}
