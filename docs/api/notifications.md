# Citizen notifications

Authenticated users can manage their own notifications:
- `GET /api/v1/notifications/mine` lists notifications newest first. This existing endpoint remains available for clients that need the complete list.
- `GET /api/v1/notifications/mine/page?page=0&size=20` returns a paginated inbox. Page indexes are zero-based; the default page is `0`, the default size is `20`, and page sizes must be between `1` and `100`. The response includes the notification `content` and standard page metadata such as `totalElements`, `totalPages`, `number`, and `size`.
- `PATCH /api/v1/notifications/{notificationId}/read` marks one notification as read.
- `POST /api/v1/notifications/read-all` marks all unread notifications for the current account as read.

The paginated endpoint sorts by creation time descending, using the notification ID as a stable tie-breaker. Both inbox endpoints scope results to the authenticated recipient.

When staff changes an issue status, the reporter receives an `ISSUE_STATUS_CHANGED` notification. Queries and updates are scoped to the authenticated recipient; another user's notification is returned as not found.


The paginated inbox accepts `unreadOnly=true` to return only unread notifications while retaining recipient scoping, sort order, and page metadata. Omitting the parameter (or setting it to `false`) preserves the complete inbox. The citizen notifications page exposes a toggle for this filter.


`GET /api/v1/notifications/unread-count` returns the authenticated recipient's unread notification total as `{ unreadCount }`. The count is calculated in the database and excludes notifications belonging to other accounts. The inbox uses this count across all pages rather than estimating it from the currently displayed page.


The paginated inbox accepts an optional `type` query parameter using a `NotificationType` enum value. The type filter can be combined with `unreadOnly=true`; both filters are applied within the authenticated recipient's inbox before pagination. The citizen UI provides an all-types, issue-status, or general filter.


## Unread counts by type

`GET /api/v1/notifications/unread-count/by-type` returns an `unreadByType` object keyed by notification type. Counts include only unread notifications belonging to the authenticated recipient. Every supported notification type is included; types with no unread items have a count of zero. This endpoint can be used to display category-specific inbox badges without downloading the notification list.
