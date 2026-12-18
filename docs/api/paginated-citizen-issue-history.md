# Paginated citizen issue timelines

The existing `GET /api/v1/issues/{issueId}/history` endpoint remains available for clients that need the complete status history.

For long-running reports, clients can request a page:

`GET /api/v1/issues/{issueId}/history/page?page=0&size=20`

- `page`: zero-based page index; defaults to `0`.
- `size`: number of history events per page, from 1 to 100; defaults to `20`.
- `items`: status history events in chronological order.
- `totalElements` and `totalPages`: pagination metadata.
- `first` and `last`: page boundary indicators.

The issue is looked up using both its ID and the authenticated citizen's account ID. A citizen cannot inspect another user's timeline. Invalid page indexes and sizes return HTTP 400. Ordering uses event time ascending and event ID ascending as a deterministic tie-breaker.


An optional `newStatus` query parameter filters the paginated timeline to events whose resulting status matches the supplied `IssueStatus` value (for example, `newStatus=ASSIGNED`). The filter is applied within the authenticated citizen's issue timeline before pagination. Omitting it returns the complete timeline page as before.
