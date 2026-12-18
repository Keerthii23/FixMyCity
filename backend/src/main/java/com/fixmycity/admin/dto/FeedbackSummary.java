package com.fixmycity.admin.dto;

import java.util.Map;

public record FeedbackSummary(long totalResponses, double averageRating, Map<Integer, Long> ratingCounts) {
    public FeedbackSummary {
        ratingCounts = Map.copyOf(ratingCounts);
    }
}
