ALTER TABLE app_users
    ADD COLUMN department_id BIGINT NULL;

ALTER TABLE app_users
    ADD CONSTRAINT fk_app_users_department
        FOREIGN KEY (department_id) REFERENCES departments (id);

CREATE INDEX idx_app_users_department_role ON app_users (department_id, role);
