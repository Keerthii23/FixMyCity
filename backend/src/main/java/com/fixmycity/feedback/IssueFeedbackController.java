package com.fixmycity.feedback;

import com.fixmycity.feedback.dto.CreateFeedbackRequest;
import com.fixmycity.feedback.dto.FeedbackResponse;
import com.fixmycity.feedback.dto.FeedbackStatusResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/issues/{issueId}/feedback")
public class IssueFeedbackController {
    private final IssueFeedbackService feedbackService;

    public IssueFeedbackController(IssueFeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @GetMapping
    public FeedbackStatusResponse getFeedbackStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable Long issueId) {
        return feedbackService.getFeedbackStatus(jwt.getSubject(), issueId);
    }

    @PutMapping
    public FeedbackResponse updateFeedback(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long issueId,
            @Valid @RequestBody CreateFeedbackRequest request
    ) {
        return feedbackService.updateFeedback(jwt.getSubject(), issueId, request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeedbackResponse submitFeedback(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long issueId,
            @Valid @RequestBody CreateFeedbackRequest request
    ) {
        return feedbackService.submitFeedback(jwt.getSubject(), issueId, request);
    }
}
