package com.fixmycity.attachment.dto;

import java.util.List;

public record IssueAttachmentPageResponse(
        List<IssueAttachmentResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) { }
