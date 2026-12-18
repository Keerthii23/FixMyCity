CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recipient_id BIGINT NOT NULL,
    issue_id BIGINT,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(120) NOT NULL,
    message VARCHAR(500) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    read_at TIMESTAMP(6),
    CONSTRAINT pk_notifications PRIMARY KEY (id),
    CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_id) REFERENCES app_users (id),
    CONSTRAINT fk_notifications_issue FOREIGN KEY (issue_id) REFERENCES civic_issues (id),
    CONSTRAINT chk_notifications_type CHECK (type IN ('ISSUE_STATUS_CHANGED', 'ISSUE_SUBMITTED', 'GENERAL'))
);
CREATE INDEX idx_notifications_recipient_created ON notifications (recipient_id, created_at);
CREATE INDEX idx_notifications_recipient_unread ON notifications (recipient_id, read_at);
