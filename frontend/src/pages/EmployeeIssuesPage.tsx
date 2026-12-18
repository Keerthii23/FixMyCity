import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage } from "../services/authService";
import { getEmployeeIssues, type CreatedIssue, type IssuePage } from "../services/issueService";

const PAGE_SIZE = 10;

function EmployeeIssuesPage() {
  const { user, accessToken } = useAuth();
  const [result, setResult] = useState<IssuePage<CreatedIssue> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!accessToken || user?.role !== "EMPLOYEE") return;
    let active = true;
    setLoading(true);
    setError("");
    getEmployeeIssues(accessToken, page, PAGE_SIZE)
      .then((response) => { if (active) setResult(response); })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [accessToken, page, user?.role]);

  if (!user || !accessToken) return <Navigate to="/login" replace />;
  if (user.role !== "EMPLOYEE") return <Navigate to="/dashboard" replace />;

  return (
    <main className="auth-shell">
      <section className="history-card" aria-labelledby="employee-issues-title">
        <div className="history-heading">
          <div>
            <p className="eyebrow">Employee workspace</p>
            <h1 id="employee-issues-title" className="auth-title">My assigned issues</h1>
            <p className="auth-copy">{result?.totalElements ?? 0} issue{result?.totalElements === 1 ? "" : "s"} assigned to your account.</p>
          </div>
        </div>
        {loading && <p role="status" className="history-message">Loading your assigned issues…</p>}
        {error && <p role="alert" className="form-error">{error}</p>}
        {!loading && !error && result?.items.length === 0 && (
          <div className="empty-state">
            <h2>No assigned issues</h2>
            <p>New assignments from your department will appear here.</p>
          </div>
        )}
        {!loading && result && result.items.length > 0 && (
          <>
            <ul className="issue-list">
              {result.items.map((issue) => (
                <li className="issue-item" key={issue.id}>
                  <div className="issue-item-heading">
                    <h2>{issue.title}</h2>
                    <span className={`status-pill status-${issue.status.toLowerCase().replaceAll("_", "-")}`}>
                      {issue.status.replaceAll("_", " ")}
                    </span>
                  </div>
                  <p className="issue-category">{issue.categoryName} · #{issue.id}</p>
                  <p className="issue-description">{issue.description}</p>
                  <p className="issue-date">Department: {issue.assignedDepartmentName ?? "Not available"}</p>
                  <p className="issue-date">Reported {new Date(issue.createdAt).toLocaleDateString()}</p>
                </li>
              ))}
            </ul>
            <div className="dashboard-actions" aria-label="Issue queue pagination">
              <button className="secondary-link" type="button" disabled={result.first || loading}
                onClick={() => setPage((current) => Math.max(0, current - 1))}>Previous</button>
              <span className="role-label">Page {result.page + 1} of {Math.max(result.totalPages, 1)}</span>
              <button className="secondary-link" type="button" disabled={result.last || loading}
                onClick={() => setPage((current) => current + 1)}>Next</button>
            </div>
          </>
        )}
        <p className="auth-switch"><Link to="/dashboard">Back to dashboard</Link></p>
      </section>
    </main>
  );
}
export default EmployeeIssuesPage;
