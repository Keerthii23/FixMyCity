CREATE TABLE issue_feedback (
    id BIGINT NOT NULL AUTO_INCREMENT,
    issue_id BIGINT NOT NULL,
    citizen_id BIGINT NOT NULL,
    rating INT NOT NULL,
    comment VARCHAR(1000),
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_issue_feedback PRIMARY KEY (id),
    CONSTRAINT uq_issue_feedback_issue UNIQUE (issue_id),
    CONSTRAINT fk_issue_feedback_issue FOREIGN KEY (issue_id) REFERENCES civic_issues (id),
    CONSTRAINT fk_issue_feedback_citizen FOREIGN KEY (citizen_id) REFERENCES app_users (id),
    CONSTRAINT chk_issue_feedback_rating CHECK (rating BETWEEN 1 AND 5)
);
CREATE INDEX idx_issue_feedback_citizen_created ON issue_feedback (citizen_id, created_at);
