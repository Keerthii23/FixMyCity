package com.fixmycity.issue.dto;

import com.fixmycity.issue.IssueStatus;
import java.time.Instant;

public record SimilarIssueResponse(Long id, String title, IssueStatus status, Instant createdAt) { }
