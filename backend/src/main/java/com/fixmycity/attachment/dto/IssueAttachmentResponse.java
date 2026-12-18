package com.fixmycity.attachment.dto;

import java.time.Instant;

public record IssueAttachmentResponse(Long id, Long issueId, Long uploadedById,
        String originalFileName, String contentType, long fileSize, Instant createdAt) { }
