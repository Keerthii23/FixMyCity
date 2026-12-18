ALTER TABLE issue_feedback ADD COLUMN updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6);
UPDATE issue_feedback SET updated_at = created_at;
CREATE INDEX idx_issue_feedback_updated_at ON issue_feedback (updated_at);
