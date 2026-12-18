package com.fixmycity.issue.dto;
import com.fixmycity.issue.IssueStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public record UpdateIssueStatusRequest(@NotNull IssueStatus status,@Size(max=500) String comment){}
