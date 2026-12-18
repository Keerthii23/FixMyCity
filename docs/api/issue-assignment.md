# Civic Issue Assignment

Only SYSTEM_ADMIN users can assign issues to employees.

PATCH /api/v1/admin/issues/{issueId}/assignment?employeeId=42

The issue must be in IN_REVIEW status. The target account must be an enabled EMPLOYEE assigned to a department. A successful assignment stores employee and department references, advances the issue to ASSIGNED, appends status history, notifies the citizen, and records an ISSUE_ASSIGNED audit event. All changes occur in one transaction.

- Unknown issue or employee: HTTP 404.
- Invalid issue status or employee/department eligibility: HTTP 409.
- Non-system-admin access: HTTP 403.
