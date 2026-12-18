# Civic issue submission

## POST /api/v1/issues

Creates a civic issue for the account represented by the validated bearer token.

### Request

```json
{
  "title": "Broken street light",
  "description": "The light near the public park is not working.",
  "categoryId": 2
}
```

The title is required and limited to 120 characters. The description is required and limited to 5,000 characters. The category must exist and be active.

### Server-controlled fields

The reporter is resolved from the JWT subject. The initial status is `OPEN` and the initial priority is `MEDIUM`; clients cannot submit or override either field.

### Response

Returns the created issue ID, text, category summary, reporter ID, initial workflow values, and timestamps. The endpoint responds with `201 Created`.
