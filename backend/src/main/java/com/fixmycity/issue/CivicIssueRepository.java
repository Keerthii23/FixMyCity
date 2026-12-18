package com.fixmycity.issue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface CivicIssueRepository extends JpaRepository<CivicIssue, Long>, JpaSpecificationExecutor<CivicIssue> {
    List<CivicIssue> findAllByReporterIdOrderByCreatedAtDesc(Long reporterId);
    Optional<CivicIssue> findByIdAndReporterId(Long issueId, Long reporterId);

    long countByStatus(IssueStatus status);
}
