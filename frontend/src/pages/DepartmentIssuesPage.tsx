import IssueQueuePage from "./IssueQueuePage";
import { getDepartmentIssues } from "../services/issueService";

function DepartmentIssuesPage() {
  return <IssueQueuePage role="DEPARTMENT_ADMIN" title="Department issue queue"
    emptyTitle="No department issues"
    emptyDescription="Issues assigned to your department will appear here."
    loadPage={getDepartmentIssues} />;
}
export default DepartmentIssuesPage;
