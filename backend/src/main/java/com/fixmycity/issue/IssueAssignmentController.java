package com.fixmycity.issue;
import com.fixmycity.issue.dto.IssueResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/admin/issues")
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
public class IssueAssignmentController {
 private final CivicIssueService service;
 public IssueAssignmentController(CivicIssueService service){this.service=service;}
 @PatchMapping("/{issueId}/assignment")
 public IssueResponse assignIssue(@PathVariable Long issueId,@RequestParam Long employeeId,@AuthenticationPrincipal Jwt jwt){
  return service.assignIssue(issueId,employeeId,jwt.getSubject());
 }
}
