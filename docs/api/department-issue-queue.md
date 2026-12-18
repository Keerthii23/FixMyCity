# Department Assigned-Issues Queue

Department administrators can list issues assigned to their own department.

GET /api/v1/department/issues/mine

Query parameters:
- page: zero-based page index, default 0.
- size: page size from 1 to 50, default 20.

The service derives the department from the authenticated department administrator account. A department administrator without a department assignment receives an empty page. The query never accepts a department ID from the caller, preventing cross-department data access.


The department queue supports optional `status` and `priority` query parameters on `GET /api/v1/department/issues/mine`. Filters are applied within the authenticated administrator's assigned department before pagination. The department workspace exposes matching status and priority controls and resets to the first page when a filter changes.


An optional `categoryId` query parameter filters the queue to issues in the selected active category. The filter is combined with status, priority, and text search using AND semantics. The employee queue remains scoped to the authenticated employee's assignments; the department queue remains scoped to the authenticated administrator's department. Category filtering is applied before pagination.


An optional `oldestFirst=true` parameter sorts reports by creation time ascending, with issue ID ascending as a deterministic tie-breaker. When combined with `priorityFirst=true`, priority remains the primary sort key and oldest-first ordering applies within each priority group. The default ordering remains newest first.
