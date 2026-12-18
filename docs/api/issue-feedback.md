# Issue resolution feedback

A citizen can submit one feedback entry for an issue they reported after its status becomes `RESOLVED`.

## POST /api/v1/issues/{issueId}/feedback

Request fields:
- `rating`: required integer from 1 to 5.
- `comment`: optional text up to 1,000 characters.

The API verifies issue ownership and resolution status. A unique database constraint prevents multiple feedback entries for one issue. Attempts to rate an unresolved issue return `409 Conflict`; issues owned by another account are not disclosed.


## GET /api/v1/issues/{issueId}/feedback

Returns `{ "submitted": false, "feedback": null }` when the authenticated citizen owns a resolved issue but has not rated it yet. When feedback exists, `submitted` is `true` and `feedback` contains the saved rating, comment, and timestamp. The endpoint applies the same ownership and resolution checks as submission, so another citizen cannot inspect the response. Citizens can submit feedback from the resolved issue card; a saved response is displayed instead of a second submission form.


## Update submitted feedback

A citizen can revise the rating and comment they previously submitted for their own resolved issue with `PUT /api/v1/issues/{issueId}/feedback`. The request uses the same validation as feedback creation (`rating` 1–5 and an optional comment up to 1,000 characters). The issue must still be resolved, and the feedback must belong to the authenticated citizen. Other users and missing feedback records receive HTTP 404. The response retains the original `createdAt`; the persistence-managed `updatedAt` timestamp records the latest edit.


The citizen issue-history page displays previously submitted feedback and provides an **Edit feedback** action. The form is prefilled from the saved rating and comment. Saving changes calls the owner-authorized `PUT` endpoint and refreshes the displayed feedback; the original feedback is not submitted as a second record.
