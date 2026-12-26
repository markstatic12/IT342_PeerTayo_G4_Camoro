import { Question } from '@phosphor-icons/react';
import { askTayo } from './guides';

export default function GuideButton() {
  return <button type="button" className="icon-btn guide-btn" aria-label="Explain this screen" title="Explain this screen" onClick={askTayo}><Question size={23} weight="bold" /></button>;
}
