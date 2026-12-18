# Request correlation

The API adds an `X-Request-Id` response header to every HTTP response and places the same value in the SLF4J MDC under `requestId` while the request is being processed.

A caller-provided ID is reused only when it contains 8–64 safe ASCII letters, digits, dots, underscores, or hyphens. Missing or malformed values are replaced with a server-generated UUID. The filter always clears the MDC value in a `finally` block to prevent request context leaking between reused servlet threads.

Clients should include the response request ID when reporting an issue to support. Do not use this identifier as an authentication credential or authorization input.
