import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage } from "../services/authService";
import {
  getNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  type NotificationItem
} from "../services/notificationService";

function NotificationsPage() {
  const { user, accessToken } = useAuth();
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [updating, setUpdating] = useState(false);

  useEffect(() => {
    if (!accessToken) return;
    let active = true;
    getNotifications(accessToken)
      .then((items) => { if (active) setNotifications(items); })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [accessToken]);

  if (!user || !accessToken) return <Navigate to="/login" replace />;
  const token = accessToken;

  const unreadCount = notifications.filter((item) => !item.read).length;

  async function handleMarkRead(id: number) {
    setError("");
    try {
      const updated = await markNotificationRead(token, id);
      setNotifications((current) => current.map((item) => item.id === id ? updated : item));
    } catch (requestError) {
      setError(getApiErrorMessage(requestError));
    }
  }

  async function handleMarkAllRead() {
    setError("");
    setUpdating(true);
    try {
      await markAllNotificationsRead(token);
      setNotifications((current) => current.map((item) => ({ ...item, read: true, readAt: new Date().toISOString() })));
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
            <p className="auth-copy">{unreadCount} unread notification{unreadCount === 1 ? "" : "s"}.</p>
          </div>
          <div className="dashboard-actions">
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
                {item.issueId !== null && <p className="issue-category">Related issue #{item.issueId}</p>}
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
        <p className="auth-switch"><Link to="/dashboard">Back to dashboard</Link></p>
      </section>
    </main>
  );
}
export default NotificationsPage;
