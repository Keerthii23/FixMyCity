# Employee Issue Queue UI

Employees can open My assigned issues from the dashboard. The page calls GET /api/v1/employee/issues/mine with the current bearer token and a bounded page size, then displays issue title, category, status, department, report date, and pagination controls. The server derives the employee ID from the authenticated account and enforces assignment ownership.
