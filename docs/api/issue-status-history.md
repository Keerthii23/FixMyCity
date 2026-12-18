# Citizen issue status history

Authenticated citizens can retrieve the status timeline for an issue they reported.

## Endpoint

`GET /api/v1/issues/{issueId}/history`

The endpoint returns status changes in chronological order. Each entry includes:
- `id`: status-history record identifier.
- `previousStatus` and `newStatus`: the status transition.
- `comment`: optional update comment.
- `changedByName`: display name of the account that made the change.
- `changedAt`: timestamp of the transition in ISO-8601 format.

## Access control

The authenticated account must own the requested issue. Requests for issues reported by another citizen return the same not-found response used by the issue detail endpoint. The endpoint does not expose status history across citizens.

An issue with no recorded status changes returns an empty array.
