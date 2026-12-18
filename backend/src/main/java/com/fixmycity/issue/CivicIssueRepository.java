package com.fixmycity.issue;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;
import java.util.Optional;

public interface CivicIssueRepository extends JpaRepository<CivicIssue, Long>, JpaSpecificationExecutor<CivicIssue> {
    List<CivicIssue> findAllByReporterIdOrderByCreatedAtDesc(Long reporterId);
    Optional<CivicIssue> findByIdAndReporterId(Long issueId, Long reporterId);
    Page<CivicIssue> findAllByAssignedEmployee_IdOrderByCreatedAtDesc(Long employeeId, Pageable pageable);
    Page<CivicIssue> findAllByAssignedDepartment_IdOrderByCreatedAtDesc(Long departmentId, Pageable pageable);
    @Query("select issue from CivicIssue issue where issue.category.id = :categoryId and issue.status in (:statuses) and (lower(issue.title) like concat('%', :searchText, '%') or lower(issue.description) like concat('%', :searchText, '%'))")
    Page<CivicIssue> findSimilarIssues(@Param("categoryId") Long categoryId,
            @Param("statuses") List<IssueStatus> statuses, @Param("searchText") String searchText, Pageable pageable);
    long countByStatus(IssueStatus status);
    long countByAssignedDepartment_IdAndStatus(Long departmentId, IssueStatus status);
}
