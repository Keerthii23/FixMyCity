# Employee Issue Queue UI

Employees can open My assigned issues from the dashboard. The page calls GET /api/v1/employee/issues/mine with the current bearer token and a bounded page size, then displays issue title, category, status, department, report date, and pagination controls. The server derives the employee ID from the authenticated account and enforces assignment ownership.


## Assigned issue status history

Employees can expand **View status history** on an assigned issue to inspect its chronological status transitions. The frontend requests `GET /api/v1/employee/issues/{issueId}/history` only when the employee opens the section, shows loading, empty, and error states, and caches a successfully loaded timeline while the page remains mounted. Access is limited by the backend to the employee currently assigned to that issue.
