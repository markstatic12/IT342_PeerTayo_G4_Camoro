import { useCallback, useEffect, useState } from 'react';
import { CheckCircle, WarningCircle, X } from '@phosphor-icons/react';
import { ToastContext } from './toastContext';

export default function ToastProvider({ children }) {
  const [current, setCurrent] = useState(null);
  const toast = useCallback((message, tone = 'ok') => setCurrent({ message, tone, id: Date.now() }), []);

  useEffect(() => {
    if (!current) return undefined;
    const timer = setTimeout(() => setCurrent(null), current.tone === 'error' ? 8000 : 4500);
    return () => clearTimeout(timer);
  }, [current]);

  return (
    <ToastContext.Provider value={toast}>
      {children}
      <div className="toast-region" role="status" aria-live="polite">
        {current && (
          <div key={current.id} className={`toast toast--${current.tone}`}>
            {current.tone === 'error' ? <WarningCircle size={22} weight="fill" /> : <CheckCircle size={22} weight="fill" />}
            <span>{current.message}</span>
            <button type="button" className="icon-btn" aria-label="Dismiss" onClick={() => setCurrent(null)}><X size={16} weight="bold" /></button>
          </div>
        )}
      </div>
    </ToastContext.Provider>
  );
}
