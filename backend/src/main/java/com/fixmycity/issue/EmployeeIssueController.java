package com.fixmycity.issue;

import com.fixmycity.issue.dto.IssuePageResponse;
import com.fixmycity.issue.dto.IssueStatusHistoryResponse;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/employee/issues")
@PreAuthorize("hasRole('EMPLOYEE')")
public class EmployeeIssueController {
    private final CivicIssueService civicIssueService;
    public EmployeeIssueController(CivicIssueService civicIssueService) {
        this.civicIssueService = civicIssueService;
    }
    @GetMapping("/{issueId}/history")
    public List<IssueStatusHistoryResponse> getAssignedIssueHistory(@AuthenticationPrincipal Jwt jwt,
            @PathVariable Long issueId) {
        return civicIssueService.getAssignedIssueStatusHistory(jwt.getSubject(), issueId);
    }

    @GetMapping("/mine")
    public IssuePageResponse getAssignedIssues(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) IssueStatus status,
            @RequestParam(required = false) IssuePriority priority,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "false") boolean priorityFirst,
            @RequestParam(defaultValue = "false") boolean oldestFirst) {
        return civicIssueService.getAssignedIssues(jwt.getSubject(), page, size, status, priority, categoryId, query, priorityFirst, oldestFirst);
    }
}
