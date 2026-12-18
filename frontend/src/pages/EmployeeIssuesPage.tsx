import IssueQueuePage from "./IssueQueuePage";
import { getEmployeeIssues } from "../services/issueService";

function EmployeeIssuesPage() {
  return <IssueQueuePage role="EMPLOYEE" title="My assigned issues"
    emptyTitle="No assigned issues"
    emptyDescription="New assignments from your department will appear here."
    loadPage={getEmployeeIssues} />;
}
export default EmployeeIssuesPage;
