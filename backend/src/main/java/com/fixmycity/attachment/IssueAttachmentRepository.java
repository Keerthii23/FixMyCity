package com.fixmycity.attachment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IssueAttachmentRepository extends JpaRepository<IssueAttachment, Long> {
    List<IssueAttachment> findAllByIssue_IdOrderByCreatedAtAsc(Long issueId);
    Optional<IssueAttachment> findByIdAndIssue_Id(Long attachmentId, Long issueId);
}
