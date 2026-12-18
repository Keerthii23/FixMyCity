package com.fixmycity.feedback.dto;

import java.time.Instant;

public record FeedbackResponse(Long id, Long issueId, int rating, String comment, Instant createdAt) {
}
