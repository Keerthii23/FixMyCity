package com.fixmycity.issue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IssueCommentRequest(@NotBlank @Size(max = 500) String comment) { }
