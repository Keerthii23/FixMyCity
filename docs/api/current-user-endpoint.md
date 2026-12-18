# Current User Profile

GET /api/v1/users/me returns the authenticated account's safe profile fields.

PATCH /api/v1/users/me updates the display name of the authenticated account.

Request:

    {
      "fullName": "Updated Display Name"
    }

The name must contain 2 to 100 non-whitespace characters. The service derives the account from the JWT subject; callers cannot choose a user ID or change their email, role, password, enabled state, or department through this endpoint. Successful updates are recorded in the append-only audit trail as PROFILE_UPDATED.


## Account timestamps

The safe profile response includes `createdAt` and `updatedAt` as ISO-8601 instants. `createdAt` is the account creation time; `updatedAt` is maintained by the persistence lifecycle and reflects the most recent account update, including profile and credential changes. These fields are read-only and are not accepted in profile update requests.
