# Issue resolution feedback

A citizen can submit one feedback entry for an issue they reported after its status becomes `RESOLVED`.

## POST /api/v1/issues/{issueId}/feedback

Request fields:
- `rating`: required integer from 1 to 5.
- `comment`: optional text up to 1,000 characters.

The API verifies issue ownership and resolution status. A unique database constraint prevents multiple feedback entries for one issue. Attempts to rate an unresolved issue return `409 Conflict`; issues owned by another account are not disclosed.
