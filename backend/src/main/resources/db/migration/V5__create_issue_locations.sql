CREATE TABLE issue_locations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    issue_id BIGINT NOT NULL,
    latitude DECIMAL(9,6) NOT NULL,
    longitude DECIMAL(9,6) NOT NULL,
    address VARCHAR(255) NOT NULL,
    landmark VARCHAR(120),
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_issue_locations PRIMARY KEY (id),
    CONSTRAINT uq_issue_locations_issue UNIQUE (issue_id),
    CONSTRAINT fk_issue_locations_issue FOREIGN KEY (issue_id) REFERENCES civic_issues (id),
    CONSTRAINT chk_issue_locations_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_issue_locations_longitude CHECK (longitude BETWEEN -180 AND 180)
);
