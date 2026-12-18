# Frontend Profile Management

The signed-in dashboard links to /profile. The profile page lets the current user update their display name and shows their email address as read-only. Updates use PATCH /api/v1/users/me with the current bearer access token. The server response replaces the in-memory session user so the dashboard greeting updates immediately.

The UI validates the display name, presents success and API error feedback, and does not expose controls for changing account role, email, or password.


The profile page also supports password changes. Users must provide their current password, enter a new password of 12–72 characters, and confirm it. The server verifies the current password, enforces BCrypt's 72-byte limit, saves a new hash, and audits successful changes. The frontend clears the password fields after success and does not send a request when confirmation differs.
