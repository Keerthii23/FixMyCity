# Administrative audit event search

The system-administrator-only endpoint `GET /api/v1/admin/audit-events` supports paginated audit review.

## Query parameters

| Parameter | Optional | Description |
| --- | --- | --- |
| `page` | No | Zero-based page index; defaults to `0`. |
| `size` | No | Page size from 1 to 100; defaults to `20`. |
| `action` | Yes | Exact `AuditAction` enum value. |
| `actorId` | Yes | Positive user account ID that performed the action. |
| `resourceType` | Yes | Resource type, trimmed and matched case-insensitively (maximum 40 characters). |
| `occurredFrom` | Yes | Inclusive ISO-8601 timestamp lower bound. |
| `occurredTo` | Yes | Inclusive ISO-8601 timestamp upper bound. |

Filters can be combined. Results remain ordered by occurrence time descending, with event ID descending as a deterministic tie-breaker. The response retains the existing page envelope and event fields.

## Example

```http
GET /api/v1/admin/audit-events?action=ISSUE_CREATED&actorId=42&resourceType=civic_issue&occurredFrom=2026-12-01T00:00:00Z&occurredTo=2026-12-18T23:59:59Z&page=0&size=20
Authorization: Bearer <system-admin-token>
```

The start timestamp must not be later than the end timestamp. Invalid actor IDs, resource types, page indexes, page sizes, or timestamp ranges return HTTP 400. Department administrators and other roles cannot use this endpoint.


## Retrieve one event

`GET /api/v1/admin/audit-events/{eventId}` returns the complete audit event response for a single event ID. The endpoint uses the same system-administrator authorization as the paginated search endpoint. If the event does not exist, the API returns HTTP 404. Use the paginated search endpoint to discover event IDs and this detail endpoint when an operator needs to inspect one record.


## Export a filtered page as CSV

`GET /api/v1/admin/audit-events/export` downloads the selected filtered page as `audit-events.csv`. It accepts the same action, actor, resource type, and occurrence-time filters as the paginated search endpoint, plus `page` and `size` (default size 100, maximum 100). The export uses the same newest-first ordering and system-administrator authorization. CSV cells are quoted and escaped; values beginning with spreadsheet formula characters are prefixed to prevent formula execution when opened in spreadsheet software. To export larger result sets, request successive pages using the same filters.
