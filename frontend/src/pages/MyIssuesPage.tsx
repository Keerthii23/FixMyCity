import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import IssueSlaIndicator from "../components/IssueSlaIndicator";
import { getApiErrorMessage } from "../services/authService";
import { addIssueComment, downloadIssueAttachment, getIssueAttachments, getIssueCategories, getIssueFeedbackStatus, getMyIssueStatusHistory, searchMyIssues, submitIssueFeedback, updateIssueFeedback, type CreatedIssue, type IssueAttachment, type IssueCategory, type IssueFeedbackStatus, type IssueStatusHistoryEntry } from "../services/issueService";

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
  const [searchInput, setSearchInput] = useState("");
  const [searchQuery, setSearchQuery] = useState("");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [expandedIssueId, setExpandedIssueId] = useState<number | null>(null);
  const [historyByIssue, setHistoryByIssue] = useState<Record<number, IssueStatusHistoryEntry[]>>({});
  const [historyLoadingId, setHistoryLoadingId] = useState<number | null>(null);
  const [historyErrors, setHistoryErrors] = useState<Record<number, string>>({});
  const [expandedAttachmentId, setExpandedAttachmentId] = useState<number | null>(null);
  const [attachmentsByIssue, setAttachmentsByIssue] = useState<Record<number, IssueAttachment[]>>({});
  const [attachmentLoadingId, setAttachmentLoadingId] = useState<number | null>(null);
  const [attachmentErrors, setAttachmentErrors] = useState<Record<number, string>>({});
  const [followUpDrafts, setFollowUpDrafts] = useState<Record<number, string>>({});
  const [followUpSubmittingId, setFollowUpSubmittingId] = useState<number | null>(null);
  const [followUpErrors, setFollowUpErrors] = useState<Record<number, string>>({});
  const [followUpSuccess, setFollowUpSuccess] = useState<Record<number, string>>({});
  const [feedbackByIssue, setFeedbackByIssue] = useState<Record<number, IssueFeedbackStatus>>({});
  const [expandedFeedbackId, setExpandedFeedbackId] = useState<number | null>(null);
  const [feedbackLoadingId, setFeedbackLoadingId] = useState<number | null>(null);
  const [feedbackSubmittingId, setFeedbackSubmittingId] = useState<number | null>(null);
  const [feedbackErrors, setFeedbackErrors] = useState<Record<number, string>>({});
  const [feedbackDrafts, setFeedbackDrafts] = useState<Record<number, { rating: number; comment: string }>>({});
  const [feedbackEditing, setFeedbackEditing] = useState<Record<number, boolean>>({});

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
      ...(createdTo ? { createdTo: new Date(`${createdTo}T23:59:59.999`).toISOString() } : {}),
      ...(searchQuery ? { query: searchQuery } : {})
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
  }, [accessToken, page, statusFilter, priorityFilter, categoryFilter, createdFrom, createdTo, searchQuery]);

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

  function updateCreatedFrom(value: string) {
    setCreatedFrom(value);
    setPage(0);
  }

  function updateCreatedTo(value: string) {
    setCreatedTo(value);
    setPage(0);
  }

  async function toggleIssueHistory(issueId: number) {
    if (expandedIssueId === issueId) { setExpandedIssueId(null); return; }
    setExpandedIssueId(issueId);
    if (historyByIssue[issueId] || historyLoadingId === issueId) return;
    setHistoryLoadingId(issueId);
    setHistoryErrors((current) => ({ ...current, [issueId]: "" }));
    try {
      const history = await getMyIssueStatusHistory(accessToken!, issueId);
      setHistoryByIssue((current) => ({ ...current, [issueId]: history }));
    } catch {
      setHistoryErrors((current) => ({ ...current, [issueId]: "Unable to load status history. Please try again." }));
    } finally {
      setHistoryLoadingId((current) => current === issueId ? null : current);
    }
  }

  async function toggleIssueAttachments(issueId: number) {
    if (expandedAttachmentId === issueId) { setExpandedAttachmentId(null); return; }
    setExpandedAttachmentId(issueId);
    if (attachmentsByIssue[issueId] || attachmentLoadingId === issueId) return;
    setAttachmentLoadingId(issueId);
    setAttachmentErrors((current) => ({ ...current, [issueId]: "" }));
    try {
      const attachments = await getIssueAttachments(accessToken!, issueId);
      setAttachmentsByIssue((current) => ({ ...current, [issueId]: attachments }));
    } catch {
      setAttachmentErrors((current) => ({ ...current, [issueId]: "Unable to load evidence files. Please try again." }));
    } finally {
      setAttachmentLoadingId((current) => current === issueId ? null : current);
    }
  }

  async function handleDownloadAttachment(issueId: number, attachment: IssueAttachment) {
    try {
      const content = await downloadIssueAttachment(accessToken!, issueId, attachment.id);
      const url = URL.createObjectURL(content);
      const link = document.createElement("a");
      link.href = url;
      link.download = attachment.originalFileName;
      link.click();
      URL.revokeObjectURL(url);
    } catch {
      setAttachmentErrors((current) => ({ ...current, [issueId]: "Unable to download this evidence file." }));
    }
  }

  async function handleAddFollowUp(issue: CreatedIssue) {
    if (!accessToken) return;
    const comment = (followUpDrafts[issue.id] ?? "").trim();
    if (!comment) return;
    setFollowUpSubmittingId(issue.id);
    setFollowUpErrors((current) => ({ ...current, [issue.id]: "" }));
    setFollowUpSuccess((current) => ({ ...current, [issue.id]: "" }));
    try {
      const existingHistory = historyByIssue[issue.id] ?? await getMyIssueStatusHistory(accessToken, issue.id);
      const entry = await addIssueComment(accessToken, issue.id, comment);
      setHistoryByIssue((current) => ({ ...current, [issue.id]: [...existingHistory, entry] }));
      setExpandedIssueId(issue.id);
      setFollowUpDrafts((current) => ({ ...current, [issue.id]: "" }));
      setFollowUpSuccess((current) => ({ ...current, [issue.id]: "Your follow-up was added to the issue history." }));
    } catch (requestError) {
      setFollowUpErrors((current) => ({ ...current, [issue.id]: getApiErrorMessage(requestError) }));
    } finally {
      setFollowUpSubmittingId((current) => current === issue.id ? null : current);
    }
  }

  async function toggleFeedback(issueId: number) {
    if (expandedFeedbackId === issueId) { setExpandedFeedbackId(null); return; }
    setExpandedFeedbackId(issueId);
    if (feedbackByIssue[issueId] || feedbackLoadingId === issueId || !accessToken) return;
    setFeedbackLoadingId(issueId);
    setFeedbackErrors((current) => ({ ...current, [issueId]: "" }));
    try {
      const status = await getIssueFeedbackStatus(accessToken, issueId);
      setFeedbackByIssue((current) => ({ ...current, [issueId]: status }));
    } catch (requestError) {
      setFeedbackErrors((current) => ({ ...current, [issueId]: getApiErrorMessage(requestError) }));
    } finally {
      setFeedbackLoadingId((current) => current === issueId ? null : current);
    }
  }

  async function handleSubmitFeedback(issueId: number) {
    if (!accessToken) return;
    const draft = feedbackDrafts[issueId] ?? { rating: 5, comment: "" };
    setFeedbackSubmittingId(issueId);
    setFeedbackErrors((current) => ({ ...current, [issueId]: "" }));
    try {
      const alreadySubmitted = feedbackByIssue[issueId]?.submitted ?? false;
      const feedback = alreadySubmitted
        ? await updateIssueFeedback(accessToken, issueId, draft.rating, draft.comment.trim() || undefined)
        : await submitIssueFeedback(accessToken, issueId, draft.rating, draft.comment.trim() || undefined);
      setFeedbackByIssue((current) => ({ ...current, [issueId]: { submitted: true, feedback } }));
      setFeedbackEditing((current) => ({ ...current, [issueId]: false }));
    } catch (requestError) {
      setFeedbackErrors((current) => ({ ...current, [issueId]: getApiErrorMessage(requestError) }));
    } finally {
      setFeedbackSubmittingId((current) => current === issueId ? null : current);
    }
  }

  function clearFilters() {
    setStatusFilter("ALL");
    setPriorityFilter("ALL");
    setCategoryFilter("ALL");
    setCreatedFrom("");
    setCreatedTo("");
    setSearchInput("");
    setSearchQuery("");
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
          <label>Search reports
            <input aria-label="Search issue reports" type="search" value={searchInput} maxLength={120}
              placeholder="Search title or description"
              onChange={(event) => setSearchInput(event.target.value)} />
          </label>
          <button className="secondary-link" type="button"
            disabled={searchInput.trim().length < 3 || searchInput.trim().length > 120}
            onClick={() => { setSearchQuery(searchInput.trim()); setPage(0); }}>Search</button>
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
            disabled={statusFilter === "ALL" && priorityFilter === "ALL" && categoryFilter === "ALL" && !createdFrom && !createdTo && !searchQuery}
            onClick={clearFilters}>Clear filters</button>
          <span>{totalElements} report{totalElements === 1 ? "" : "s"}</span>
          {categoryLoadError && <span role="status">{categoryLoadError}</span>}
        </div>
        {loading && <p role="status" className="history-message">Loading your reports…</p>}
        {error && <p role="alert" className="form-error">{error}</p>}
        {!loading && !error && issues.length === 0 && (
          <div className="empty-state">
            <h2>{statusFilter === "ALL" && priorityFilter === "ALL" && categoryFilter === "ALL" && !createdFrom && !createdTo ? "No reports yet" : "No matching reports"}</h2>
            <p>{statusFilter === "ALL" && priorityFilter === "ALL" && categoryFilter === "ALL" && !createdFrom && !createdTo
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
                <IssueSlaIndicator issue={issue} />
                <button className="secondary-link" type="button" aria-expanded={expandedIssueId === issue.id} aria-controls={"issue-history-" + issue.id} onClick={() => void toggleIssueHistory(issue.id)}>{expandedIssueId === issue.id ? "Hide status history" : "View status history"}</button>
                <button className="secondary-link" type="button" aria-expanded={expandedAttachmentId === issue.id}
                  aria-controls={"issue-attachments-" + issue.id} onClick={() => void toggleIssueAttachments(issue.id)}>
                  {expandedAttachmentId === issue.id ? "Hide evidence" : "View evidence"}
                </button>
                {issue.status === "RESOLVED" && (
                  <>
                    <button className="secondary-link" type="button" aria-expanded={expandedFeedbackId === issue.id}
                      aria-controls={"issue-feedback-" + issue.id} onClick={() => void toggleFeedback(issue.id)}>
                      {expandedFeedbackId === issue.id ? "Hide resolution feedback" : "Rate this resolution"}
                    </button>
                    {expandedFeedbackId === issue.id && <section id={"issue-feedback-" + issue.id} aria-label={"Resolution feedback for " + issue.title}>
                      {feedbackLoadingId === issue.id && <p role="status">Checking your feedback…</p>}
                      {feedbackErrors[issue.id] && <p role="alert" className="form-error">{feedbackErrors[issue.id]}</p>}
                      {feedbackByIssue[issue.id]?.submitted && feedbackByIssue[issue.id].feedback && !feedbackEditing[issue.id] ? (
                        <div>
                          <p role="status">You rated this resolution {feedbackByIssue[issue.id].feedback!.rating} out of 5.</p>
                          {feedbackByIssue[issue.id].feedback!.comment && <p>{feedbackByIssue[issue.id].feedback!.comment}</p>}
                          <button className="secondary-link" type="button" onClick={() => {
                            const saved = feedbackByIssue[issue.id].feedback!;
                            setFeedbackDrafts((current) => ({ ...current, [issue.id]: { rating: saved.rating, comment: saved.comment ?? "" } }));
                            setFeedbackEditing((current) => ({ ...current, [issue.id]: true }));
                          }}>Edit feedback</button>
                        </div>
                      ) : feedbackByIssue[issue.id] && (
                        <form className="follow-up-form" onSubmit={(event) => { event.preventDefault(); void handleSubmitFeedback(issue.id); }}>
                          <label htmlFor={"feedback-rating-" + issue.id}>Your rating</label>
                          <select id={"feedback-rating-" + issue.id} value={feedbackDrafts[issue.id]?.rating ?? 5}
                            onChange={(event) => setFeedbackDrafts((current) => ({ ...current, [issue.id]: { rating: Number(event.target.value), comment: current[issue.id]?.comment ?? "" } }))}>
                            <option value={5}>5 - Excellent</option><option value={4}>4 - Good</option><option value={3}>3 - Average</option>
                            <option value={2}>2 - Poor</option><option value={1}>1 - Very poor</option>
                          </select>
                          <label htmlFor={"feedback-comment-" + issue.id}>Comment (optional)</label>
                          <textarea id={"feedback-comment-" + issue.id} maxLength={1000} rows={2}
                            value={feedbackDrafts[issue.id]?.comment ?? ""}
                            onChange={(event) => setFeedbackDrafts((current) => ({ ...current, [issue.id]: { rating: current[issue.id]?.rating ?? 5, comment: event.target.value } }))}
                            placeholder="Share your experience with the resolution." />
                          <button className="secondary-link" type="submit" disabled={feedbackSubmittingId === issue.id}>
                            {feedbackSubmittingId === issue.id ? "Saving…" : feedbackByIssue[issue.id]?.submitted ? "Save feedback changes" : "Submit feedback"}
                          </button>
                        </form>
                      )}
                    </section>}
                  </>
                )}
                {expandedAttachmentId === issue.id && <section id={"issue-attachments-" + issue.id} aria-label={"Evidence files for " + issue.title}>
                  {attachmentLoadingId === issue.id && <p role="status">Loading evidence files…</p>}
                  {attachmentErrors[issue.id] && <p role="alert">{attachmentErrors[issue.id]}</p>}
                  {attachmentsByIssue[issue.id]?.length === 0 && <p>No evidence files have been uploaded for this report.</p>}
                  {!!attachmentsByIssue[issue.id]?.length && <ul className="issue-history-list">{attachmentsByIssue[issue.id].map((attachment) => <li key={attachment.id}>
                    <strong>{attachment.originalFileName}</strong>
                    <p>{(attachment.fileSize / 1024).toFixed(1)} KB · {new Date(attachment.createdAt).toLocaleString()}</p>
                    <button className="secondary-link" type="button" onClick={() => void handleDownloadAttachment(issue.id, attachment)}>Download evidence</button>
                  </li>)}</ul>}
                </section>}
                {issue.status !== "RESOLVED" && issue.status !== "REJECTED" && (
                  <form className="follow-up-form" onSubmit={(event) => { event.preventDefault(); void handleAddFollowUp(issue); }}>
                    <label htmlFor={"follow-up-" + issue.id}>Add a follow-up comment</label>
                    <textarea id={"follow-up-" + issue.id} maxLength={500} rows={2}
                      value={followUpDrafts[issue.id] ?? ""}
                      onChange={(event) => setFollowUpDrafts((current) => ({ ...current, [issue.id]: event.target.value }))}
                      placeholder="Share any new information about this issue." />
                    {followUpErrors[issue.id] && <p role="alert" className="form-error">{followUpErrors[issue.id]}</p>}
                    {followUpSuccess[issue.id] && <p role="status" className="field-hint">{followUpSuccess[issue.id]}</p>}
                    <button className="secondary-link" type="submit" disabled={followUpSubmittingId === issue.id || !(followUpDrafts[issue.id] ?? "").trim()}>
                      {followUpSubmittingId === issue.id ? "Posting…" : "Post follow-up"}
                    </button>
                  </form>
                )}
                {expandedIssueId === issue.id && <section id={"issue-history-" + issue.id} aria-label={"Status history for " + issue.title}>
                  {historyLoadingId === issue.id && <p role="status">Loading status history…</p>}
                  {historyErrors[issue.id] && <p role="alert">{historyErrors[issue.id]}</p>}
                  {historyByIssue[issue.id]?.length === 0 && <p>No status changes have been recorded yet.</p>}
                  {!!historyByIssue[issue.id]?.length && <ol className="issue-history-list">{historyByIssue[issue.id].map((entry) => <li key={entry.id}><strong>{entry.previousStatus ? entry.previousStatus.replaceAll("_", " ") + " → " : ""}{entry.newStatus.replaceAll("_", " ")}</strong><p>{entry.comment}</p><p>Updated by {entry.changedByName} · {new Date(entry.changedAt).toLocaleString()}</p></li>)}</ol>}
                </section>}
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
