package com.fixmycity.feedback;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IssueFeedbackRepository extends JpaRepository<IssueFeedback, Long> {
    boolean existsByIssueId(Long issueId);
    java.util.Optional<IssueFeedback> findByIssueId(Long issueId);
}
