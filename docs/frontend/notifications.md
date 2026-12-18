# Frontend Notifications

The dashboard links to /notifications for the authenticated user's notification center.

The page loads GET /api/v1/notifications/mine, allows an unread item to be marked through PATCH /api/v1/notifications/{id}/read, and supports POST /api/v1/notifications/read-all. It shows unread counts, related issue IDs, timestamps, loading/error states, and an empty state. All API requests use the current bearer access token; the server remains responsible for recipient ownership checks.


Notifications associated with a civic issue include a `View report` link to `/issues/mine`, where the citizen can locate the report and open its history/evidence. Notifications without an issue reference do not show a report link. The link does not expose issue data in the notification response; the existing authenticated issue search endpoint continues to enforce ownership.
