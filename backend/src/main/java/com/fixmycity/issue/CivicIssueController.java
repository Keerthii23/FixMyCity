package com.fixmycity.issue;

import com.fixmycity.issue.dto.CreateIssueRequest;
import com.fixmycity.issue.dto.IssueResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/issues")
public class CivicIssueController {

    private final CivicIssueService civicIssueService;

    public CivicIssueController(CivicIssueService civicIssueService) {
        this.civicIssueService = civicIssueService;
    }

    @GetMapping("/mine")
    public List<IssueResponse> getMyIssues(@AuthenticationPrincipal Jwt jwt) {
        return civicIssueService.getMyIssues(jwt.getSubject());
    }

    @GetMapping("/{issueId}")
    public IssueResponse getMyIssue(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long issueId
    ) {
        return civicIssueService.getMyIssue(jwt.getSubject(), issueId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssueResponse createIssue(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateIssueRequest request
    ) {
        return civicIssueService.createIssue(jwt.getSubject(), request);
    }
}
