import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage } from "../services/authService";
import { getMyIssues, type CreatedIssue } from "../services/issueService";

function MyIssuesPage() {
  const { accessToken, user } = useAuth();
  const [issues, setIssues] = useState<CreatedIssue[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!accessToken) return;
    let active = true;
    getMyIssues(accessToken)
      .then((items) => { if (active) setIssues(items); })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [accessToken]);

  if (!user || !accessToken) return <Navigate to="/login" replace />;

  return (
    <main className="auth-shell">
      <section className="history-card">
        <div className="history-heading">
          <div>
            <p className="eyebrow">Citizen workspace</p>
            <h1 className="auth-title">My reported issues</h1>
            <p className="auth-copy">Follow the reports submitted from your account.</p>
          </div>
          <Link className="primary-link" to="/issues/new">Report an issue</Link>
        </div>
        {loading && <p role="status" className="history-message">Loading your reports…</p>}
        {error && <p role="alert" className="form-error">{error}</p>}
        {!loading && !error && issues.length === 0 && (
          <div className="empty-state">
            <h2>No reports yet</h2>
            <p>When you report a civic issue, it will appear here.</p>
            <Link to="/issues/new">Create your first report</Link>
          </div>
        )}
        {!loading && issues.length > 0 && (
          <ul className="issue-list">
            {issues.map((issue) => (
              <li className="issue-item" key={issue.id}>
                <div className="issue-item-heading">
                  <h2>{issue.title}</h2>
                  <span className={`status-pill status-${issue.status.toLowerCase().replaceAll("_", "-")}`}>{issue.status.replaceAll("_", " ")}</span>
                </div>
                <p className="issue-category">{issue.categoryName} · #{issue.id}</p>
                <p className="issue-description">{issue.description}</p>
                <p className="issue-date">Submitted {new Date(issue.createdAt).toLocaleDateString()}</p>
              </li>
            ))}
          </ul>
        )}
        <p className="auth-switch"><Link to="/dashboard">Back to dashboard</Link></p>
      </section>
    </main>
  );
}

export default MyIssuesPage;
