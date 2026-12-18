undefined

The employee queue accepts optional `status` and `priority` filters. Results remain restricted to the authenticated employee's assignments, and filters are applied before pagination. The employee workspace provides controls for both fields and resets to the first page when filters change.


Both employee and department issue queues support text search across issue titles and descriptions. Search text must contain 3–120 characters and is combined with the selected status and priority filters before pagination. Results remain scoped to the authenticated employee or department administrator.


The queue filter bar includes a category selector populated from the public active-category catalog. Selecting a category resets pagination and combines the category with the existing status, priority, and text filters. Clearing filters restores all categories.


The shared staff queue also provides a **Sort by age** selector. Newest first remains the default; Oldest first requests the queue's `oldestFirst=true` ordering. Changing the sort resets pagination, and clearing filters restores newest-first ordering.
