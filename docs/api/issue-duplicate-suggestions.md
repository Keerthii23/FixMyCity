# Similar civic issue suggestions

Authenticated citizens can request likely existing reports before submitting a new issue:

`GET /api/v1/issues/similar?categoryId=2&query=broken%20street%20light`

The search text must contain 3–120 characters. Results are limited to five recent reports in the selected category whose title or description contains the search text. Resolved and rejected issues are excluded. Results intentionally expose only the report ID, title, current status, and creation time; reporter identity and full descriptions are not returned.
