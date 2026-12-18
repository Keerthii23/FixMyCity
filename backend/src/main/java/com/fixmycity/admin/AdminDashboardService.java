package com.fixmycity.admin;

import com.fixmycity.admin.dto.AdminDashboardOverview;
import com.fixmycity.admin.dto.CategoryIssueCount;
import java.util.List;
import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.issue.CivicIssueRepository;
import com.fixmycity.issue.IssueStatus;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.springframework.security.access.AccessDeniedException;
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

    public AdminDashboardOverview getOverview(String authenticatedEmail) {
        UserAccount actor = userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
        if (actor.getRole() == UserRole.SYSTEM_ADMIN) {
            Map<IssueStatus, Long> counts = new EnumMap<>(IssueStatus.class);
            for (IssueStatus status : IssueStatus.values()) counts.put(status, issueRepository.countByStatus(status));
            long totalIssues = counts.values().stream().mapToLong(Long::longValue).sum();
            return new AdminDashboardOverview(totalIssues, userRepository.count(), counts,
                    "SYSTEM_WIDE", null, null, Instant.now());
        }
        if (actor.getRole() != UserRole.DEPARTMENT_ADMIN) {
            throw new AccessDeniedException("Only administrators can view dashboard metrics.");
        }
        if (actor.getDepartment() == null) {
            return new AdminDashboardOverview(0, 0, emptyCounts(), "DEPARTMENT_UNASSIGNED", null, null, Instant.now());
        }
        Long departmentId = actor.getDepartment().getId();
        Map<IssueStatus, Long> counts = new EnumMap<>(IssueStatus.class);
        for (IssueStatus status : IssueStatus.values()) {
            counts.put(status, issueRepository.countByAssignedDepartment_IdAndStatus(departmentId, status));
        }
        long totalIssues = counts.values().stream().mapToLong(Long::longValue).sum();
        return new AdminDashboardOverview(totalIssues, userRepository.countByDepartment_Id(departmentId),
                counts, "DEPARTMENT", departmentId, actor.getDepartment().getName(), Instant.now());
    }

    public List<CategoryIssueCount> getCategoryBreakdown(String authenticatedEmail) {
        UserAccount actor = userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
        List<Object[]> rows;
        if (actor.getRole() == UserRole.SYSTEM_ADMIN) {
            rows = issueRepository.countIssuesByCategory();
        } else if (actor.getRole() == UserRole.DEPARTMENT_ADMIN) {
            if (actor.getDepartment() == null) return List.of();
            rows = issueRepository.countIssuesByCategoryForDepartment(actor.getDepartment().getId());
        } else {
            throw new AccessDeniedException("Only administrators can view dashboard metrics.");
        }
        return rows.stream().map(row -> new CategoryIssueCount((String) row[0], ((Number) row[1]).longValue())).toList();
    }

    private Map<IssueStatus, Long> emptyCounts() {
        Map<IssueStatus, Long> counts = new EnumMap<>(IssueStatus.class);
        for (IssueStatus status : IssueStatus.values()) counts.put(status, 0L);
        return counts;
    }
}
