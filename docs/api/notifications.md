# Citizen notifications

Authenticated users can retrieve and manage their own notifications:

- `GET /api/v1/notifications/mine` lists notifications newest first.
- `PATCH /api/v1/notifications/{notificationId}/read` marks one notification as read.
- `POST /api/v1/notifications/read-all` marks all unread notifications for the current account as read.

When staff successfully changes an issue status, the reporter receives an `ISSUE_STATUS_CHANGED` notification. Notification queries and updates are always scoped to the authenticated recipient; attempting to access another account's notification returns `404 Not Found`.
