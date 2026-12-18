# Frontend Profile Management

The signed-in dashboard links to /profile. The profile page lets the current user update their display name and shows their email address as read-only. Updates use PATCH /api/v1/users/me with the current bearer access token. The server response replaces the in-memory session user so the dashboard greeting updates immediately.

The UI validates the display name, presents success and API error feedback, and does not expose controls for changing account role, email, or password.
