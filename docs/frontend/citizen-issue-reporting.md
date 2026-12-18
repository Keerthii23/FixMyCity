# Citizen issue reporting and duplicate checks

Before submitting a report, citizens may choose **Check for similar reports**. The form sends the selected category and title to `GET /api/v1/issues/similar` and displays only safe summary fields (report title, status, and report date). Suggestions are advisory: they do not block a new report, and the citizen can still submit when no match is found.


Citizens can expand **View evidence** on any report to load its uploaded evidence metadata on demand. The list is cached while the page remains open and shows the original file name, size, and upload date. Each file can be downloaded through the authenticated, issue-scoped attachment content endpoint.
