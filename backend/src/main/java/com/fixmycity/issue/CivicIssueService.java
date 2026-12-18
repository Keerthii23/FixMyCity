package com.fixmycity.issue;

import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.issue.dto.CreateIssueRequest;
import com.fixmycity.issue.dto.IssueResponse;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CivicIssueService {

    private final CivicIssueRepository civicIssueRepository;
    private final IssueCategoryRepository issueCategoryRepository;
    private final UserAccountRepository userAccountRepository;

    public CivicIssueService(
            CivicIssueRepository civicIssueRepository,
            IssueCategoryRepository issueCategoryRepository,
            UserAccountRepository userAccountRepository
    ) {
        this.civicIssueRepository = civicIssueRepository;
        this.issueCategoryRepository = issueCategoryRepository;
        this.userAccountRepository = userAccountRepository;
    }

    public IssueResponse createIssue(String authenticatedEmail, CreateIssueRequest request) {
        UserAccount reporter = userAccountRepository.findByEmailIgnoreCase(authenticatedEmail)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));

        IssueCategory category = issueCategoryRepository.findById(request.categoryId())
                .filter(IssueCategory::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("The selected issue category was not found."));

        CivicIssue saved = civicIssueRepository.saveAndFlush(new CivicIssue(
                request.title().trim(),
                request.description().trim(),
                category,
                reporter
        ));

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<IssueResponse> getMyIssues(String authenticatedEmail) {
        UserAccount reporter = findEnabledReporter(authenticatedEmail);
        return civicIssueRepository.findAllByReporterIdOrderByCreatedAtDesc(reporter.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public IssueResponse getMyIssue(String authenticatedEmail, Long issueId) {
        UserAccount reporter = findEnabledReporter(authenticatedEmail);
        CivicIssue issue = civicIssueRepository.findByIdAndReporterId(issueId, reporter.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        return toResponse(issue);
    }

    private UserAccount findEnabledReporter(String authenticatedEmail) {
        return userAccountRepository.findByEmailIgnoreCase(authenticatedEmail)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
    }

    private IssueResponse toResponse(CivicIssue issue) {
        return new IssueResponse(
                issue.getId(),
                issue.getTitle(),
                issue.getDescription(),
                issue.getCategory().getId(),
                issue.getCategory().getName(),
                issue.getReporter().getId(),
                issue.getStatus(),
                issue.getPriority(),
                issue.getCreatedAt(),
                issue.getUpdatedAt()
        );
    }
}
