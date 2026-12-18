package com.fixmycity.issue;

import com.fixmycity.issue.dto.CreateIssueRequest;
import com.fixmycity.issue.dto.IssuePageResponse;
import com.fixmycity.issue.dto.IssueResponse;
import com.fixmycity.issue.dto.IssueStatusHistoryResponse;
import com.fixmycity.issue.dto.IssueStatusHistoryPageResponse;
import com.fixmycity.issue.dto.IssueCommentRequest;
import com.fixmycity.issue.dto.SimilarIssueResponse;
import com.fixmycity.issue.dto.UpdateIssueStatusRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/issues")
public class CivicIssueController {
    private final CivicIssueService service;
    public CivicIssueController(CivicIssueService service) { this.service = service; }

    @GetMapping("/mine")
    public List<IssueResponse> getMyIssues(@AuthenticationPrincipal Jwt jwt) {
        return service.getMyIssues(jwt.getSubject());
    }

    @GetMapping("/mine/search")
    public IssuePageResponse searchMyIssues(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) IssueStatus status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) IssuePriority priority,
            @RequestParam(required = false) Instant createdFrom,
            @RequestParam(required = false) Instant createdTo,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return service.searchMyIssues(jwt.getSubject(), status, categoryId, priority, createdFrom, createdTo, query, page, size);
    }

    @GetMapping("/similar")
    @PreAuthorize("hasRole('CITIZEN')")
    public List<SimilarIssueResponse> findSimilarIssues(@AuthenticationPrincipal Jwt jwt,
            @RequestParam Long categoryId, @RequestParam String query) {
        return service.findSimilarIssues(jwt.getSubject(), categoryId, query);
    }

    @GetMapping("/{issueId}")
    public IssueResponse getMyIssue(@AuthenticationPrincipal Jwt jwt, @PathVariable Long issueId) {
        return service.getMyIssue(jwt.getSubject(), issueId);
    }

    @PostMapping("/{issueId}/comments")
    @PreAuthorize("hasRole('CITIZEN')")
    @ResponseStatus(HttpStatus.CREATED)
    public IssueStatusHistoryResponse addCitizenComment(@AuthenticationPrincipal Jwt jwt, @PathVariable Long issueId,
            @Valid @RequestBody IssueCommentRequest request) {
        return service.addCitizenComment(jwt.getSubject(), issueId, request);
    }

    @GetMapping("/{issueId}/history")
    public List<IssueStatusHistoryResponse> getMyIssueHistory(@AuthenticationPrincipal Jwt jwt,
                                                               @PathVariable Long issueId) {
        return service.getMyIssueStatusHistory(jwt.getSubject(), issueId);
    }

    @GetMapping("/{issueId}/history/page")
    public IssueStatusHistoryPageResponse getMyIssueHistoryPage(@AuthenticationPrincipal Jwt jwt,
            @PathVariable Long issueId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) IssueStatus newStatus) {
        return service.getMyIssueStatusHistoryPage(jwt.getSubject(), issueId, page, size, newStatus);
    }

    @PatchMapping("/{issueId}/status")
    @PreAuthorize("hasAnyRole('EMPLOYEE','DEPARTMENT_ADMIN','SYSTEM_ADMIN')")
    public IssueResponse updateStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable Long issueId,
                                      @Valid @RequestBody UpdateIssueStatusRequest request) {
        return service.transitionStatus(jwt.getSubject(), issueId, request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssueResponse createIssue(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateIssueRequest request) {
        return service.createIssue(jwt.getSubject(), request);
    }
}
