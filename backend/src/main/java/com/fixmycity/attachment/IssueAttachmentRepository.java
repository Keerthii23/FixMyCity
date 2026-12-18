package com.fixmycity.attachment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

public interface IssueAttachmentRepository extends JpaRepository<IssueAttachment, Long> {
    List<IssueAttachment> findAllByIssue_IdOrderByCreatedAtAsc(Long issueId);
    Page<IssueAttachment> findAllByIssue_Id(Long issueId, Pageable pageable);
    Optional<IssueAttachment> findByIdAndIssue_Id(Long attachmentId, Long issueId);
}
