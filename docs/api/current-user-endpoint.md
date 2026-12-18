# Current user endpoint

## GET /api/v1/users/me

Returns the profile summary for the account represented by the validated JWT subject.

### Authentication

Requires a valid bearer access token. The API reads the account email from the token subject; clients cannot select another user's identifier.

### Response

The response contains the account ID, full name, email, role, and creation timestamp. Password hashes and other authentication secrets are never serialized.

### Failure behavior

- `401 Unauthorized`: no valid bearer token is supplied.
- `404 Not Found`: the account no longer exists or has been disabled.
