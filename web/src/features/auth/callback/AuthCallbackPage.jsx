import { useEffect, useRef, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Button } from '../../../shared/components/ui';

/** Google sends people back here with ?token= on success or ?error= on failure. */
export default function AuthCallbackPage() {
  const [params] = useSearchParams();
  const { loginWithToken } = useAuth();
  const navigate = useNavigate();
  const token = params.get('token');
  const [error, setError] = useState(token ? '' : params.get('error') || 'Google didn’t send back a sign-in.');
  const started = useRef(false);

  useEffect(() => {
    if (!token || started.current) return;
    started.current = true;
    loginWithToken(token).then((result) => {
      if (result.success) navigate('/dashboard', { replace: true });
      else setError(result.message);
    });
  }, [token, loginWithToken, navigate]);

  if (!error) return <div role="status"><h1>Signing you in</h1><p>Finishing up with Google.</p></div>;
  return (
    <div role="alert">
      <h1>Google sign-in didn&apos;t work</h1>
      <p>{error}</p>
      <Button to="/login">Back to sign in</Button>
    </div>
  );
}
