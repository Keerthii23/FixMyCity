ALTER TABLE civic_issues ADD COLUMN assigned_employee_id BIGINT NULL;
ALTER TABLE civic_issues ADD COLUMN assigned_department_id BIGINT NULL;

ALTER TABLE civic_issues
    ADD CONSTRAINT fk_civic_issues_assigned_employee
        FOREIGN KEY (assigned_employee_id) REFERENCES app_users (id);
ALTER TABLE civic_issues
    ADD CONSTRAINT fk_civic_issues_assigned_department
        FOREIGN KEY (assigned_department_id) REFERENCES departments (id);
ALTER TABLE civic_issues
    ADD CONSTRAINT chk_civic_issues_assignment_pair
        CHECK ((assigned_employee_id IS NULL AND assigned_department_id IS NULL)
            OR (assigned_employee_id IS NOT NULL AND assigned_department_id IS NOT NULL));

CREATE INDEX idx_civic_issues_assigned_employee_status ON civic_issues (assigned_employee_id, status);
CREATE INDEX idx_civic_issues_assigned_department_status ON civic_issues (assigned_department_id, status);
