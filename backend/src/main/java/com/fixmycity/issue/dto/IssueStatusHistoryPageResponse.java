package com.fixmycity.issue.dto;

import java.util.List;

public record IssueStatusHistoryPageResponse(
        List<IssueStatusHistoryResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) { }
