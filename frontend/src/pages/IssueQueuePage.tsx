import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import IssueSlaIndicator from "../components/IssueSlaIndicator";
import { getApiErrorMessage } from "../services/authService";
import { getAssignedIssueStatusHistory, getIssueAttachments, getIssueCategories, updateIssueStatus, uploadIssueAttachment, type CreatedIssue, type IssueCategory, type IssueAttachment, type IssuePage, type IssueStatusHistoryEntry } from "../services/issueService";

const PAGE_SIZE = 10;
type QueueRole = "EMPLOYEE" | "DEPARTMENT_ADMIN";

interface IssueQueuePageProps {
  role: QueueRole;
  title: string;
  emptyTitle: string;
  emptyDescription: string;
  loadPage: (token: string, page: number, size: number, status?: string, priority?: string, query?: string, categoryId?: number, oldestFirst?: boolean) => Promise<IssuePage<CreatedIssue>>;
}

function IssueQueuePage({ role, title, emptyTitle, emptyDescription, loadPage }: IssueQueuePageProps) {
  const { user, accessToken } = useAuth();
  const [result, setResult] = useState<IssuePage<CreatedIssue> | null>(null);
  const [page, setPage] = useState(0);
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [priorityFilter, setPriorityFilter] = useState("ALL");
  const [categoryFilter, setCategoryFilter] = useState("ALL");
  const [sortOrder, setSortOrder] = useState("NEWEST");
  const [categories, setCategories] = useState<IssueCategory[]>([]);
  const [searchInput, setSearchInput] = useState("");
  const [searchQuery, setSearchQuery] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [updatingIssueId, setUpdatingIssueId] = useState<number | null>(null);
  const [historyByIssue, setHistoryByIssue] = useState<Record<number, IssueStatusHistoryEntry[]>>({});
  const [expandedHistoryId, setExpandedHistoryId] = useState<number | null>(null);
  const [historyLoadingId, setHistoryLoadingId] = useState<number | null>(null);
  const [historyError, setHistoryError] = useState("");
  const [attachmentsByIssue, setAttachmentsByIssue] = useState<Record<number, IssueAttachment[]>>({});
  const [expandedEvidenceId, setExpandedEvidenceId] = useState<number | null>(null);
  const [evidenceLoadingId, setEvidenceLoadingId] = useState<number | null>(null);
  const [evidenceUploadingId, setEvidenceUploadingId] = useState<number | null>(null);
  const [evidenceErrors, setEvidenceErrors] = useState<Record<number, string>>({});

  useEffect(() => {
    let active = true;
    getIssueCategories()
      .then((items) => { if (active) setCategories(items); })
      .catch(() => { if (active) setCategories([]); });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!accessToken || user?.role !== role) return;
    let active = true;
    setLoading(true);
    setError("");
    loadPage(accessToken, page, PAGE_SIZE, statusFilter === "ALL" ? undefined : statusFilter, priorityFilter === "ALL" ? undefined : priorityFilter, searchQuery || undefined, categoryFilter === "ALL" ? undefined : Number(categoryFilter), sortOrder === "OLDEST" ? true : undefined)
      .then((response) => { if (active) setResult(response); })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [accessToken, page, user?.role, role, loadPage, statusFilter, priorityFilter, searchQuery, categoryFilter, sortOrder]);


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

  async function toggleEvidence(issueId: number) {
    if (expandedEvidenceId === issueId) { setExpandedEvidenceId(null); return; }
    setExpandedEvidenceId(issueId);
    if (attachmentsByIssue[issueId] || evidenceLoadingId === issueId || !accessToken) return;
    setEvidenceLoadingId(issueId);
    setEvidenceErrors((current) => ({ ...current, [issueId]: "" }));
    try {
      const attachments = await getIssueAttachments(accessToken, issueId);
      setAttachmentsByIssue((current) => ({ ...current, [issueId]: attachments }));
    } catch (requestError) {
      setEvidenceErrors((current) => ({ ...current, [issueId]: getApiErrorMessage(requestError) }));
    } finally {
      setEvidenceLoadingId((current) => current === issueId ? null : current);
    }
  }

  async function handleEvidenceUpload(issueId: number, file: File) {
    if (!accessToken || role !== "EMPLOYEE") return;
    if (file.size > 5 * 1024 * 1024) {
      setEvidenceErrors((current) => ({ ...current, [issueId]: "Evidence images must be 5 MB or smaller." }));
      return;
    }
    if (!["image/png", "image/jpeg", "image/webp"].includes(file.type)) {
      setEvidenceErrors((current) => ({ ...current, [issueId]: "Choose a PNG, JPEG, or WebP image." }));
      return;
    }
    setEvidenceUploadingId(issueId);
    setEvidenceErrors((current) => ({ ...current, [issueId]: "" }));
    try {
      const attachment = await uploadIssueAttachment(accessToken, issueId, file);
      setAttachmentsByIssue((current) => ({ ...current, [issueId]: [...(current[issueId] ?? []), attachment] }));
    } catch (requestError) {
      setEvidenceErrors((current) => ({ ...current, [issueId]: getApiErrorMessage(requestError) }));
    } finally {
      setEvidenceUploadingId((current) => current === issueId ? null : current);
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
            <label>Category <select aria-label={`Filter ${role === "EMPLOYEE" ? "assigned" : "department"} issues by category`} value={categoryFilter}
              onChange={(event) => { setCategoryFilter(event.target.value); setPage(0); }}>
              <option value="ALL">All categories</option>
              {categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
            </select></label>
            <label>Sort by age <select aria-label="Sort issues by age" value={sortOrder}
              onChange={(event) => { setSortOrder(event.target.value); setPage(0); }}>
              <option value="NEWEST">Newest first</option>
              <option value="OLDEST">Oldest first</option>
            </select></label>
            <button className="secondary-link" type="button" disabled={statusFilter === "ALL" && priorityFilter === "ALL" && categoryFilter === "ALL" && sortOrder === "NEWEST" && !searchQuery}
              onClick={() => { setStatusFilter("ALL"); setPriorityFilter("ALL"); setCategoryFilter("ALL"); setSortOrder("NEWEST"); setSearchInput(""); setSearchQuery(""); setPage(0); }}>Clear filters</button>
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
                  <IssueSlaIndicator issue={issue} />
                  {role === "EMPLOYEE" && (
                    <>
                      <button className="secondary-link" type="button" aria-expanded={expandedEvidenceId === issue.id}
                        aria-controls={`issue-evidence-${issue.id}`} onClick={() => void toggleEvidence(issue.id)}>
                        {expandedEvidenceId === issue.id ? "Hide evidence" : "View evidence"}
                      </button>
                      {expandedEvidenceId === issue.id && (
                        <section id={`issue-evidence-${issue.id}`} aria-label={`Evidence for ${issue.title}`}>
                          {evidenceLoadingId === issue.id && <p role="status">Loading evidence…</p>}
                          {evidenceErrors[issue.id] && <p role="alert" className="form-error">{evidenceErrors[issue.id]}</p>}
                          {attachmentsByIssue[issue.id]?.length === 0 && <p>No evidence files have been uploaded for this issue.</p>}
                          {!!attachmentsByIssue[issue.id]?.length && <ul className="issue-history-list">
                            {attachmentsByIssue[issue.id].map((attachment) => <li key={attachment.id}>
                              <strong>{attachment.originalFileName}</strong>
                              <p>{(attachment.fileSize / 1024).toFixed(1)} KB · {new Date(attachment.createdAt).toLocaleString()}</p>
                            </li>)}
                          </ul>}
                          <label htmlFor={`evidence-upload-${issue.id}`}>Upload evidence for {issue.title} (PNG, JPEG, or WebP; max 5 MB)</label>
                          <input id={`evidence-upload-${issue.id}`} type="file" accept="image/png,image/jpeg,image/webp"
                            disabled={evidenceUploadingId === issue.id}
                            onChange={(event) => { const file = event.currentTarget.files?.[0]; event.currentTarget.value = ""; if (file) void handleEvidenceUpload(issue.id, file); }} />
                          {evidenceUploadingId === issue.id && <p role="status">Uploading evidence…</p>}
                        </section>
                      )}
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
