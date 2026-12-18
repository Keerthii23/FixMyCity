ALTER TABLE issue_feedback ADD COLUMN updated_at TIMESTAMP(6) NULL;
UPDATE issue_feedback SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE issue_feedback MODIFY updated_at TIMESTAMP(6) NOT NULL;
CREATE INDEX idx_issue_feedback_updated_at ON issue_feedback (updated_at);
