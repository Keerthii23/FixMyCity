package com.fixmycity.issue;
import org.springframework.data.jpa.repository.JpaRepository;
public interface IssueStatusHistoryRepository extends JpaRepository<IssueStatusHistory,Long>{long countByIssueId(Long issueId);}
