CREATE TABLE issue_attachments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    issue_id BIGINT NOT NULL,
    uploaded_by_id BIGINT NOT NULL,
    storage_key VARCHAR(80) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_issue_attachments PRIMARY KEY (id),
    CONSTRAINT uq_issue_attachments_storage_key UNIQUE (storage_key),
    CONSTRAINT fk_issue_attachments_issue FOREIGN KEY (issue_id) REFERENCES civic_issues (id),
    CONSTRAINT fk_issue_attachments_uploader FOREIGN KEY (uploaded_by_id) REFERENCES app_users (id),
    CONSTRAINT chk_issue_attachments_size CHECK (file_size > 0 AND file_size <= 5242880)
);

CREATE INDEX idx_issue_attachments_issue_created ON issue_attachments (issue_id, created_at);
