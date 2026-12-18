package com.fixmycity.audit;

import com.fixmycity.department.Department;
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
    public AuditEventService(AuditEventRepository repository) { this.repository = repository; }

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
    public void recordAccountRegistered(UserAccount account) {
        repository.save(new AuditEvent(account, AuditAction.ACCOUNT_REGISTERED, "USER_ACCOUNT",
                account.getId(), "A citizen account was registered.", MDC.get("requestId")));
    }
    public void recordLoginSucceeded(UserAccount account) {
        repository.save(new AuditEvent(account, AuditAction.LOGIN_SUCCEEDED, "USER_ACCOUNT",
                account.getId(), "A user signed in successfully.", MDC.get("requestId")));
    }
    public void recordDepartmentCreated(Department department, UserAccount actor) {
        repository.save(new AuditEvent(actor, AuditAction.DEPARTMENT_CREATED, "DEPARTMENT",
                department.getId(), "A department was created.", MDC.get("requestId")));
    }
    public void recordIssueAssigned(CivicIssue issue, UserAccount employee, UserAccount actor) {
        repository.save(new AuditEvent(actor, AuditAction.ISSUE_ASSIGNED, "CIVIC_ISSUE",
                issue.getId(), "A civic issue was assigned to employee " + employee.getId() + ".",
                MDC.get("requestId")));
    }
    public void recordAttachmentUploaded(CivicIssue issue, Long attachmentId, UserAccount actor) {
        repository.save(new AuditEvent(actor, AuditAction.ISSUE_ATTACHMENT_UPLOADED, "ISSUE_ATTACHMENT",
                attachmentId, "A file was attached to a civic issue.", MDC.get("requestId")));
    }
    public void recordCitizenCommentAdded(CivicIssue issue, UserAccount actor) {
        repository.save(new AuditEvent(actor, AuditAction.CITIZEN_COMMENT_ADDED, "CIVIC_ISSUE",
                issue.getId(), "A citizen added a follow-up comment.", MDC.get("requestId")));
    }
    public void recordPasswordChanged(UserAccount account) {
        repository.save(new AuditEvent(account, AuditAction.PASSWORD_CHANGED, "USER_ACCOUNT",
                account.getId(), "A user changed their password.", MDC.get("requestId")));
    }
    public void recordProfileUpdated(UserAccount account) {
        repository.save(new AuditEvent(account, AuditAction.PROFILE_UPDATED, "USER_ACCOUNT",
                account.getId(), "A user updated their profile.", MDC.get("requestId")));
    }
    public void recordEmployeeAssignedToDepartment(UserAccount employee, Department department, UserAccount actor) {
        repository.save(new AuditEvent(actor, AuditAction.EMPLOYEE_ASSIGNED_TO_DEPARTMENT, "USER_ACCOUNT",
                employee.getId(), "An employee was assigned to department " + department.getCode() + ".",
                MDC.get("requestId")));
    }
}
