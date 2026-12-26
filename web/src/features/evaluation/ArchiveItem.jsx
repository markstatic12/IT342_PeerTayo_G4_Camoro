import { Archive } from '@phosphor-icons/react';

/** Archive in a form's menu. `wait` says what has to happen first; while there is one, it can't be pressed. */
export default function ArchiveItem({ wait, onClick }) {
  return (
    <button type="button" disabled={!!wait} onClick={onClick}>
      <Archive size={20} /><span>Archive{wait && <small>{wait}</small>}</span>
    </button>
  );
}
