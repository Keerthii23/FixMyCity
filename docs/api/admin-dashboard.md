# Administrative Dashboard Scoping

GET /api/v1/admin/dashboard/overview

SYSTEM_ADMIN users receive system-wide issue and account aggregates.

DEPARTMENT_ADMIN users receive only:
- Issues assigned to their department, grouped by status.
- Accounts associated with their department.
- Their department ID and name, with scope set to DEPARTMENT.

A department administrator without a department assignment receives an empty overview with scope DEPARTMENT_UNASSIGNED. The service derives the administrator and department from the authenticated JWT subject; client-supplied department identifiers are not accepted.
