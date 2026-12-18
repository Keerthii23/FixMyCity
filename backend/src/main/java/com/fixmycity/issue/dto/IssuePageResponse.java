package com.fixmycity.issue.dto;

import java.util.List;

public record IssuePageResponse(
        List<IssueResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public IssuePageResponse {
        items = List.copyOf(items);
    }
}
