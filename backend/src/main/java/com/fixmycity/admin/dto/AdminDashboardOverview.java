package com.fixmycity.admin.dto;

import com.fixmycity.issue.IssueStatus;
import com.fixmycity.user.UserRole;
import java.time.Instant;
import java.util.Map;

public record AdminDashboardOverview(
        long totalIssues,
        long totalAccounts,
        Map<UserRole, Long> accountsByRole,
        Map<IssueStatus, Long> issuesByStatus,
        String scope,
        Long departmentId,
        String departmentName,
        Instant generatedAt
) {
    public AdminDashboardOverview {
        accountsByRole = Map.copyOf(accountsByRole);
        issuesByStatus = Map.copyOf(issuesByStatus);
    }
}
