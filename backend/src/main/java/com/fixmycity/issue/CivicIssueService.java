package com.fixmycity.issue;

import com.fixmycity.audit.AuditEventService;
import com.fixmycity.category.IssueCategory;
import com.fixmycity.department.DepartmentAssignmentException;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.issue.dto.CreateIssueRequest;
import com.fixmycity.issue.dto.IssueLocationRequest;
import com.fixmycity.issue.dto.IssueLocationResponse;
import com.fixmycity.issue.dto.IssuePageResponse;
import com.fixmycity.issue.dto.IssueResponse;
import com.fixmycity.issue.dto.IssueStatusHistoryResponse;
import com.fixmycity.issue.dto.IssueStatusHistoryPageResponse;
import com.fixmycity.issue.dto.IssueCommentRequest;
import com.fixmycity.issue.dto.SimilarIssueResponse;
import com.fixmycity.issue.dto.UpdateIssueStatusRequest;
import com.fixmycity.notification.NotificationService;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class CivicIssueService {
    private final CivicIssueRepository civicIssueRepository;
    private final IssueCategoryRepository issueCategoryRepository;
    private final UserAccountRepository userAccountRepository;
    private final IssueStatusHistoryRepository historyRepository;
    private final IssueLocationRepository locationRepository;
    private final NotificationService notificationService;
    private final AuditEventService auditEventService;

    public CivicIssueService(CivicIssueRepository civicIssueRepository,
                             IssueCategoryRepository issueCategoryRepository,
                             UserAccountRepository userAccountRepository,
                             IssueStatusHistoryRepository historyRepository,
                             IssueLocationRepository locationRepository,
                             NotificationService notificationService,
                             AuditEventService auditEventService) {
        this.civicIssueRepository = civicIssueRepository;
        this.issueCategoryRepository = issueCategoryRepository;
        this.userAccountRepository = userAccountRepository;
        this.historyRepository = historyRepository;
        this.locationRepository = locationRepository;
        this.notificationService = notificationService;
        this.auditEventService = auditEventService;
    }

    public IssueResponse createIssue(String email, CreateIssueRequest request) {
        UserAccount reporter = findEnabledUser(email);
        IssueCategory category = issueCategoryRepository.findById(request.categoryId())
                .filter(IssueCategory::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("The selected issue category was not found."));
        CivicIssue issue = civicIssueRepository.saveAndFlush(new CivicIssue(
                request.title().trim(), request.description().trim(), category, reporter));
        saveLocationIfProvided(issue, request.location());
        auditEventService.recordIssueCreated(issue);
        return toResponse(issue);
    }

    @Transactional(readOnly = true)
    public List<IssueResponse> getMyIssues(String email) {
        UserAccount reporter = findEnabledUser(email);
        return civicIssueRepository.findAllByReporterIdOrderByCreatedAtDesc(reporter.getId())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public IssueResponse getMyIssue(String email, Long id) {
        UserAccount reporter = findEnabledUser(email);
        CivicIssue issue = civicIssueRepository.findByIdAndReporterId(id, reporter.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        return toResponse(issue);
    }

    public IssueStatusHistoryResponse addCitizenComment(String email, Long issueId, IssueCommentRequest request) {
        UserAccount reporter = findEnabledUser(email);
        if (reporter.getRole() != UserRole.CITIZEN) {
            throw new AccessDeniedException("Only citizens can add follow-up comments to their reports.");
        }
        CivicIssue issue = civicIssueRepository.findByIdAndReporterId(issueId, reporter.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        if (issue.getStatus() == IssueStatus.RESOLVED || issue.getStatus() == IssueStatus.REJECTED) {
            throw new IllegalArgumentException("Follow-up comments are available only while an issue is active.");
        }
        IssueStatus currentStatus = issue.getStatus();
        IssueStatusHistory entry = historyRepository.saveAndFlush(new IssueStatusHistory(
                issue, reporter, currentStatus, currentStatus, request.comment().trim()));
        auditEventService.recordCitizenCommentAdded(issue, reporter);
        return new IssueStatusHistoryResponse(entry.getId(), entry.getPreviousStatus(), entry.getNewStatus(),
                entry.getComment(), entry.getChangedBy().getFullName(), entry.getChangedAt());
    }

    @Transactional(readOnly = true)
    public List<IssueStatusHistoryResponse> getMyIssueStatusHistory(String email, Long issueId) {
        UserAccount reporter = findEnabledUser(email);
        CivicIssue issue = civicIssueRepository.findByIdAndReporterId(issueId, reporter.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        return historyRepository.findAllByIssue_IdOrderByChangedAtAscIdAsc(issue.getId()).stream()
                .map(history -> new IssueStatusHistoryResponse(history.getId(), history.getPreviousStatus(),
                        history.getNewStatus(), history.getComment(), history.getChangedBy().getFullName(),
                        history.getChangedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public IssueStatusHistoryPageResponse getMyIssueStatusHistoryPage(String email, Long issueId, int page, int size, IssueStatus newStatus) {
        if (page < 0) throw new IllegalArgumentException("Page index cannot be negative.");
        if (size < 1 || size > 100) throw new IllegalArgumentException("Page size must be between 1 and 100.");
        UserAccount reporter = findEnabledUser(email);
        CivicIssue issue = civicIssueRepository.findByIdAndReporterId(issueId, reporter.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.asc("changedAt"), Sort.Order.asc("id")));
        Page<IssueStatusHistory> result = newStatus == null
                ? historyRepository.findAllByIssue_Id(issue.getId(), pageable)
                : historyRepository.findAllByIssue_IdAndNewStatus(issue.getId(), newStatus, pageable);
        List<IssueStatusHistoryResponse> items = result.getContent().stream()
                .map(history -> new IssueStatusHistoryResponse(history.getId(), history.getPreviousStatus(),
                        history.getNewStatus(), history.getComment(), history.getChangedBy().getFullName(),
                        history.getChangedAt()))
                .toList();
        return new IssueStatusHistoryPageResponse(items, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages(), result.isFirst(), result.isLast());
    }

    @Transactional(readOnly = true)
    public List<IssueStatusHistoryResponse> getAssignedIssueStatusHistory(String email, Long issueId) {
        UserAccount employee = findEnabledUser(email);
        if (employee.getRole() != UserRole.EMPLOYEE) {
            throw new AccessDeniedException("Only employees can view assigned issue history.");
        }
        CivicIssue issue = civicIssueRepository.findById(issueId)
                .filter(value -> value.getAssignedEmployee() != null
                        && value.getAssignedEmployee().getId().equals(employee.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        return historyRepository.findAllByIssue_IdOrderByChangedAtAscIdAsc(issue.getId()).stream()
                .map(history -> new IssueStatusHistoryResponse(history.getId(), history.getPreviousStatus(),
                        history.getNewStatus(), history.getComment(), history.getChangedBy().getFullName(),
                        history.getChangedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public IssuePageResponse searchMyIssues(String email, IssueStatus status, Long categoryId, IssuePriority priority,
                                            Instant createdFrom, Instant createdTo, String query, int page, int size) {
        if (page < 0) throw new IllegalArgumentException("Page index cannot be negative.");
        if (size < 1 || size > 50) throw new IllegalArgumentException("Page size must be between 1 and 50.");
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new IllegalArgumentException("createdFrom must be earlier than or equal to createdTo.");
        }
        String normalizedQuery = normalizeCitizenSearchQuery(query);
        UserAccount reporter = findEnabledUser(email);
        Specification<CivicIssue> specification = (root, criteriaQuery, criteriaBuilder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("reporter").get("id"), reporter.getId()));
            if (status != null) predicates.add(criteriaBuilder.equal(root.get("status"), status));
            if (categoryId != null) predicates.add(criteriaBuilder.equal(root.get("category").get("id"), categoryId));
            if (priority != null) predicates.add(criteriaBuilder.equal(root.get("priority"), priority));
            if (createdFrom != null) predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), createdFrom));
            if (createdTo != null) predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("createdAt"), createdTo));
            if (normalizedQuery != null) {
                String pattern = "%" + normalizedQuery + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern)));
            }
            return criteriaBuilder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        Page<CivicIssue> result = civicIssueRepository.findAll(specification,
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));
        return new IssuePageResponse(result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(),
                result.isFirst(), result.isLast());
    }

    private String normalizeCitizenSearchQuery(String query) {
        if (query == null || query.isBlank()) return null;
        String normalized = query.trim().replace("%", "").replace("_", "").toLowerCase(Locale.ROOT);
        if (normalized.length() < 3 || normalized.length() > 120) {
            throw new IllegalArgumentException("Search text must contain between 3 and 120 characters.");
        }
        return normalized;
    }

    @Transactional(readOnly = true)
    public List<SimilarIssueResponse> findSimilarIssues(String email, Long categoryId, String query) {
        findEnabledUser(email);
        if (categoryId == null || categoryId < 1) throw new IllegalArgumentException("A valid categoryId is required.");
        String normalized = query == null ? "" : query.trim().replace("%", "").replace("_", "");
        if (normalized.length() < 3 || normalized.length() > 120) {
            throw new IllegalArgumentException("Search text must contain between 3 and 120 characters.");
        }
        Page<CivicIssue> matches = civicIssueRepository.findSimilarIssues(categoryId,
                "%" + normalized.toLowerCase(Locale.ROOT) + "%", PageRequest.of(0, 5,
                        Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));
        return matches.getContent().stream()
                .map(issue -> new SimilarIssueResponse(issue.getId(), issue.getTitle(), issue.getStatus(), issue.getCreatedAt()))
                .toList();
    }

    public IssueResponse transitionStatus(String email, Long issueId, UpdateIssueStatusRequest request) {
        UserAccount actor = findEnabledUser(email);
        if (actor.getRole() == UserRole.CITIZEN) {
            throw new AccessDeniedException("Only authorized staff can update issue status.");
        }
        CivicIssue issue = civicIssueRepository.findById(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        if (actor.getRole() == UserRole.EMPLOYEE
                && (issue.getAssignedEmployee() == null
                || !issue.getAssignedEmployee().getId().equals(actor.getId()))) {
            throw new AccessDeniedException("Employees can update only issues assigned to their own account.");
        }
        if (actor.getRole() == UserRole.DEPARTMENT_ADMIN
                && (actor.getDepartment() == null || issue.getAssignedDepartment() == null
                || !issue.getAssignedDepartment().getId().equals(actor.getDepartment().getId()))) {
            throw new AccessDeniedException("Department administrators can update only issues assigned to their department.");
        }
        IssueStatus previous = issue.getStatus();
        if (!isAllowedTransition(previous, request.status())) {
            throw new InvalidStatusTransitionException(previous, request.status());
        }
        issue.changeStatus(request.status());
        CivicIssue saved = civicIssueRepository.saveAndFlush(issue);
        historyRepository.saveAndFlush(new IssueStatusHistory(saved, actor, previous, request.status(), request.comment()));
        notificationService.createIssueStatusChanged(saved, previous, request.status());
        auditEventService.recordIssueStatusChanged(saved, previous, request.status(), actor);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public IssuePageResponse getAssignedIssues(String email, int page, int size, IssueStatus status, IssuePriority priority, Long categoryId, String query, boolean priorityFirst, boolean oldestFirst) {
        if (page < 0) throw new IllegalArgumentException("Page index cannot be negative.");
        if (size < 1 || size > 50) throw new IllegalArgumentException("Page size must be between 1 and 50.");
        String normalizedQuery = normalizeQueueQuery(query);
        UserAccount employee = findEnabledUser(email);
        if (employee.getRole() != UserRole.EMPLOYEE) {
            throw new AccessDeniedException("Only employees can view their assigned issue queue.");
        }
        Specification<CivicIssue> specification = (root, criteriaQuery, criteriaBuilder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("assignedEmployee").get("id"), employee.getId()));
            if (status != null) predicates.add(criteriaBuilder.equal(root.get("status"), status));
            if (priority != null) predicates.add(criteriaBuilder.equal(root.get("priority"), priority));
            if (categoryId != null) predicates.add(criteriaBuilder.equal(root.get("category").get("id"), categoryId));
            if (normalizedQuery != null) {
                String pattern = "%" + normalizedQuery + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern)));
            }
            return criteriaBuilder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        Sort queueSort = priorityFirst
                ? Sort.by(Sort.Order.desc("priorityRank"),
                        oldestFirst ? Sort.Order.asc("createdAt") : Sort.Order.desc("createdAt"),
                        oldestFirst ? Sort.Order.asc("id") : Sort.Order.desc("id"))
                : Sort.by(oldestFirst ? Sort.Order.asc("createdAt") : Sort.Order.desc("createdAt"),
                        oldestFirst ? Sort.Order.asc("id") : Sort.Order.desc("id"));
        Page<CivicIssue> result = civicIssueRepository.findAll(specification, PageRequest.of(page, size, queueSort));
        return new IssuePageResponse(result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(),
                result.isFirst(), result.isLast());
    }

    @Transactional(readOnly = true)
    public IssuePageResponse getDepartmentIssues(String email, int page, int size, IssueStatus status, IssuePriority priority, Long categoryId, String query, boolean priorityFirst, boolean oldestFirst) {
        if (page < 0) throw new IllegalArgumentException("Page index cannot be negative.");
        if (size < 1 || size > 50) throw new IllegalArgumentException("Page size must be between 1 and 50.");
        String normalizedQuery = normalizeQueueQuery(query);
        UserAccount administrator = findEnabledUser(email);
        if (administrator.getRole() != UserRole.DEPARTMENT_ADMIN) {
            throw new AccessDeniedException("Only department administrators can view the department issue queue.");
        }
        if (administrator.getDepartment() == null) {
            return new IssuePageResponse(List.of(), page, size, 0, 0, page == 0, true);
        }
        Specification<CivicIssue> specification = (root, criteriaQuery, criteriaBuilder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("assignedDepartment").get("id"), administrator.getDepartment().getId()));
            if (status != null) predicates.add(criteriaBuilder.equal(root.get("status"), status));
            if (priority != null) predicates.add(criteriaBuilder.equal(root.get("priority"), priority));
            if (categoryId != null) predicates.add(criteriaBuilder.equal(root.get("category").get("id"), categoryId));
            if (normalizedQuery != null) {
                String pattern = "%" + normalizedQuery + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern)));
            }
            return criteriaBuilder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        Sort queueSort = priorityFirst
                ? Sort.by(Sort.Order.desc("priority"),
                        oldestFirst ? Sort.Order.asc("createdAt") : Sort.Order.desc("createdAt"),
                        oldestFirst ? Sort.Order.asc("id") : Sort.Order.desc("id"))
                : Sort.by(oldestFirst ? Sort.Order.asc("createdAt") : Sort.Order.desc("createdAt"),
                        oldestFirst ? Sort.Order.asc("id") : Sort.Order.desc("id"));
        Page<CivicIssue> result = civicIssueRepository.findAll(specification, PageRequest.of(page, size, queueSort));
        return new IssuePageResponse(result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(),
                result.isFirst(), result.isLast());
    }

    public IssueResponse assignIssue(Long issueId, Long employeeId, String actorEmail) {
        UserAccount actor = findEnabledUser(actorEmail);
        if (actor.getRole() != UserRole.SYSTEM_ADMIN) {
            throw new AccessDeniedException("Only system administrators can assign civic issues.");
        }
        CivicIssue issue = civicIssueRepository.findById(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        if (issue.getStatus() != IssueStatus.IN_REVIEW) {
            throw new InvalidStatusTransitionException(issue.getStatus(), IssueStatus.ASSIGNED);
        }
        UserAccount employee = userAccountRepository.findById(employeeId)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The requested employee was not found."));
        if (employee.getRole() != UserRole.EMPLOYEE) {
            throw new DepartmentAssignmentException("Only employee accounts can receive issue assignments.");
        }
        if (employee.getDepartment() == null) {
            throw new DepartmentAssignmentException("The employee must belong to a department before receiving assignments.");
        }
        IssueStatus previous = issue.getStatus();
        issue.assignTo(employee);
        CivicIssue saved = civicIssueRepository.saveAndFlush(issue);
        String comment = "Assigned to " + employee.getFullName() + " in " + employee.getDepartment().getCode() + ".";
        historyRepository.saveAndFlush(new IssueStatusHistory(saved, actor, previous, IssueStatus.ASSIGNED, comment));
        notificationService.createIssueStatusChanged(saved, previous, IssueStatus.ASSIGNED);
        auditEventService.recordIssueAssigned(saved, employee, actor);
        return toResponse(saved);
    }

    private void saveLocationIfProvided(CivicIssue issue, IssueLocationRequest request) {
        if (request == null) return;
        locationRepository.saveAndFlush(new IssueLocation(issue, request.latitude(), request.longitude(),
                request.address(), request.landmark()));
    }

    private boolean isAllowedTransition(IssueStatus current, IssueStatus next) {
        return switch (current) {
            case OPEN -> next == IssueStatus.IN_REVIEW || next == IssueStatus.REJECTED;
            case IN_REVIEW -> next == IssueStatus.ASSIGNED || next == IssueStatus.REJECTED;
            case ASSIGNED -> next == IssueStatus.IN_PROGRESS || next == IssueStatus.REJECTED;
            case IN_PROGRESS -> next == IssueStatus.RESOLVED || next == IssueStatus.REJECTED;
            case RESOLVED, REJECTED -> false;
        };
    }

    private String normalizeQueueQuery(String query) {
        if (query == null || query.isBlank()) return null;
        String normalized = query.trim().replace("%", "").replace("_", "");
        if (normalized.length() < 3 || normalized.length() > 120) {
            throw new IllegalArgumentException("Queue search text must contain between 3 and 120 characters.");
        }
        return normalized.toLowerCase(Locale.ROOT);
    }

    private UserAccount findEnabledUser(String email) {
        return userAccountRepository.findByEmailIgnoreCase(email).filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
    }

    private IssueResponse toResponse(CivicIssue issue) {
        IssueLocationResponse location = locationRepository.findByIssueId(issue.getId())
                .map(value -> new IssueLocationResponse(value.getLatitude(), value.getLongitude(),
                        value.getAddress(), value.getLandmark()))
                .orElse(null);
        Instant evaluatedAt = Instant.now();
        return new IssueResponse(issue.getId(), issue.getTitle(), issue.getDescription(),
                issue.getCategory().getId(), issue.getCategory().getName(), issue.getReporter().getId(),
                issue.getAssignedEmployee() == null ? null : issue.getAssignedEmployee().getId(),
                issue.getAssignedEmployee() == null ? null : issue.getAssignedEmployee().getFullName(),
                issue.getAssignedDepartment() == null ? null : issue.getAssignedDepartment().getId(),
                issue.getAssignedDepartment() == null ? null : issue.getAssignedDepartment().getName(),
                issue.getStatus(), issue.getPriority(), issue.getCreatedAt(), issue.getUpdatedAt(), location,
                IssueSlaPolicy.dueAt(issue.getPriority(), issue.getCreatedAt()),
                IssueSlaPolicy.isBreached(issue.getPriority(), issue.getCreatedAt(), issue.getStatus(), evaluatedAt));
    }
}
