# Citizen issue history

Authenticated citizens can retrieve only issues associated with the account represented by their JWT subject.

- `GET /api/v1/issues/mine` returns the citizen's issues, newest first.
- `GET /api/v1/issues/{issueId}` returns one issue only when the authenticated citizen owns it.

The repository queries include the reporter ID in the database predicate. Missing issues and issues owned by another citizen both return `404 Not Found`, avoiding disclosure of another user's issue identifiers.
