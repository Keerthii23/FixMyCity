package com.fixmycity.issue;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CivicIssueRepository extends JpaRepository<CivicIssue, Long> {

    List<CivicIssue> findAllByReporterIdOrderByCreatedAtDesc(Long reporterId);

    Optional<CivicIssue> findByIdAndReporterId(Long issueId, Long reporterId);
}
