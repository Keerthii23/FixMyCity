# Issue category catalog

## GET /api/v1/categories

Returns the active civic issue categories in configured display order. This read-only endpoint is public so a citizen can understand the available report types before signing in.

Each item exposes its stable numeric ID, display name, URL-friendly slug, and short description. Internal activation and ordering fields are not exposed.

The initial catalog covers roads, lighting, water, drainage, waste, parks, traffic, and public infrastructure. Category changes are versioned through Flyway migrations.
