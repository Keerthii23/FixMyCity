package com.fixmycity.issue;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface IssueLocationRepository extends JpaRepository<IssueLocation, Long> {
    Optional<IssueLocation> findByIssueId(Long issueId);
}
