package com.fixmycity.issue;

import com.fixmycity.issue.dto.IssuePageResponse;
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
    @GetMapping("/mine")
    public IssuePageResponse getAssignedIssues(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return civicIssueService.getAssignedIssues(jwt.getSubject(), page, size);
    }
}
