package com.fixmycity.issue.dto;

import com.fixmycity.issue.IssuePriority;
import com.fixmycity.issue.IssueStatus;

import java.time.Instant;

public record IssueResponse(
        Long id,
        String title,
        String description,
        Long categoryId,
        String categoryName,
        Long reporterId,
        IssueStatus status,
        IssuePriority priority,
        Instant createdAt,
        Instant updatedAt,
        IssueLocationResponse location
) {
}
