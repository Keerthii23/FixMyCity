# Department Administrator Queue UI

Department administrators can open Department issue queue from their dashboard. The shared issue-queue component loads GET /api/v1/department/issues/mine using the current bearer token and displays assigned issue details, status, employee, department, report date, and pagination. The server derives the department from the authenticated account; the UI never supplies a department identifier.


The queue filter bar includes a category selector populated from the public active-category catalog. Selecting a category resets pagination and combines the category with the existing status, priority, and text filters. Clearing filters restores all categories.


The shared staff queue also provides a **Sort by age** selector. Newest first remains the default; Oldest first requests the queue's `oldestFirst=true` ordering. Changing the sort resets pagination, and clearing filters restores newest-first ordering.
