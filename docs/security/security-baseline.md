# Security baseline

## Current behavior

The API uses Spring Security with stateless request handling. The health endpoint
(/actuator/health) is public for infrastructure probes. All other HTTP requests
are denied until a feature introduces an explicitly authenticated and authorized
route. This is intentional: newly added controllers must not become public by
accident.

CSRF, form login, HTTP Basic, logout, and request caching are disabled because
the API is being designed for stateless bearer-token authentication rather than
browser-managed server sessions. Do not introduce cookie-based authentication
without revisiting the CSRF policy.

## Password storage

The shared PasswordEncoder uses BCrypt with a work factor of 12. Application
services must encode raw passwords before persistence and must never log, return,
or otherwise expose raw passwords or password hashes. Password verification
must use PasswordEncoder.matches; never compare hashes directly.

## Authorization requirements for future routes

- Public registration must assign the CITIZEN role on the server. Never trust a
  client-supplied role or accept self-registration as employee or administrator.
- Authenticated routes must derive the principal from a verified token, not from
  request parameters or body fields.
- Enforce role and resource ownership at the service boundary as well as the
  HTTP boundary where appropriate.
- Return safe authentication/authorization errors without disclosing whether an
  account exists or exposing credentials.
- Keep signing keys and database credentials outside source control. Production
  startup must use managed secrets or environment injection and strong keys.
- Add focused tests for unauthenticated access, role restrictions, ownership,
  token expiry, and invalid/revoked tokens as each capability is introduced.

## Next implementation step

The next authentication change should add a reviewed JWT implementation, token
validation, registration and login DTOs, server-controlled citizen registration,
and integration tests. Refresh-token rotation and revocation should be designed
before persistent refresh tokens are introduced.
