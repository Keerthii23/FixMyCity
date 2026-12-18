# End-to-End Civic Issue Lifecycle Verification

CivicIssueLifecycleIntegrationTest exercises a full API workflow across the backend modules:

1. A citizen submits a civic issue.
2. A system administrator reviews it and assigns it to an employee in a department.
3. The assigned employee advances the issue to IN_PROGRESS and RESOLVED.
4. The citizen submits resolution feedback.
5. The citizen receives the expected status notifications.
6. Status history and audit events are verified.

The test uses the H2 test profile for fast repeatability. Real MySQL migration compatibility is independently covered by MySqlSchemaIntegrationTest using Testcontainers.
