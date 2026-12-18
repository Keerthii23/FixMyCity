# Frontend Issue Evidence Upload

The civic issue reporting form accepts up to five PNG, JPEG, or WebP images, each no larger than 5 MB. Selected file names and sizes are shown before submission. The form creates the issue first and then uploads each image through the authenticated attachment API.

If an upload fails after the issue is created, the form retains the created issue ID and tracks successfully uploaded files. Retrying uploads only the remaining files and does not create a duplicate civic issue.
