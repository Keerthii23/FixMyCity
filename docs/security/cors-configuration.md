# Cross-origin request policy

The API's CORS allowlist is configured with `CORS_ALLOWED_ORIGINS`, a comma-separated list of exact trusted origins. The local development default is `http://localhost:5173`.

The API allows the required REST methods and the `Authorization`, `Content-Type`, and `X-Request-Id` request headers. It exposes `X-Request-Id` to browser clients. Credentialed cross-origin requests are disabled; bearer tokens are sent explicitly through the authorization header.

Production deployments must set the allowlist to the exact frontend origins they operate. Do not use a wildcard origin.
