package com.fixmycity.feedback;

import com.fixmycity.feedback.dto.CreateFeedbackRequest;
import com.fixmycity.feedback.dto.FeedbackResponse;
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
