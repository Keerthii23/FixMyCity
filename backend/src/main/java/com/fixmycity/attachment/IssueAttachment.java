package com.fixmycity.attachment;

import com.fixmycity.issue.CivicIssue;
import com.fixmycity.user.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "issue_attachments", indexes = {
        @Index(name = "idx_issue_attachments_issue_created", columnList = "issue_id, created_at")
})
public class IssueAttachment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issue_id", nullable = false)
    private CivicIssue issue;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by_id", nullable = false)
    private UserAccount uploadedBy;
    @Column(name = "storage_key", nullable = false, unique = true, length = 80)
    private String storageKey;
    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;
    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;
    @Column(name = "file_size", nullable = false)
    private long fileSize;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected IssueAttachment() { }
    public IssueAttachment(CivicIssue issue, UserAccount uploadedBy, String storageKey,
                           String originalFileName, String contentType, long fileSize) {
        this.issue = issue; this.uploadedBy = uploadedBy; this.storageKey = storageKey;
        this.originalFileName = originalFileName; this.contentType = contentType; this.fileSize = fileSize;
    }
    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public Long getId() { return id; }
    public CivicIssue getIssue() { return issue; }
    public UserAccount getUploadedBy() { return uploadedBy; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalFileName() { return originalFileName; }
    public String getContentType() { return contentType; }
    public long getFileSize() { return fileSize; }
    public Instant getCreatedAt() { return createdAt; }
}
