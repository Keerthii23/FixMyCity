# Employee assigned-issue status history

Employees can retrieve the chronological status history for an issue assigned to their own account.

## Endpoint

`GET /api/v1/employee/issues/{issueId}/history`

Requires an authenticated employee access token.

## Response

Returns an array of status history entries ordered by `changedAt` and then history ID, both ascending. Each entry contains the previous status, new status, optional comment, staff display name, and timestamp.

## Access control

The service verifies that the authenticated account has the EMPLOYEE role and that the requested issue is currently assigned to that employee. Issues assigned to another employee, or issues that do not exist, return the standard not-found response so assignment details are not disclosed.

## Validation coverage

Integration tests cover successful access by the assigned employee and rejection of access by a different employee.
