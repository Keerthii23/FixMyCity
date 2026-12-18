package com.fixmycity.issue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
public interface IssueStatusHistoryRepository extends JpaRepository<IssueStatusHistory,Long> {
    long countByIssueId(Long issueId);
    java.util.List<IssueStatusHistory> findAllByIssue_IdOrderByChangedAtAscIdAsc(Long issueId);
    Page<IssueStatusHistory> findAllByIssue_Id(Long issueId, Pageable pageable);
    Page<IssueStatusHistory> findAllByIssue_IdAndNewStatus(Long issueId, IssueStatus newStatus, Pageable pageable);
}
