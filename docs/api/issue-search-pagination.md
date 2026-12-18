# Citizen issue search and pagination

Authenticated citizens can call `GET /api/v1/issues/mine/search` to retrieve a paginated view of their own reports.

Supported query parameters:
- `page`: zero-based page index (default 0).
- `size`: page size from 1 to 50 (default 20).
- `status`: optional issue status enum.
- `categoryId`: optional category ID.

Results are sorted newest first. The response includes items, page, size, total element count, total page count, and first/last flags. The reporter ID is always taken from the authenticated token, so filters cannot expose another citizen's issues.
