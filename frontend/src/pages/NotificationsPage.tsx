import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage } from "../services/authService";
import {
  getNotifications,
  getUnreadNotificationCount,
  markAllNotificationsRead,
  markNotificationRead,
  type NotificationItem,
  type NotificationPage
} from "../services/notificationService";

const PAGE_SIZE = 10;

function NotificationsPage() {
  const { user, accessToken } = useAuth();
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [updating, setUpdating] = useState(false);
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [typeFilter, setTypeFilter] = useState("ALL");
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    if (!accessToken) return;
    let active = true;
    getUnreadNotificationCount(accessToken)
      .then((count) => { if (active) setUnreadCount(count); })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); });
    return () => { active = false; };
  }, [accessToken]);

  useEffect(() => {
    if (!accessToken) return;
    let active = true;
    setLoading(true);
    getNotifications(accessToken, page, PAGE_SIZE, unreadOnly, typeFilter === "ALL" ? undefined : typeFilter)
      .then((result: NotificationPage) => {
        if (!active) return;
        setNotifications(result.content);
        setTotalPages(result.totalPages);
        setTotalElements(result.totalElements);
      })
      .catch((requestError: unknown) => {
        if (active) setError(getApiErrorMessage(requestError));
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [accessToken, page, unreadOnly, typeFilter]);

  if (!user || !accessToken) return <Navigate to="/login" replace />;
  const token = accessToken;

  async function handleMarkRead(id: number) {
    setError("");
    try {
      const wasUnread = notifications.some((item) => item.id === id && !item.read);
      const updated = await markNotificationRead(token, id);
      setNotifications((current) => current.map((item) => item.id === id ? updated : item));
      if (wasUnread) setUnreadCount((current) => Math.max(0, current - 1));
    } catch (requestError) {
      setError(getApiErrorMessage(requestError));
    }
  }

  async function handleMarkAllRead() {
    setError("");
    setUpdating(true);
    try {
      await markAllNotificationsRead(token);
      setUnreadCount(0);
      if (unreadOnly) {
        setNotifications([]);
        setTotalElements(0);
        setTotalPages(0);
      } else {
        setNotifications((current) => current.map((item) => ({ ...item, read: true, readAt: new Date().toISOString() })));
      }
    } catch (requestError) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setUpdating(false);
    }
  }

  return (
    <main className="auth-shell">
      <section className="history-card" aria-labelledby="notifications-title">
        <div className="history-heading">
          <div>
            <p className="eyebrow">Citizen workspace</p>
            <h1 id="notifications-title" className="auth-title">Notifications</h1>
            <p className="auth-copy">{unreadCount} unread notification{unreadCount === 1 ? "" : "s"} · {totalElements} notification{totalElements === 1 ? "" : "s"} in this view.</p>
          </div>
          <div className="dashboard-actions">
            <label>Type <select aria-label="Filter notifications by type" value={typeFilter}
              onChange={(event) => { setTypeFilter(event.target.value); setPage(0); }}>
              <option value="ALL">All types</option><option value="ISSUE_STATUS_CHANGED">Issue status changes</option>
              <option value="GENERAL">General</option>
            </select></label>
            <button className="secondary-link" type="button" aria-pressed={unreadOnly}
              onClick={() => { setPage(0); setUnreadOnly((current) => !current); }}>
              {unreadOnly ? "Show all notifications" : "Show unread only"}
            </button>
            <button className="secondary-link" type="button" onClick={handleMarkAllRead}
              disabled={unreadCount === 0 || updating}>
              {updating ? "Updating…" : "Mark all as read"}
            </button>
          </div>
        </div>
        {loading && <p role="status" className="history-message">Loading notifications…</p>}
        {error && <p role="alert" className="form-error">{error}</p>}
        {!loading && !error && notifications.length === 0 && (
          <div className="empty-state">
            <h2>You are all caught up</h2>
            <p>Updates about your reported civic issues will appear here.</p>
          </div>
        )}
        {!loading && notifications.length > 0 && (
          <ul className="issue-list">
            {notifications.map((item) => (
              <li className="issue-item" key={item.id}>
                <div className="issue-item-heading">
                  <h2>{item.title}</h2>
                  <span className={item.read ? "status-pill" : "status-pill status-in-progress"}>
                    {item.read ? "Read" : "Unread"}
                  </span>
                </div>
                <p className="issue-description">{item.message}</p>
                {item.issueId !== null && <p className="issue-category">Related issue #{item.issueId} · <Link to="/issues/mine" aria-label={`View report #${item.issueId}`}>View report</Link></p>}
                <p className="issue-date">{new Date(item.createdAt).toLocaleString()}</p>
                {!item.read && (
                  <button className="secondary-link" type="button" onClick={() => void handleMarkRead(item.id)}>
                    Mark as read
                  </button>
                )}
              </li>
            ))}
          </ul>
        )}
        {totalPages > 1 && (
          <nav className="dashboard-actions" aria-label="Notification pages">
            <button className="secondary-link" type="button" onClick={() => setPage((current) => Math.max(0, current - 1))}
              disabled={loading || page === 0}>Previous</button>
            <span aria-live="polite">Page {page + 1} of {totalPages}</span>
            <button className="secondary-link" type="button" onClick={() => setPage((current) => Math.min(totalPages - 1, current + 1))}
              disabled={loading || page >= totalPages - 1}>Next</button>
          </nav>
        )}
        <p className="auth-switch"><Link to="/dashboard">Back to dashboard</Link></p>
      </section>
    </main>
  );
}
export default NotificationsPage;
