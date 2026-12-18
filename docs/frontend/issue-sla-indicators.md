# Issue SLA indicators

Citizen issue history and staff issue queues display the resolution deadline returned by the issue API.

## Response fields

- `slaDueAt`: ISO-8601 timestamp calculated from the issue creation time and priority policy.
- `slaBreached`: whether the issue is currently past its target while it remains unresolved.

The frontend treats both fields as optional so that older API responses remain renderable. If the deadline is absent or invalid, the SLA indicator is omitted.

## Display behavior

- An issue within its target displays **Resolution target** and the localized deadline.
- An overdue, unresolved issue displays **SLA breached** and the deadline.
- Citizen, employee, and department issue views share the same indicator component to keep wording consistent.

The backend policy uses elapsed calendar hours. Priority targets and their production caveats are documented in [Issue resolution SLA](../api/issue-resolution-sla.md).
