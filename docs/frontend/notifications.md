# Frontend Notifications

The dashboard links to /notifications for the authenticated user's notification center.

The page loads GET /api/v1/notifications/mine, allows an unread item to be marked through PATCH /api/v1/notifications/{id}/read, and supports POST /api/v1/notifications/read-all. It shows unread counts, related issue IDs, timestamps, loading/error states, and an empty state. All API requests use the current bearer access token; the server remains responsible for recipient ownership checks.
