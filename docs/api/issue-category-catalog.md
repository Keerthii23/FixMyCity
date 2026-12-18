# Issue category catalog

## GET /api/v1/categories

Returns the active civic issue categories in configured display order. This read-only endpoint is public so a citizen can understand the available report types before signing in.

Each item exposes its stable numeric ID, display name, URL-friendly slug, and short description. Internal activation and ordering fields are not exposed.

The initial catalog covers roads, lighting, water, drainage, waste, parks, traffic, and public infrastructure. Category changes are versioned through Flyway migrations.


## Retrieve one category by slug

`GET /api/v1/categories/{slug}` returns an active category by its stable slug. Lookup is case-insensitive and trims surrounding whitespace. The response contains the category ID, display name, slug, and description. Unknown or inactive slugs return HTTP 404. Use slugs for stable client-side references instead of hard-coding numeric database IDs.
