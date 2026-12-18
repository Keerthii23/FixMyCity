package com.fixmycity.admin;

import com.fixmycity.admin.dto.AdminDashboardOverview;
import com.fixmycity.admin.dto.CategoryIssueCount;
import com.fixmycity.admin.dto.FeedbackSummary;
import com.fixmycity.feedback.IssueFeedbackRepository;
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
import java.util.LinkedHashMap;

@Service
@Transactional(readOnly = true)
public class AdminDashboardService {
    private final CivicIssueRepository issueRepository;
    private final UserAccountRepository userRepository;
    private final IssueFeedbackRepository feedbackRepository;

    public AdminDashboardService(CivicIssueRepository issueRepository, UserAccountRepository userRepository,
                                 IssueFeedbackRepository feedbackRepository) {
        this.issueRepository = issueRepository;
        this.userRepository = userRepository;
        this.feedbackRepository = feedbackRepository;
    }

    public AdminDashboardOverview getOverview(String authenticatedEmail) {
        UserAccount actor = userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
        if (actor.getRole() == UserRole.SYSTEM_ADMIN) {
            Map<IssueStatus, Long> counts = new EnumMap<>(IssueStatus.class);
            for (IssueStatus status : IssueStatus.values()) counts.put(status, issueRepository.countByStatus(status));
            long totalIssues = counts.values().stream().mapToLong(Long::longValue).sum();
            return new AdminDashboardOverview(totalIssues, userRepository.count(), getRoleCounts(null), counts,
                    "SYSTEM_WIDE", null, null, Instant.now());
        }
        if (actor.getRole() != UserRole.DEPARTMENT_ADMIN) {
            throw new AccessDeniedException("Only administrators can view dashboard metrics.");
        }
        if (actor.getDepartment() == null) {
            return new AdminDashboardOverview(0, 0, emptyRoleCounts(), emptyCounts(), "DEPARTMENT_UNASSIGNED", null, null, Instant.now());
        }
        Long departmentId = actor.getDepartment().getId();
        Map<IssueStatus, Long> counts = new EnumMap<>(IssueStatus.class);
        for (IssueStatus status : IssueStatus.values()) {
            counts.put(status, issueRepository.countByAssignedDepartment_IdAndStatus(departmentId, status));
        }
        long totalIssues = counts.values().stream().mapToLong(Long::longValue).sum();
        return new AdminDashboardOverview(totalIssues, userRepository.countByDepartment_Id(departmentId), getRoleCounts(departmentId),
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

    public FeedbackSummary getFeedbackSummary(String authenticatedEmail) {
        UserAccount actor = userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
        List<Object[]> aggregateRows;
        List<Object[]> ratings;
        if (actor.getRole() == UserRole.SYSTEM_ADMIN) {
            aggregateRows = feedbackRepository.summarizeAllFeedback();
            ratings = feedbackRepository.countAllFeedbackByRating();
        } else if (actor.getRole() == UserRole.DEPARTMENT_ADMIN) {
            if (actor.getDepartment() == null) return emptyFeedbackSummary();
            Long departmentId = actor.getDepartment().getId();
            aggregateRows = feedbackRepository.summarizeFeedbackForDepartment(departmentId);
            ratings = feedbackRepository.countFeedbackByRatingForDepartment(departmentId);
        } else {
            throw new AccessDeniedException("Only administrators can view feedback metrics.");
        }
        Object[] aggregate = aggregateRows.get(0);
        long total = ((Number) aggregate[0]).longValue();
        double average = aggregate[1] == null ? 0.0 : ((Number) aggregate[1]).doubleValue();
        Map<Integer, Long> ratingCounts = new LinkedHashMap<>();
        for (int rating = 1; rating <= 5; rating++) ratingCounts.put(rating, 0L);
        for (Object[] row : ratings) ratingCounts.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        return new FeedbackSummary(total, Math.round(average * 100.0) / 100.0, ratingCounts);
    }

    private FeedbackSummary emptyFeedbackSummary() {
        Map<Integer, Long> ratingCounts = new LinkedHashMap<>();
        for (int rating = 1; rating <= 5; rating++) ratingCounts.put(rating, 0L);
        return new FeedbackSummary(0, 0.0, ratingCounts);
    }

    private Map<UserRole, Long> getRoleCounts(Long departmentId) {
        Map<UserRole, Long> counts = new EnumMap<>(UserRole.class);
        for (UserRole role : UserRole.values()) {
            counts.put(role, departmentId == null
                    ? userRepository.countByRole(role)
                    : userRepository.countByDepartment_IdAndRole(departmentId, role));
        }
        return counts;
    }

    private Map<UserRole, Long> emptyRoleCounts() {
        Map<UserRole, Long> counts = new EnumMap<>(UserRole.class);
        for (UserRole role : UserRole.values()) counts.put(role, 0L);
        return counts;
    }

    private Map<IssueStatus, Long> emptyCounts() {
        Map<IssueStatus, Long> counts = new EnumMap<>(IssueStatus.class);
        for (IssueStatus status : IssueStatus.values()) counts.put(status, 0L);
        return counts;
    }
}
