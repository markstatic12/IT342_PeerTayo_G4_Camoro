import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell } from '@phosphor-icons/react';
import { listNotifications } from '../../features/notification/list/notificationService';
import { markNotificationAsRead } from '../../features/notification/markread/markReadService';
import { useAuth } from '../../features/auth/context/AuthContext';
import { timeAgo } from '../lib/format';
import { isFacilitator } from '../lib/forms';
import { Menu } from '../components/ui';

const OPENS = {
  EVALUATION_ASSIGNED: '/pending-evaluations',
  DEADLINE_REMINDER: '/pending-evaluations',
  DEADLINE_EXTENDED: '/pending-evaluations',
  RESULTS_PUBLISHED: '/my-results',
  FORM_CREATED: '/forms-created',
  SUBMISSION_RECEIVED: '/forms-created',
  ZERO_SUBMISSIONS: '/forms-created',
};

export default function NotificationMenu() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [items, setItems] = useState(null);

  const refresh = useCallback(() => {
    listNotifications().then(setItems, () => setItems((prev) => prev ?? []));
  }, []);

  useEffect(() => {
    refresh();
    const timer = setInterval(refresh, 60_000);
    return () => clearInterval(timer);
  }, [refresh]);

  const unread = items?.filter((n) => !n.isRead) ?? [];

  const markRead = async (list) => {
    const ids = new Set(list.map((n) => n.id));
    setItems((prev) => prev.map((n) => (ids.has(n.id) ? { ...n, isRead: true } : n)));
    const results = await Promise.allSettled(list.map((n) => markNotificationAsRead(n.id)));
    if (results.some((r) => r.status === 'rejected')) refresh();
  };

  const open = (n, close) => {
    if (!n.isRead) markRead([n]);
    const path = OPENS[n.type];
    if (path && (path !== '/forms-created' || isFacilitator(user))) navigate(path);
    close();
  };

  return (
    <Menu panelClass="menu notif" triggerClass="icon-btn tools__bell" onOpen={refresh}
      label={unread.length ? `Notifications, ${unread.length} unread` : 'Notifications'}
      trigger={<><Bell size={24} />{unread.length > 0 && <span className="notif__count num">{unread.length > 9 ? '9+' : unread.length}</span>}</>}>
      {(close) => (
        <>
          <div className="notif__head">
            <h2>Notifications</h2>
            {unread.length > 0 && <button type="button" className="text-btn" onClick={() => markRead(unread)}>Mark all as read</button>}
          </div>
          {items?.length ? (
            <ul className="notif__list">
              {items.map((n) => (
                <li key={n.id}>
                  <button type="button" className={n.isRead ? '' : 'is-unread'} onClick={() => open(n, close)}>
                    <span>{n.message}</span>
                    <span className="muted">{timeAgo(n.createdAt)}{!n.isRead && <span className="sr-only">, unread</span>}</span>
                  </button>
                </li>
              ))}
            </ul>
          ) : <p className="notif__empty">Nothing yet. New forms and results will show up here.</p>}
        </>
      )}
    </Menu>
  );
}
