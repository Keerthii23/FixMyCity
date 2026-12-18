CREATE TABLE issue_status_history (
 id BIGINT NOT NULL AUTO_INCREMENT,
 issue_id BIGINT NOT NULL,
 changed_by BIGINT NOT NULL,
 previous_status VARCHAR(24) NOT NULL,
 new_status VARCHAR(24) NOT NULL,
 comment VARCHAR(500),
 changed_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT pk_issue_status_history PRIMARY KEY (id),
 CONSTRAINT fk_issue_status_history_issue FOREIGN KEY (issue_id) REFERENCES civic_issues(id),
 CONSTRAINT fk_issue_status_history_actor FOREIGN KEY (changed_by) REFERENCES app_users(id),
 CONSTRAINT chk_issue_status_history_previous CHECK (previous_status IN ('OPEN','IN_REVIEW','ASSIGNED','IN_PROGRESS','RESOLVED','REJECTED')),
 CONSTRAINT chk_issue_status_history_new CHECK (new_status IN ('OPEN','IN_REVIEW','ASSIGNED','IN_PROGRESS','RESOLVED','REJECTED'))
);
CREATE INDEX idx_issue_status_history_issue_changed ON issue_status_history(issue_id,changed_at);
