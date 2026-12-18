# Notification inbox API

All endpoints in this guide require an authenticated account. Notifications are scoped to the authenticated recipient; callers cannot read or modify another user's notifications.

## Read all unread notifications

`POST /api/v1/notifications/read-all`

Marks every currently unread notification belonging to the authenticated user as read.

Example response:

```json
{
  "updatedCount": 3
}
```

`updatedCount` is the number of rows changed by the operation. Repeating the request when no unread notifications remain returns `0`. Notifications belonging to other accounts and notifications already marked as read are unchanged.

The implementation performs a recipient-scoped database update rather than loading the complete inbox into application memory.

## Read the unread count

`GET /api/v1/notifications/unread-count`

Returns the authenticated user's unread notification count.

## Paginated inbox

`GET /api/v1/notifications/mine/page?page=0&size=20&unreadOnly=false&type=ISSUE_STATUS_CHANGED`

- `page`: zero-based page index (default `0`).
- `size`: page size from 1 to 100 (default `20`).
- `unreadOnly`: when `true`, includes only unread notifications.
- `type`: optional notification type filter.

Results are ordered newest first, with notification ID as a deterministic tie-breaker.
