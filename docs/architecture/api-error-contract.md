# REST API error contract

FixMyCity returns a consistent JSON body when an API request fails. Clients can rely on the same top-level fields across domain, validation, and server errors.

## Response shape

```json
{
  "timestamp": "2026-12-18T10:30:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Issue was not found.",
  "path": "/api/v1/issues/123",
  "validationErrors": {}
}
```

| Field | Meaning |
| --- | --- |
| `timestamp` | UTC instant when the error was handled |
| `status` | HTTP status code |
| `error` | HTTP status description |
| `message` | Safe, client-facing explanation |
| `path` | Request path |
| `validationErrors` | Field or parameter messages; empty when not applicable |

## Status mapping

| Condition | HTTP status |
| --- | ---: |
| Requested resource does not exist | 404 Not Found |
| Duplicate resource or data-integrity conflict | 409 Conflict |
| Invalid request body or parameter | 400 Bad Request |
| Unexpected server-side failure | 500 Internal Server Error |

Validation responses include a `validationErrors` object keyed by field or parameter. The API does not return exception stack traces, SQL details, or internal implementation messages to clients. Unexpected failures are logged server-side and return a generic message.

## Implementation

- `ApiError` is the shared immutable response model.
- `ResourceNotFoundException` and `DuplicateResourceException` express common domain failure conditions.
- `GlobalExceptionHandler` maps known failures and validation errors to HTTP responses.
- MVC tests cover 400, 404, 409, and safe 500 response behavior.
