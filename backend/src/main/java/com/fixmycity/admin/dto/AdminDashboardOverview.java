package com.fixmycity.admin.dto;

import com.fixmycity.issue.IssueStatus;
import java.time.Instant;
import java.util.Map;

public record AdminDashboardOverview(
        long totalIssues,
        long totalAccounts,
        Map<IssueStatus, Long> issuesByStatus,
        String scope,
        Long departmentId,
        String departmentName,
        Instant generatedAt
) {
    public AdminDashboardOverview {
        issuesByStatus = Map.copyOf(issuesByStatus);
    }
}
