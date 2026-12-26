import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/context/AuthContext';
import { Button, Dialog, Notice } from '../../shared/components/ui';

export default function FacilitatorDialog({ onClose }) {
  const { promoteToFacilitator } = useAuth();
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const promote = async () => {
    setBusy(true);
    const result = await promoteToFacilitator();
    if (result.success) navigate('/forms-created/new');
    else { setBusy(false); setError(result.message); }
  };

  return (
    <Dialog title="Send your own forms" onClose={onClose} footer={(
      <><Button variant="secondary" onClick={onClose}>Not now</Button><Button busy={busy} onClick={promote}>Turn on and make a form</Button></>
    )}>
      <p>Teachers and group leaders use this to choose who rates whom, set the deadline, and see everyone&apos;s results.</p>
      <p>It adds a Forms page to your account. Forms sent to you still work the same way.</p>
      {error && <Notice tone="red">{error}</Notice>}
    </Dialog>
  );
}
