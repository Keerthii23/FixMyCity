# Citizen issue reporting and duplicate checks

Before submitting a report, citizens may choose **Check for similar reports**. The form sends the selected category and title to `GET /api/v1/issues/similar` and displays only safe summary fields (report title, status, and report date). Suggestions are advisory: they do not block a new report, and the citizen can still submit when no match is found.
