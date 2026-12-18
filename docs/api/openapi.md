# OpenAPI and Swagger UI

The backend publishes its generated OpenAPI 3 specification at:

- GET /v3/api-docs
- GET /v3/api-docs.yaml

Swagger UI is available at /swagger-ui/index.html.

The documentation endpoints remain behind the existing stateless API authentication policy. Sign in through the authentication endpoint, use a valid access token in Swagger UI's Authorize dialog as a Bearer token, and then invoke protected operations. The OpenAPI components include the bearer-jwt HTTP security scheme. Public authentication and category endpoints remain callable without a token.

The specification is generated from the Spring MVC controller mappings and DTOs; it is not a manually maintained duplicate of the endpoint list.
