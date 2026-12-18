# Issue Status Actions in Staff Queues

Employee and department queue pages expose forward-only status actions:
- ASSIGNED issues can be moved to IN_PROGRESS with a work-started comment.
- IN_PROGRESS issues can be moved to RESOLVED with a resolution comment.

The page sends the authenticated bearer token to PATCH /api/v1/issues/{issueId}/status and updates the displayed issue only after the server confirms the change. The backend remains authoritative for employee assignment and department scope; the frontend does not supply actor IDs.
