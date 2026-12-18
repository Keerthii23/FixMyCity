CREATE TABLE issue_categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(80) NOT NULL,
    slug VARCHAR(90) NOT NULL,
    description VARCHAR(300) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_issue_categories PRIMARY KEY (id),
    CONSTRAINT uq_issue_categories_name UNIQUE (name),
    CONSTRAINT uq_issue_categories_slug UNIQUE (slug),
    CONSTRAINT chk_issue_categories_sort_order CHECK (sort_order >= 0)
);

INSERT INTO issue_categories (name, slug, description, active, sort_order, created_at, updated_at) VALUES
('Roads and Potholes', 'roads-potholes', 'Damaged roads, potholes, and unsafe road surfaces.', TRUE, 10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Street Lighting', 'street-lighting', 'Street lights that are broken, missing, or not working.', TRUE, 20, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Water Supply', 'water-supply', 'Water interruptions, leaks, and public water supply concerns.', TRUE, 30, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Drainage and Sewage', 'drainage-sewage', 'Blocked drains, overflowing sewage, and drainage damage.', TRUE, 40, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Waste Management', 'waste-management', 'Uncollected waste, overflowing bins, and illegal dumping.', TRUE, 50, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Parks and Public Spaces', 'parks-public-spaces', 'Maintenance issues in parks, playgrounds, and public spaces.', TRUE, 60, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Traffic and Signage', 'traffic-signage', 'Damaged signs, traffic signals, and road safety concerns.', TRUE, 70, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Public Infrastructure', 'public-infrastructure', 'Damage to footpaths, public buildings, and civic facilities.', TRUE, 80, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
