package com.fixmycity.issue.dto;

import com.fixmycity.issue.IssueStatus;
import java.time.Instant;

public record IssueStatusHistoryResponse(
        Long id,
        IssueStatus previousStatus,
        IssueStatus newStatus,
        String comment,
        String changedByName,
        Instant changedAt
) { }
