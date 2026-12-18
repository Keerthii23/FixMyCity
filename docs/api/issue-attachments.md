# Civic Issue Image Attachments

Authenticated users with access to an issue can upload, list, and download its image attachments.

- POST /api/v1/issues/{issueId}/attachments (multipart field: file)
- GET /api/v1/issues/{issueId}/attachments
- GET /api/v1/issues/{issueId}/attachments/{attachmentId}/content

The service accepts PNG, JPEG, and WebP images up to 5 MB. It checks file signatures rather than trusting the supplied MIME type, sanitizes the original display filename, and stores content under a random UUID-based key outside the public web root. Client-supplied paths are never used as storage paths.

Issue access is enforced on every operation: citizens must own the issue, employees must be assigned to it, department administrators must belong to its assigned department, and system administrators may access any issue. Upload metadata is stored in MySQL and upload actions are written to the audit trail.

Configure UPLOAD_DIR to a persistent, private directory in production. The default local directory is intended for development only; production deployments should use durable private storage and backups.


Attachment downloads are returned as forced attachments with `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`. These headers prevent browsers from interpreting uploaded bytes as active content and discourage caching of private evidence files.


Assigned employees can also upload work/resolution evidence to issues assigned to their own account. Department administrators and system administrators retain their existing access. Uploads are limited to 5 MB and validated by image signature (PNG, JPEG, or WebP); an employee cannot attach files to another employee's issue.


## Paginated attachment metadata

For reports with many evidence files, use `GET /api/v1/issues/{issueId}/attachments/page?page=0&size=20`. The response includes `items`, `page`, `size`, `totalElements`, `totalPages`, `first`, and `last`. Page indexes are zero-based and page sizes must be between 1 and 100. Metadata is ordered by upload time ascending and attachment ID ascending. The existing `GET /api/v1/issues/{issueId}/attachments` endpoint remains available for clients that need the complete list. The same issue-level authorization checks apply to both endpoints.
