# Administrative Dashboard Scoping

GET /api/v1/admin/dashboard/overview

SYSTEM_ADMIN users receive system-wide issue and account aggregates.

DEPARTMENT_ADMIN users receive only:
- Issues assigned to their department, grouped by status.
- Accounts associated with their department.
- Their department ID and name, with scope set to DEPARTMENT.

A department administrator without a department assignment receives an empty overview with scope DEPARTMENT_UNASSIGNED. The service derives the administrator and department from the authenticated JWT subject; client-supplied department identifiers are not accepted.


The administrator dashboard also exposes `GET /api/v1/admin/dashboard/category-breakdown`. System administrators receive system-wide counts grouped by category; department administrators receive counts only for issues assigned to their department. Users without an administrator role are denied access, and unassigned department administrators receive an empty list.


## GET /api/v1/admin/dashboard/feedback-summary

Returns the number of citizen feedback responses, the average rating rounded to two decimal places, and counts for each rating from 1 to 5. System administrators receive system-wide metrics. Department administrators receive metrics only for issues assigned to their department; an administrator without a department receives zero counts. Citizen accounts are denied access.


## Account totals by role

The `GET /api/v1/admin/dashboard/overview` response includes `accountsByRole`, a map from each user role to its account count. For system administrators, counts cover the whole platform. For department administrators, counts include only accounts assigned to their department. An administrator without a department receives zero counts for every role. The existing `totalAccounts` field remains unchanged.
