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
    @Query("select issue from CivicIssue issue where issue.category.id = :categoryId and issue.status not in (com.fixmycity.issue.IssueStatus.RESOLVED, com.fixmycity.issue.IssueStatus.REJECTED) and (lower(issue.title) like :pattern or lower(issue.description) like :pattern)")
    Page<CivicIssue> findSimilarIssues(@Param("categoryId") Long categoryId,
            @Param("pattern") String pattern, Pageable pageable);
    @Query("select category.name, count(issue.id) from CivicIssue issue join issue.category category group by category.name order by count(issue.id) desc, category.name asc")
    List<Object[]> countIssuesByCategory();
    @Query("select category.name, count(issue.id) from CivicIssue issue join issue.category category where issue.assignedDepartment.id = :departmentId group by category.name order by count(issue.id) desc, category.name asc")
    List<Object[]> countIssuesByCategoryForDepartment(@Param("departmentId") Long departmentId);
    long countByStatus(IssueStatus status);
    long countByAssignedDepartment_IdAndStatus(Long departmentId, IssueStatus status);
}
