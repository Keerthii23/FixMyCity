# Administrative dashboard overview

## GET /api/v1/admin/dashboard/overview

Requires the `DEPARTMENT_ADMIN` or `SYSTEM_ADMIN` role. Returns aggregate issue counts by workflow status, the total issue count, the total registered account count, and the generation timestamp.

The endpoint returns aggregate data only; it does not expose citizen names, email addresses, issue descriptions, or other personally identifying details. All counts are computed from repository queries against the current database state.
