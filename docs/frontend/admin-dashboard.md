# Administrative Dashboard UI

SYSTEM_ADMIN and DEPARTMENT_ADMIN users can open View admin dashboard from the dashboard landing page. The page loads GET /api/v1/admin/dashboard/overview and renders total issues, account totals, status counts, and the scope/department label returned by the API.

The frontend does not calculate or request department filters. Backend authorization and aggregate scoping remain authoritative, so a department administrator sees only their assigned department's metrics.


Administrators can download the displayed dashboard summary as a CSV report. The export includes scope, department, generation time, total issues/accounts, counts by status, and counts by category. CSV cells are quoted and embedded quotes are escaped so category and department names remain valid when opened in spreadsheet software.
