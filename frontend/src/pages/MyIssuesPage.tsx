import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage } from "../services/authService";
import { getIssueCategories, searchMyIssues, type CreatedIssue, type IssueCategory } from "../services/issueService";

const PAGE_SIZE = 10;

function MyIssuesPage() {
  const { accessToken, user } = useAuth();
  const [issues, setIssues] = useState<CreatedIssue[]>([]);
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [priorityFilter, setPriorityFilter] = useState("ALL");
  const [categoryFilter, setCategoryFilter] = useState("ALL");
  const [categories, setCategories] = useState<IssueCategory[]>([]);
  const [categoryLoadError, setCategoryLoadError] = useState("");
  const [createdFrom, setCreatedFrom] = useState("");
  const [createdTo, setCreatedTo] = useState("");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    getIssueCategories()
      .then((result) => { if (active) setCategories(result); })
      .catch(() => { if (active) setCategoryLoadError("Issue categories are currently unavailable."); });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!accessToken) return;
    let active = true;
    setLoading(true);
    setError("");
    searchMyIssues(accessToken, {
      page,
      size: PAGE_SIZE,
      ...(statusFilter !== "ALL" ? { status: statusFilter } : {}),
      ...(priorityFilter !== "ALL" ? { priority: priorityFilter } : {}),
      ...(categoryFilter !== "ALL" ? { categoryId: Number(categoryFilter) } : {}),
      ...(createdFrom ? { createdFrom: new Date(`${createdFrom}T00:00:00`).toISOString() } : {}),
      ...(createdTo ? { createdTo: new Date(`${createdTo}T23:59:59.999`).toISOString() } : {})
    })
      .then((result) => {
        if (!active) return;
        setIssues(result.items);
        setTotalPages(result.totalPages);
        setTotalElements(result.totalElements);
      })
      .catch((requestError: unknown) => {
        if (active) setError(getApiErrorMessage(requestError));
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [accessToken, page, statusFilter, priorityFilter, categoryFilter, createdFrom, createdTo]);

  if (!user || !accessToken) return <Navigate to="/login" replace />;

  function updateStatusFilter(value: string) {
    setStatusFilter(value);
    setPage(0);
  }

  function updatePriorityFilter(value: string) {
    setPriorityFilter(value);
    setPage(0);
  }

  function updateCategoryFilter(value: string) {
    setCategoryFilter(value);
    setPage(0);
  }

  function updateCategoryFilter(value: string) {
    setCategoryFilter(value);
    setPage(0);
  }

  function updateCreatedFrom(value: string) {
    setCreatedFrom(value);
    setPage(0);
  }

  function updateCreatedTo(value: string) {
    setCreatedTo(value);
    setPage(0);
  }

  function clearFilters() {
    setStatusFilter("ALL");
    setPriorityFilter("ALL");
    setCategoryFilter("ALL");
    setCreatedFrom("");
    setCreatedTo("");
    setPage(0);
  }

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
        <div className="dashboard-actions" aria-label="Issue filters">
          <label>
            Status
            <select aria-label="Filter by status" value={statusFilter}
              onChange={(event) => updateStatusFilter(event.target.value)}>
              <option value="ALL">All statuses</option>
              <option value="OPEN">Open</option>
              <option value="IN_REVIEW">In review</option>
              <option value="ASSIGNED">Assigned</option>
              <option value="IN_PROGRESS">In progress</option>
              <option value="RESOLVED">Resolved</option>
              <option value="REJECTED">Rejected</option>
            </select>
          </label>
          <label>
            Priority
            <select aria-label="Filter by priority" value={priorityFilter}
              onChange={(event) => updatePriorityFilter(event.target.value)}>
              <option value="ALL">All priorities</option>
              <option value="LOW">Low</option>
              <option value="MEDIUM">Medium</option>
              <option value="HIGH">High</option>
              <option value="URGENT">Urgent</option>
            </select>
          </label>
          <label>
            Category
            <select aria-label="Filter by category" value={categoryFilter}
              onChange={(event) => updateCategoryFilter(event.target.value)}>
              <option value="ALL">All categories</option>
              {categories.map((category) => (
                <option key={category.id} value={category.id}>{category.name}</option>
              ))}
            </select>
          </label>
          <label>
            Submitted from
            <input aria-label="Filter submitted from" type="date" value={createdFrom}
              max={createdTo || undefined} onChange={(event) => updateCreatedFrom(event.target.value)} />
          </label>
          <label>
            Submitted to
            <input aria-label="Filter submitted to" type="date" value={createdTo}
              min={createdFrom || undefined} onChange={(event) => updateCreatedTo(event.target.value)} />
          </label>
          <button className="secondary-link" type="button"
            disabled={statusFilter === "ALL" && priorityFilter === "ALL" && categoryFilter === "ALL" && !createdFrom && !createdTo}
            onClick={clearFilters}>Clear filters</button>
          <span>{totalElements} report{totalElements === 1 ? "" : "s"}</span>
          {categoryLoadError && <span role="status">{categoryLoadError}</span>}
        </div>
        {loading && <p role="status" className="history-message">Loading your reports…</p>}
        {error && <p role="alert" className="form-error">{error}</p>}
        {!loading && !error && issues.length === 0 && (
          <div className="empty-state">
            <h2>{statusFilter === "ALL" && priorityFilter === "ALL" && categoryFilter === "ALL" && !createdFrom && !createdTo ? "No reports yet" : "No matching reports"}</h2>
            <p>{statusFilter === "ALL" && priorityFilter === "ALL" && !createdFrom && !createdTo
              ? "When you report a civic issue, it will appear here."
              : "Try changing or clearing your filters to see more reports."}</p>
            <Link to="/issues/new">Create a report</Link>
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
                <p className="issue-category">{issue.categoryName} · #{issue.id} · {issue.priority}</p>
                <p className="issue-description">{issue.description}</p>
                <p className="issue-date">Submitted {new Date(issue.createdAt).toLocaleDateString()}</p>
              </li>
            ))}
          </ul>
        )}
        {totalPages > 1 && (
          <nav className="dashboard-actions" aria-label="Issue report pages">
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

export default MyIssuesPage;
