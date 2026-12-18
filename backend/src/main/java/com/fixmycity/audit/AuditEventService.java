package com.fixmycity.audit;

import com.fixmycity.issue.CivicIssue;
import com.fixmycity.issue.IssueStatus;
import com.fixmycity.user.UserAccount;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuditEventService {
    private final AuditEventRepository repository;

    public AuditEventService(AuditEventRepository repository) {
        this.repository = repository;
    }

    public void recordIssueCreated(CivicIssue issue) {
        repository.save(new AuditEvent(issue.getReporter(), AuditAction.ISSUE_CREATED, "CIVIC_ISSUE",
                issue.getId(), "Citizen submitted a civic issue report.", MDC.get("requestId")));
    }

    public void recordIssueStatusChanged(CivicIssue issue, IssueStatus previous, IssueStatus next,
                                         UserAccount actor) {
        repository.save(new AuditEvent(actor, AuditAction.ISSUE_STATUS_CHANGED, "CIVIC_ISSUE",
                issue.getId(), "Issue status changed from " + previous + " to " + next + ".",
                MDC.get("requestId")));
    }
}
