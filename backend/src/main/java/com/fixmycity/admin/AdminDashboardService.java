package com.fixmycity.admin;

import com.fixmycity.admin.dto.AdminDashboardOverview;
import com.fixmycity.issue.CivicIssueRepository;
import com.fixmycity.issue.IssueStatus;
import com.fixmycity.user.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AdminDashboardService {
    private final CivicIssueRepository issueRepository;
    private final UserAccountRepository userRepository;

    public AdminDashboardService(CivicIssueRepository issueRepository, UserAccountRepository userRepository) {
        this.issueRepository = issueRepository;
        this.userRepository = userRepository;
    }

    public AdminDashboardOverview getOverview() {
        Map<IssueStatus, Long> counts = new EnumMap<>(IssueStatus.class);
        for (IssueStatus status : IssueStatus.values()) {
            counts.put(status, issueRepository.countByStatus(status));
        }
        long totalIssues = counts.values().stream().mapToLong(Long::longValue).sum();
        return new AdminDashboardOverview(totalIssues, userRepository.count(), counts, Instant.now());
    }
}
