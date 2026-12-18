# Issue status workflow

Authorized staff can update an issue with `PATCH /api/v1/issues/{issueId}/status`. The endpoint requires `EMPLOYEE`, `DEPARTMENT_ADMIN`, or `SYSTEM_ADMIN`.

Allowed transitions:
- `OPEN` → `IN_REVIEW` or `REJECTED`
- `IN_REVIEW` → `ASSIGNED` or `REJECTED`
- `ASSIGNED` → `IN_PROGRESS` or `REJECTED`
- `IN_PROGRESS` → `RESOLVED` or `REJECTED`

Resolved and rejected issues are terminal. Every accepted transition records the previous/new status, actor, optional comment, and timestamp in `issue_status_history`. Invalid transitions return `409 Conflict`.
