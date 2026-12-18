# Audit trail

FixMyCity records security-relevant civic issue actions in the `audit_events` table.

## Recorded actions

- `ISSUE_CREATED`: a citizen submits a report.
- `ISSUE_STATUS_CHANGED`: an authorized staff member changes a report's status.

Each event stores the actor account ID, actor role (read from the account when queried), action, resource type and ID, a concise summary, the request correlation ID when available, and a UTC timestamp.

## Administration API

`GET /api/v1/admin/audit-events?page=0&size=20`

- Requires the `SYSTEM_ADMIN` role.
- Returns newest events first.
- Page size is limited to 1–100.
- Does not expose passwords, email addresses, report descriptions, or unnecessary personal data.

The application exposes no update or delete endpoint for audit events. Production deployments should additionally restrict database credentials and retain backups.


Administrators may narrow the paginated audit feed by action, for example `GET /api/v1/admin/audit-events?action=ISSUE_CREATED&page=0&size=20`. The action must match an `AuditAction` enum value. Omitting the parameter returns all recorded actions.
