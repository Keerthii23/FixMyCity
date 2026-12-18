# Priority-first staff issue queues

Employee and department administrators can request urgency-first ordering on their existing paginated queue endpoints.

- Employee queue: `GET /api/v1/employee/issues/mine?priorityFirst=true`
- Department queue: `GET /api/v1/department/issues/mine?priorityFirst=true`

When `priorityFirst` is omitted or `false`, the existing newest-first ordering is preserved. When enabled, issues are ordered by the domain priority rank (URGENT, HIGH, MEDIUM, LOW), then by creation time descending and issue ID descending for deterministic pagination.

The option composes with the existing status, priority, text-search, page, and size parameters. Authorization and employee/department scoping are unchanged.
