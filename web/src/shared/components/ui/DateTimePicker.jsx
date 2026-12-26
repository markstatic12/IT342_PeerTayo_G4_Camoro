import { useEffect, useRef, useState } from 'react';
import { CalendarBlank, CaretLeft, CaretRight } from '@phosphor-icons/react';
import { toLocalInput } from '../../lib/format';
import Button from './Button';
import Menu from './Menu';

const WEEK = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
const HALF_HOURS = Array.from({ length: 48 }, (_, i) => `${String(Math.floor(i / 2)).padStart(2, '0')}:${i % 2 ? '30' : '00'}`);
const LAST = '23:59';

const dayKey = (d) => toLocalInput(d).slice(0, 10);
const shift = (date, days) => { const d = new Date(date); d.setDate(d.getDate() + days); return d; };
const monthOf = (d) => new Date(d.getFullYear(), d.getMonth(), 1);
const clock = (time) => new Date(`2000-01-01T${time}`).toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' });
const readable = (value) => new Date(value).toLocaleString('en-US', { weekday: 'short', month: 'short', day: 'numeric', year: 'numeric', hour: 'numeric', minute: '2-digit' });

function Calendar({ value, onChange, close }) {
  const [day, time] = value ? value.split('T') : ['', LAST];
  const [cursor, setCursor] = useState(() => (value ? new Date(value) : new Date()));
  const [way, setWay] = useState(0);
  const grid = useRef(null);
  const times = useRef(null);
  const steer = useRef(false);

  const now = new Date();
  const today = dayKey(now);
  const month = monthOf(cursor);
  const first = shift(month, -month.getDay());
  const days = Array.from({ length: 42 }, (_, i) => shift(first, i));
  const slots = [...new Set([...HALF_HOURS, LAST, time])].sort();
  const isGone = (slot) => day === today && new Date(`${day}T${slot}`) <= now;

  useEffect(() => { times.current?.querySelector('[aria-selected="true"]')?.scrollIntoView({ block: 'center', inline: 'center' }); }, []);
  useEffect(() => { if (steer.current) grid.current?.querySelector('[tabindex="0"]')?.focus(); steer.current = false; }, [cursor]);

  const goTo = (date) => {
    const next = dayKey(date) < today ? now : date;
    setWay(monthOf(next) - month);
    setCursor(next);
  };
  const turn = (by) => goTo(new Date(month.getFullYear(), month.getMonth() + by, 1));
  const onKeyDown = (e) => {
    const step = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 }[e.key];
    if (!step) return;
    e.preventDefault();
    steer.current = true;
    goTo(shift(cursor, step));
  };

  return (
    <>
      <div className="cal__month">
        <header>
          <b aria-live="polite">{month.toLocaleDateString('en-US', { month: 'long', year: 'numeric' })}</b>
          <button type="button" className="icon-btn" aria-label="Previous month" disabled={month <= monthOf(now)} onClick={() => turn(-1)}><CaretLeft size={18} weight="bold" /></button>
          <button type="button" className="icon-btn" aria-label="Next month" onClick={() => turn(1)}><CaretRight size={18} weight="bold" /></button>
        </header>
        <div className="cal__week" aria-hidden="true">{WEEK.map((d) => <span key={d}>{d}</span>)}</div>
        <div key={+month} ref={grid} className={`cal__days${way ? (way > 0 ? ' from-right' : ' from-left') : ''}`} role="group" aria-label="Day" onKeyDown={onKeyDown}>
          {days.map((d) => {
            const key = dayKey(d);
            return (
              <button key={key} type="button" className={`${d.getMonth() !== month.getMonth() ? 'is-out' : ''}${key === today ? ' is-today' : ''}`}
                disabled={key < today} aria-pressed={key === day} tabIndex={key === dayKey(cursor) ? 0 : -1}
                aria-label={d.toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' })}
                onClick={() => { goTo(d); onChange(`${key}T${time}`); }}>{d.getDate()}</button>
            );
          })}
        </div>
      </div>
      <div className="cal__times" ref={times} role="listbox" aria-label="Time">
        {slots.map((slot) => (
          <button key={slot} type="button" role="option" aria-selected={slot === time} disabled={isGone(slot)}
            onClick={() => onChange(`${day || dayKey(cursor)}T${slot}`)}>{clock(slot)}</button>
        ))}
      </div>
      <footer><span className="num">{value ? readable(value) : 'Pick a day'}</span><Button size="sm" onClick={close}>Done</Button></footer>
    </>
  );
}

/** Date and time in one panel. Value is "YYYY-MM-DDTHH:mm" in local time, or empty. */
export default function DateTimePicker({ value, onChange, ...a11y }) {
  return (
    <Menu align="left" panelClass="menu cal" triggerClass={`input cal__field${value ? '' : ' is-empty'}`} triggerProps={{ ...a11y, 'aria-haspopup': 'dialog' }}
      trigger={<><CalendarBlank size={21} aria-hidden="true" /><span className="num">{value ? readable(value) : 'Pick a day and time'}</span></>}>
      {(close) => <Calendar value={value} onChange={onChange} close={close} />}
    </Menu>
  );
}
