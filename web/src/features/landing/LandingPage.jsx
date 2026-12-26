import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../auth/context/AuthContext';
import Logo from '../../shared/brand/Logo';
import { Button } from '../../shared/components/ui';
import Hero from './Hero';
import { ClassRecord, Comments, Ending } from './Proof';
import Steps from './Steps';
import '../evaluation/evaluation.css';
import './LandingPage.css';

export default function LandingPage() {
  const { isAuthenticated } = useAuth();
  const [step, setStep] = useState(0);
  const tryIt = () => setStep(1);
  const start = isAuthenticated ? { to: '/dashboard', label: 'Open PeerTayo' } : { to: '/register', label: 'Create an account' };
  return (
    <div className="landing">
      <header className="l-nav">
        <Logo size={30} />
        <nav aria-label="On this page"><a href="#how">How it works</a><a href="#how" onClick={tryIt}>Try it</a><a href="#teachers">For teachers</a></nav>
        <div className="l-nav__end">
          {!isAuthenticated && <Link to="/login">Sign in</Link>}
          <Button to={start.to} variant="secondary">{start.label}</Button>
        </div>
      </header>
      <main>
        <Hero start={start} onTry={tryIt} />
        <Steps start={start} step={step} onStep={setStep} />
        <ClassRecord />
        <Comments />
      </main>
      <Ending start={start} />
    </div>
  );
}
