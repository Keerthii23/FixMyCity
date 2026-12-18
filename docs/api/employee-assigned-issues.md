# Employee Assigned-Issues Inbox

Employees can retrieve only the civic issues assigned to their own account.

GET /api/v1/employee/issues/mine

Query parameters:
- page: zero-based page index, default 0.
- size: page size from 1 to 50, default 20.

Results are sorted newest first and use the standard issue page response. The employee identity is derived from the authenticated JWT subject; callers cannot provide another employee ID to broaden the query. Non-employee roles receive HTTP 403.


An optional `categoryId` query parameter filters the queue to issues in the selected active category. The filter is combined with status, priority, and text search using AND semantics. The employee queue remains scoped to the authenticated employee's assignments; the department queue remains scoped to the authenticated administrator's department. Category filtering is applied before pagination.


An optional `oldestFirst=true` parameter sorts reports by creation time ascending, with issue ID ascending as a deterministic tie-breaker. When combined with `priorityFirst=true`, priority remains the primary sort key and oldest-first ordering applies within each priority group. The default ordering remains newest first.
