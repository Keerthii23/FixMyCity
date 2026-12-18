import type { CreatedIssue } from "../services/issueService";

interface IssueSlaIndicatorProps {
  issue: Pick<CreatedIssue, "slaDueAt" | "slaBreached">;
}

function IssueSlaIndicator({ issue }: IssueSlaIndicatorProps) {
  if (!issue.slaDueAt) return null;
  const dueAt = new Date(issue.slaDueAt);
  if (Number.isNaN(dueAt.getTime())) return null;

  return (
    <p className="issue-date" role="status" aria-label={issue.slaBreached ? "SLA breached" : "Resolution target"}>
      <strong>{issue.slaBreached ? "SLA breached" : "Resolution target"}:</strong>{" "}
      {dueAt.toLocaleString()}
    </p>
  );
}

export default IssueSlaIndicator;
