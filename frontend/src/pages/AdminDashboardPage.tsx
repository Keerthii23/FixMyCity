import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage } from "../services/authService";
import { buildAdminDashboardCsv, getAdminCategoryBreakdown, getAdminDashboard, getAdminFeedbackSummary, type AdminDashboardOverview, type AdminFeedbackSummary, type CategoryIssueCount } from "../services/adminDashboardService";

function AdminDashboardPage() {
  const { user, accessToken } = useAuth();
  const [overview, setOverview] = useState<AdminDashboardOverview | null>(null);
  const [categoryBreakdown, setCategoryBreakdown] = useState<CategoryIssueCount[]>([]);
  const [feedbackSummary, setFeedbackSummary] = useState<AdminFeedbackSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!accessToken || !user || !["SYSTEM_ADMIN", "DEPARTMENT_ADMIN"].includes(user.role)) return;
    let active = true;
    Promise.all([getAdminDashboard(accessToken), getAdminCategoryBreakdown(accessToken), getAdminFeedbackSummary(accessToken)])
      .then(([data, categories, feedback]) => { if (active) { setOverview(data); setCategoryBreakdown(categories); setFeedbackSummary(feedback); } })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [accessToken, user?.role]);

  if (!user || !accessToken) return <Navigate to="/login" replace />;
  if (user.role !== "SYSTEM_ADMIN" && user.role !== "DEPARTMENT_ADMIN") {
    return <Navigate to="/dashboard" replace />;
  }

  function handleDownloadReport() {
    if (!overview) return;
    const csv = buildAdminDashboardCsv(overview, categoryBreakdown);
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `fixmycity-dashboard-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  }

  return (
    <main className="auth-shell">
      <section className="history-card" aria-labelledby="admin-dashboard-title">
        <p className="eyebrow">{overview?.scope === "DEPARTMENT" ? "Department overview" : "Administration overview"}</p>
        <h1 id="admin-dashboard-title" className="auth-title">Civic issue dashboard</h1>
        {loading && <p role="status" className="history-message">Loading dashboard metrics…</p>}
        {error && <p role="alert" className="form-error">{error}</p>}
        {overview && (
          <>
            <p className="auth-copy">
              {overview.scope === "SYSTEM_WIDE" ? "System-wide metrics" :
                overview.scope === "DEPARTMENT" ? overview.departmentName : "No department is assigned to this account."}
            </p>
            <div className="dashboard-actions" aria-label="Dashboard totals">
              <article className="issue-item">
                <p className="eyebrow">Total issues</p>
                <h2>{overview.totalIssues}</h2>
              </article>
              <article className="issue-item">
                <p className="eyebrow">{overview.scope === "SYSTEM_WIDE" ? "Total accounts" : "Department accounts"}</p>
                <h2>{overview.totalAccounts}</h2>
              </article>
            </div>
            <button className="secondary-link" type="button" onClick={handleDownloadReport}>Download CSV report</button>
            {feedbackSummary && <>
              <h2 className="section-title">Citizen resolution feedback</h2>
              <div className="dashboard-actions" aria-label="Resolution feedback summary">
                <article className="issue-item"><p className="eyebrow">Responses</p><h3>{feedbackSummary.totalResponses}</h3></article>
                <article className="issue-item"><p className="eyebrow">Average rating</p><h3>{feedbackSummary.averageRating.toFixed(2)} / 5</h3></article>
              </div>
              <ul className="issue-list" aria-label="Feedback rating distribution">
                {[5, 4, 3, 2, 1].map((rating) => <li className="issue-item" key={rating}>
                  <span>{rating} star{rating === 1 ? "" : "s"}</span><strong>{feedbackSummary.ratingCounts[String(rating)] ?? 0}</strong>
                </li>)}
              </ul>
            </>}
            <h2 className="section-title">Issues by category</h2>
            {categoryBreakdown.length === 0 ? <p className="auth-copy">No categorized issues are available in this scope.</p> : (
              <ul className="issue-list">
                {categoryBreakdown.map((category) => <li className="issue-item" key={category.categoryName}>
                  <span>{category.categoryName}</span><strong>{category.issueCount}</strong>
                </li>)}
              </ul>
            )}
            <h2 className="section-title">Issues by status</h2>
            <ul className="issue-list">
              {Object.entries(overview.issuesByStatus).map(([status, count]) => (
                <li className="issue-item" key={status}>
                  <span>{status.replaceAll("_", " ")}</span>
                  <strong>{count}</strong>
                </li>
              ))}
            </ul>
            <p className="issue-date">Updated {new Date(overview.generatedAt).toLocaleString()}</p>
          </>
        )}
        <p className="auth-switch"><Link to="/dashboard">Back to dashboard</Link></p>
      </section>
    </main>
  );
}
export default AdminDashboardPage;
