package com.fixmycity.feedback;

import com.fixmycity.common.exception.DuplicateResourceException;
import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.feedback.dto.CreateFeedbackRequest;
import com.fixmycity.feedback.dto.FeedbackResponse;
import com.fixmycity.feedback.dto.FeedbackStatusResponse;
import com.fixmycity.issue.CivicIssue;
import com.fixmycity.issue.CivicIssueRepository;
import com.fixmycity.issue.IssueStatus;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class IssueFeedbackService {
    private final IssueFeedbackRepository feedbackRepository;
    private final CivicIssueRepository issueRepository;
    private final UserAccountRepository userRepository;

    public IssueFeedbackService(IssueFeedbackRepository feedbackRepository, CivicIssueRepository issueRepository,
                                UserAccountRepository userRepository) {
        this.feedbackRepository = feedbackRepository;
        this.issueRepository = issueRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public FeedbackStatusResponse getFeedbackStatus(String email, Long issueId) {
        UserAccount citizen = userRepository.findByEmailIgnoreCase(email).filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
        CivicIssue issue = issueRepository.findByIdAndReporterId(issueId, citizen.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        if (issue.getStatus() != IssueStatus.RESOLVED) {
            throw new FeedbackNotAllowedException("Feedback is available after an issue is resolved.");
        }
        return feedbackRepository.findByIssueId(issueId)
                .map(value -> new FeedbackStatusResponse(true, toResponse(value)))
                .orElseGet(() -> new FeedbackStatusResponse(false, null));
    }

    public FeedbackResponse submitFeedback(String email, Long issueId, CreateFeedbackRequest request) {
        UserAccount citizen = userRepository.findByEmailIgnoreCase(email).filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
        CivicIssue issue = issueRepository.findByIdAndReporterId(issueId, citizen.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        if (issue.getStatus() != IssueStatus.RESOLVED) {
            throw new FeedbackNotAllowedException("Feedback can be submitted after an issue is resolved.");
        }
        if (feedbackRepository.existsByIssueId(issueId)) {
            throw new DuplicateResourceException("Feedback has already been submitted for this issue.");
        }
        IssueFeedback feedback = feedbackRepository.saveAndFlush(
                new IssueFeedback(issue, citizen, request.rating(), request.comment())
        );
        return toResponse(feedback);
    }

    public FeedbackResponse updateFeedback(String email, Long issueId, CreateFeedbackRequest request) {
        UserAccount citizen = userRepository.findByEmailIgnoreCase(email).filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
        CivicIssue issue = issueRepository.findByIdAndReporterId(issueId, citizen.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        if (issue.getStatus() != IssueStatus.RESOLVED) {
            throw new FeedbackNotAllowedException("Feedback can be updated only while the issue remains resolved.");
        }
        IssueFeedback feedback = feedbackRepository.findByIssueIdAndCitizenId(issueId, citizen.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Feedback for this issue was not found."));
        feedback.update(request.rating(), request.comment());
        return toResponse(feedbackRepository.saveAndFlush(feedback));
    }

    private FeedbackResponse toResponse(IssueFeedback feedback) {
        return new FeedbackResponse(feedback.getId(), feedback.getIssue().getId(),
                feedback.getRating(), feedback.getComment(), feedback.getCreatedAt());
    }
}
