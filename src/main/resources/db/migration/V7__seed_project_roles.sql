INSERT INTO roles (organization_id, role_code, scope, display_name, description, system_defined)
VALUES
    (NULL, 'PROJECT_ADMIN',     'PROJECT', 'Project Admin',        'Full administrative control over the project, members, and settings.', TRUE),
    (NULL, 'PROJECT_MANAGER',   'PROJECT', 'Project Manager',      'Plans and tracks project scope, schedules, and deliverables.', TRUE),
    (NULL, 'SCRUM_MASTER',      'PROJECT', 'Scrum Master',         'Facilitates sprints, ceremonies, and agile workflow impediments.', TRUE),
    (NULL, 'PRODUCT_OWNER',     'PROJECT', 'Product Owner',        'Owns product backlog prioritization and acceptance criteria.', TRUE),
    (NULL, 'BUSINESS_ANALYST',  'PROJECT', 'Business Analyst',     'Captures requirements, specifications, and workflow rules.', TRUE),
    (NULL, 'TECHNICAL_LEAD',    'PROJECT', 'Technical Lead',       'Guides technical architecture, code standards, and implementation.', TRUE),
    (NULL, 'DEVELOPER',         'PROJECT', 'Developer',            'Builds, updates, and resolves development tickets.', TRUE),
    (NULL, 'QA_ENGINEER',       'PROJECT', 'QA Engineer / Tester', 'Tests features, logs defects, and verifies ticket quality.', TRUE),
    (NULL, 'DEVOPS_ENGINEER',   'PROJECT', 'DevOps Engineer',      'Manages CI/CD pipelines, environments, and infrastructure tasks.', TRUE),
    (NULL, 'RELEASE_MANAGER',   'PROJECT', 'Release Manager',      'Coordinates release readiness, versioning, and deployments.', TRUE),
    (NULL, 'UI_UX_DESIGNER',    'PROJECT', 'UI/UX Designer',       'Creates interface designs, prototypes, and usability specs.', TRUE),
    (NULL, 'TECHNICAL_REVIEWER','PROJECT', 'Technical Reviewer',   'Reviews technical designs, pull requests, and solution quality.', TRUE),
    (NULL, 'VIEWER',            'PROJECT', 'Viewer',               'Read-only access to view project items and progress.', TRUE)
ON CONFLICT DO NOTHING;