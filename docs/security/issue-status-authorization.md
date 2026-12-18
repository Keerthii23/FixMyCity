# Issue Status Authorization

Issue status updates are restricted by both role and assignment scope.

- SYSTEM_ADMIN: may update any issue, subject to the allowed status transition rules.
- EMPLOYEE: may update only an issue whose assigned employee ID matches the authenticated account.
- DEPARTMENT_ADMIN: may update only issues whose assigned department matches the administrator's department.
- CITIZEN: cannot update issue status.

The authenticated account is resolved from the JWT subject. Client-supplied employee or department IDs are never used to determine authorization. An out-of-scope update returns HTTP 403 without changing issue status, history, notifications, or audit events.
