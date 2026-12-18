# Citizen notifications

Authenticated users can manage their own notifications:
- `GET /api/v1/notifications/mine` lists notifications newest first.
- `PATCH /api/v1/notifications/{notificationId}/read` marks one notification as read.
- `POST /api/v1/notifications/read-all` marks all unread notifications for the current account as read.

When staff changes an issue status, the reporter receives an `ISSUE_STATUS_CHANGED` notification. Queries and updates are scoped to the authenticated recipient; another user's notification is returned as not found.
