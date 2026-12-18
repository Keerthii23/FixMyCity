package com.fixmycity.issue;

import com.fixmycity.issue.dto.IssuePageResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/department/issues")
@PreAuthorize("hasRole('DEPARTMENT_ADMIN')")
public class DepartmentIssueController {
    private final CivicIssueService civicIssueService;
    public DepartmentIssueController(CivicIssueService civicIssueService) {
        this.civicIssueService = civicIssueService;
    }
    @GetMapping("/mine")
    public IssuePageResponse getDepartmentIssues(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) IssueStatus status,
            @RequestParam(required = false) IssuePriority priority,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "false") boolean priorityFirst,
            @RequestParam(defaultValue = "false") boolean oldestFirst) {
        return civicIssueService.getDepartmentIssues(jwt.getSubject(), page, size, status, priority, categoryId, query, priorityFirst, oldestFirst);
    }
}
