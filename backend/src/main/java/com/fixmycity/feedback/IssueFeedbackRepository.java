package com.fixmycity.feedback;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface IssueFeedbackRepository extends JpaRepository<IssueFeedback, Long> {
    boolean existsByIssueId(Long issueId);
    java.util.Optional<IssueFeedback> findByIssueId(Long issueId);
    java.util.Optional<IssueFeedback> findByIssueIdAndCitizenId(Long issueId, Long citizenId);

    @Query("select count(feedback), avg(feedback.rating) from IssueFeedback feedback")
    List<Object[]> summarizeAllFeedback();

    @Query("select feedback.rating, count(feedback) from IssueFeedback feedback group by feedback.rating")
    List<Object[]> countAllFeedbackByRating();

    @Query("select count(feedback), avg(feedback.rating) from IssueFeedback feedback where feedback.issue.assignedDepartment.id = :departmentId")
    List<Object[]> summarizeFeedbackForDepartment(@Param("departmentId") Long departmentId);

    @Query("select feedback.rating, count(feedback) from IssueFeedback feedback where feedback.issue.assignedDepartment.id = :departmentId group by feedback.rating")
    List<Object[]> countFeedbackByRatingForDepartment(@Param("departmentId") Long departmentId);
}
