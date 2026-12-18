# Issue resolution SLA indicators

Every issue response includes two additional fields:

- `slaDueAt`: the UTC instant by which the issue's priority-based resolution target is reached.
- `slaBreached`: whether the issue is still unresolved at or beyond that deadline.

## Initial calendar-hour targets

| Priority | Resolution target |
| --- | ---: |
| URGENT | 4 hours |
| HIGH | 24 hours |
| MEDIUM | 72 hours |
| LOW | 168 hours (7 days) |

The target clock starts at issue creation and uses elapsed calendar hours, not business hours. The deadline is calculated from the issue's original creation timestamp and priority. The current implementation does not pause the clock while an issue is assigned, waiting for a department, or otherwise in progress.

An issue is considered breached at the deadline instant. Resolved and rejected issues are never reported as currently breached, even if they were completed after the target. The API reports the current breach state when the issue is read; it does not persist a historical breach event or send a separate escalation notification.

These initial targets are application policy defaults. They should be reviewed with the civic authority before production use and can later be moved to department-managed configuration.

## Response example

```json
{
  "id": 42,
  "status": "IN_PROGRESS",
  "priority": "HIGH",
  "slaDueAt": "2026-12-19T10:30:00Z",
  "slaBreached": false
}
```

The fields are included in citizen issue details, citizen issue lists, employee queues, and department queues because they share the `IssueResponse` contract.
