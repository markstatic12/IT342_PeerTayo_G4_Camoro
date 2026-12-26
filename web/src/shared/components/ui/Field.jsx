import { useId, useState } from 'react';
import { Eye, EyeSlash } from '@phosphor-icons/react';

/** Label, control, hint and error, wired together for screen readers. */
export function Field({ label, hint, error, optional, children }) {
  const id = useId();
  const noteId = `${id}-note`;
  return (
    <div className={`field${error ? ' field--error' : ''}`}>
      <label className="field__label" htmlFor={id}>
        {label}{optional && <span className="muted"> (optional)</span>}
      </label>
      {children({ id, 'aria-invalid': !!error, 'aria-describedby': error || hint ? noteId : undefined })}
      {(error || hint) && <div id={noteId} className={error ? 'field__error' : 'field__hint'}>{error || hint}</div>}
    </div>
  );
}

export function TextField({ label, hint, error, optional, multiline, ...rest }) {
  return (
    <Field label={label} hint={hint} error={error} optional={optional}>
      {(a11y) => (multiline
        ? <textarea className="input" rows={4} {...a11y} {...rest} />
        : <input className="input" type="text" {...a11y} {...rest} />)}
    </Field>
  );
}

export function PasswordField({ label, hint, error, ...rest }) {
  const [shown, setShown] = useState(false);
  return (
    <Field label={label} hint={hint} error={error}>
      {(a11y) => (
        <div className="input-wrap">
          <input className="input" type={shown ? 'text' : 'password'} {...a11y} {...rest} />
          <button type="button" className="icon-btn input-wrap__btn" onClick={() => setShown((s) => !s)}
            aria-label={shown ? 'Hide password' : 'Show password'}>
            {shown ? <EyeSlash size={20} /> : <Eye size={20} />}
          </button>
        </div>
      )}
    </Field>
  );
}
