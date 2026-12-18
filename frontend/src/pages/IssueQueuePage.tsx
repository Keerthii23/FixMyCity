import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage } from "../services/authService";
import { getAssignedIssueStatusHistory, updateIssueStatus, type CreatedIssue, type IssuePage, type IssueStatusHistoryEntry } from "../services/issueService";

const PAGE_SIZE = 10;
type QueueRole = "EMPLOYEE" | "DEPARTMENT_ADMIN";

interface IssueQueuePageProps {
  role: QueueRole;
  title: string;
  emptyTitle: string;
  emptyDescription: string;
  loadPage: (token: string, page: number, size: number, status?: string, priority?: string, query?: string) => Promise<IssuePage<CreatedIssue>>;
}

function IssueQueuePage({ role, title, emptyTitle, emptyDescription, loadPage }: IssueQueuePageProps) {
  const { user, accessToken } = useAuth();
  const [result, setResult] = useState<IssuePage<CreatedIssue> | null>(null);
  const [page, setPage] = useState(0);
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [priorityFilter, setPriorityFilter] = useState("ALL");
  const [searchInput, setSearchInput] = useState("");
  const [searchQuery, setSearchQuery] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [updatingIssueId, setUpdatingIssueId] = useState<number | null>(null);
  const [historyByIssue, setHistoryByIssue] = useState<Record<number, IssueStatusHistoryEntry[]>>({});
  const [expandedHistoryId, setExpandedHistoryId] = useState<number | null>(null);
  const [historyLoadingId, setHistoryLoadingId] = useState<number | null>(null);
  const [historyError, setHistoryError] = useState("");

  useEffect(() => {
    if (!accessToken || user?.role !== role) return;
    let active = true;
    setLoading(true);
    setError("");
    loadPage(accessToken, page, PAGE_SIZE, statusFilter === "ALL" ? undefined : statusFilter, priorityFilter === "ALL" ? undefined : priorityFilter, searchQuery || undefined)
      .then((response) => { if (active) setResult(response); })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [accessToken, page, user?.role, role, loadPage, statusFilter, priorityFilter, searchQuery]);


  async function handleStatusUpdate(issue: CreatedIssue, nextStatus: "IN_PROGRESS" | "RESOLVED") {
    if (!accessToken) return;
    setError("");
    setUpdatingIssueId(issue.id);
    const comment = nextStatus === "IN_PROGRESS"
      ? "Work started by assigned staff."
      : "Issue marked as resolved by assigned staff.";
    try {
      const updated = await updateIssueStatus(accessToken, issue.id, nextStatus, comment);
      setResult((current) => current ? {
        ...current,
        items: current.items.map((item) => item.id === issue.id ? updated : item)
      } : current);
    } catch (requestError) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setUpdatingIssueId(null);
    }
  }

  async function toggleHistory(issueId: number) {
    if (expandedHistoryId === issueId) { setExpandedHistoryId(null); setHistoryError(""); return; }
    setExpandedHistoryId(issueId);
    setHistoryError("");
    if (role !== "EMPLOYEE" || historyByIssue[issueId] || !accessToken) return;
    setHistoryLoadingId(issueId);
    try {
      const history = await getAssignedIssueStatusHistory(accessToken, issueId);
      setHistoryByIssue((current) => ({ ...current, [issueId]: history }));
    } catch (requestError) {
      setHistoryError(getApiErrorMessage(requestError));
    } finally {
      setHistoryLoadingId(null);
    }
  }

  if (!user || !accessToken) return <Navigate to="/login" replace />;
  if (user.role !== role) return <Navigate to="/dashboard" replace />;

  return (
    <main className="auth-shell">
      <section className="history-card" aria-labelledby="issue-queue-title">
        <div className="history-heading">
          <div>
            <p className="eyebrow">{role === "EMPLOYEE" ? "Employee workspace" : "Department workspace"}</p>
            <h1 id="issue-queue-title" className="auth-title">{title}</h1>
            <p className="auth-copy">{result?.totalElements ?? 0} issue{result?.totalElements === 1 ? "" : "s"} in this queue.</p>
          </div>
        </div>
        <div className="dashboard-actions" aria-label={role === "EMPLOYEE" ? "Employee issue filters" : "Department issue filters"}>
          <label>Search <input type="search" aria-label={role === "EMPLOYEE" ? "Search assigned issues" : "Search department issues"}
            value={searchInput} maxLength={120} placeholder="Search title or description"
            onChange={(event) => setSearchInput(event.target.value)} /></label>
          <button className="secondary-link" type="button" disabled={searchInput.trim().length < 3 || searchInput.trim().length > 120}
            onClick={() => { setSearchQuery(searchInput.trim()); setPage(0); }}>Search queue</button>
            <label>Status <select aria-label={`Filter ${role === "EMPLOYEE" ? "assigned" : "department"} issues by status`} value={statusFilter}
              onChange={(event) => { setStatusFilter(event.target.value); setPage(0); }}>
              <option value="ALL">All statuses</option><option value="ASSIGNED">Assigned</option>
              <option value="IN_PROGRESS">In progress</option><option value="RESOLVED">Resolved</option><option value="REJECTED">Rejected</option>
            </select></label>
            <label>Priority <select aria-label={`Filter ${role === "EMPLOYEE" ? "assigned" : "department"} issues by priority`} value={priorityFilter}
              onChange={(event) => { setPriorityFilter(event.target.value); setPage(0); }}>
              <option value="ALL">All priorities</option><option value="LOW">Low</option>
              <option value="MEDIUM">Medium</option><option value="HIGH">High</option><option value="URGENT">Urgent</option>
            </select></label>
            <button className="secondary-link" type="button" disabled={statusFilter === "ALL" && priorityFilter === "ALL" && !searchQuery}
              onClick={() => { setStatusFilter("ALL"); setPriorityFilter("ALL"); setSearchInput(""); setSearchQuery(""); setPage(0); }}>Clear filters</button>
        </div>
        {loading && <p role="status" className="history-message">Loading assigned issues…</p>}
        {error && <p role="alert" className="form-error">{error}</p>}
        {!loading && !error && result?.items.length === 0 && (
          <div className="empty-state">
            <h2>{emptyTitle}</h2>
            <p>{emptyDescription}</p>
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
                  <p className="issue-date">Assigned employee: {issue.assignedEmployeeName ?? "Not available"}</p>
                  <p className="issue-date">Reported {new Date(issue.createdAt).toLocaleDateString()}</p>
                  {role === "EMPLOYEE" && (
                    <>
                      <button className="secondary-link" type="button" aria-expanded={expandedHistoryId === issue.id}
                        onClick={() => void toggleHistory(issue.id)}>
                        {expandedHistoryId === issue.id ? "Hide status history" : "View status history"}
                      </button>
                      {expandedHistoryId === issue.id && (
                        <section aria-label={`Status history for ${issue.title}`}>
                          {historyLoadingId === issue.id && <p role="status">Loading status history…</p>}
                          {historyError && <p role="alert" className="form-error">{historyError}</p>}
                          {historyByIssue[issue.id]?.length === 0 && <p>No status changes have been recorded.</p>}
                          {historyByIssue[issue.id] && historyByIssue[issue.id].length > 0 && (
                            <ol className="issue-history-list">
                              {historyByIssue[issue.id].map((entry) => (
                                <li key={entry.id}>
                                  <strong>{entry.previousStatus ? `${entry.previousStatus.replaceAll("_", " ")} → ` : ""}{entry.newStatus.replaceAll("_", " ")}</strong>
                                  <p>{entry.comment}</p>
                                  <p>{entry.changedByName} · {new Date(entry.changedAt).toLocaleString()}</p>
                                </li>
                              ))}
                            </ol>
                          )}
                        </section>
                      )}
                    </>
                  )}
                  {issue.status === "ASSIGNED" && (
                    <button className="secondary-link" type="button" disabled={updatingIssueId === issue.id}
                      onClick={() => void handleStatusUpdate(issue, "IN_PROGRESS")}>
                      {updatingIssueId === issue.id ? "Updating…" : "Start work"}
                    </button>
                  )}
                  {issue.status === "IN_PROGRESS" && (
                    <button className="secondary-link" type="button" disabled={updatingIssueId === issue.id}
                      onClick={() => void handleStatusUpdate(issue, "RESOLVED")}>
                      {updatingIssueId === issue.id ? "Updating…" : "Mark resolved"}
                    </button>
                  )}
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
export default IssueQueuePage;
