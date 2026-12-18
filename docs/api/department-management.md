# Department Management API

Department administration is restricted to users with the SYSTEM_ADMIN role.

## List departments

GET /api/v1/admin/departments

Returns all departments ordered by name, including ID, name, normalized code, description, active state, and creation timestamp.

## Create a department

POST /api/v1/admin/departments

Example request:

    {
      "name": "Roads and Bridges",
      "code": "ROADS",
      "description": "Maintains public roads and bridges."
    }

- Name: 2 to 100 characters.
- Code: 2 to 20 letters, numbers, underscores, or hyphens. Codes are normalized to uppercase.
- Description: required, up to 500 characters.
- Department names and codes must be unique, ignoring case.
- Successful creation writes a DEPARTMENT_CREATED event to the append-only audit trail.
- Duplicate names or codes return HTTP 409; invalid payloads return HTTP 400.
- Employee and citizen roles cannot list or create departments.
