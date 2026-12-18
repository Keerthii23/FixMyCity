# Citizen issue search and pagination

Authenticated citizens can call GET /api/v1/issues/mine/search to retrieve a paginated view of their own reports.

Supported query parameters:
- page: zero-based page index (default 0).
- size: page size from 1 to 50 (default 20).
- status: optional issue status enum.
- categoryId: optional category ID.
- priority: optional issue priority enum (LOW, MEDIUM, HIGH, URGENT).
- createdFrom: optional inclusive ISO-8601 timestamp lower bound.
- createdTo: optional inclusive ISO-8601 timestamp upper bound.

The createdFrom timestamp must not be later than createdTo. Results are sorted by creation time descending, with issue ID descending as a stable tie-breaker. This deterministic ordering keeps records with identical creation timestamps in a consistent relative order across page requests. Filters are combined with AND semantics and always remain scoped to the authenticated reporter, so no filter combination can expose another citizen's issues. The response includes items, page, size, total element count, total page count, and first/last flags.

The citizen history category selector loads available categories from GET /api/v1/categories and sends the selected category ID as categoryId. Category filtering can be combined with status, priority, and submitted-date filters.

The citizen history date controls convert calendar dates into ISO-8601 instants: the start date is sent at the beginning of the selected local day and the end date at its final millisecond. The UI prevents selecting an end date earlier than the start date and provides a clear-filters action.


Optional `query` text searches issue titles and descriptions case-insensitively. Search text must contain 3–120 non-wildcard characters. The text condition is combined with the authenticated citizen ownership predicate and the optional status, category, priority, and creation-date filters before pagination.
