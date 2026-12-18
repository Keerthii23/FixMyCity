CREATE TABLE civic_issues (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(120) NOT NULL,
    description VARCHAR(5000) NOT NULL,
    category_id BIGINT NOT NULL,
    reporter_id BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL,
    priority VARCHAR(16) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_civic_issues PRIMARY KEY (id),
    CONSTRAINT fk_civic_issues_category FOREIGN KEY (category_id) REFERENCES issue_categories (id),
    CONSTRAINT fk_civic_issues_reporter FOREIGN KEY (reporter_id) REFERENCES app_users (id),
    CONSTRAINT chk_civic_issues_status CHECK (status IN ('OPEN', 'IN_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED')),
    CONSTRAINT chk_civic_issues_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT'))
);

CREATE INDEX idx_civic_issues_reporter_created ON civic_issues (reporter_id, created_at);
CREATE INDEX idx_civic_issues_category_status ON civic_issues (category_id, status);
