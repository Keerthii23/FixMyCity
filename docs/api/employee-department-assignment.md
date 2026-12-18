# Employee Department Assignment

Only users with the SYSTEM_ADMIN role can assign employees to departments.

## Assign or reassign an employee

PATCH /api/v1/admin/employees/{employeeId}/department

Request body:

    {
      "departmentId": 12
    }

The employee ID must identify an enabled account with the EMPLOYEE role. The department must exist and be active. Reassigning an employee updates the department reference and writes an EMPLOYEE_ASSIGNED_TO_DEPARTMENT audit event. Repeating the same assignment is idempotent and does not create a duplicate audit event.

- Unknown employee or department: HTTP 404.
- Non-employee account: HTTP 409.
- Missing or invalid department ID: HTTP 400.
- Other roles cannot invoke the endpoint.
