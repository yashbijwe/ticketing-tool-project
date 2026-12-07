-- V1: Platform Project Templates, Organizations, Workspace Settings, Departments & Teams

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE project_templates (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    template_code       VARCHAR(50)  NOT NULL UNIQUE,
    name                VARCHAR(100) NOT NULL,
    description         TEXT,
    project_type        VARCHAR(30)  NOT NULL DEFAULT 'SOFTWARE',
    default_workflow    VARCHAR(100),
    is_active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE organizations (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name                VARCHAR(150) NOT NULL,
    slug                VARCHAR(100) NOT NULL UNIQUE,
    primary_domain      VARCHAR(150) UNIQUE,
    industry            VARCHAR(100),
    is_active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by          VARCHAR(150) NOT NULL DEFAULT 'SYSTEM',
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE organization_settings (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id         UUID         NOT NULL UNIQUE,
    default_priority        VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
    max_attachment_mb       INTEGER      NOT NULL DEFAULT 10,
    allow_public_signup     BOOLEAN      NOT NULL DEFAULT FALSE,
    require_two_factor      BOOLEAN      NOT NULL DEFAULT FALSE,
    default_timezone        VARCHAR(60)  NOT NULL DEFAULT 'UTC',
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_org_settings_organization
        FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE
);

CREATE TABLE departments (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id     UUID         NOT NULL,
    name                VARCHAR(100) NOT NULL,
    code                VARCHAR(30),
    description         TEXT,
    head_user_id        UUID,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_departments_organization
        FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT uk_departments_org_name
        UNIQUE (organization_id, name)
);

CREATE INDEX idx_departments_org_id ON departments (organization_id);

CREATE TABLE teams (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id     UUID         NOT NULL,
    department_id       UUID,
    name                VARCHAR(100) NOT NULL,
    description         TEXT,
    lead_user_id        UUID,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_teams_organization
        FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_teams_department
        FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE SET NULL,
    CONSTRAINT uk_teams_org_name
        UNIQUE (organization_id, name)
);

CREATE INDEX idx_teams_org_id ON teams (organization_id);
CREATE INDEX idx_teams_department_id ON teams (department_id);

-- Seed default platform project templates
INSERT INTO project_templates (template_code, name, description, project_type, default_workflow)
VALUES
    ('SCRUM_SOFTWARE', 'Scrum Software Development', 'Iterative sprint-based software delivery with epics, stories, tasks, and bugs.', 'SOFTWARE', 'OPEN -> IN_PROGRESS -> IN_REVIEW -> RESOLVED -> CLOSED'),
    ('KANBAN_OPS', 'Kanban Continuous Flow', 'Continuous flow board for operations, maintenance, and triage teams.', 'OPERATIONS', 'OPEN -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED'),
    ('IT_ESCALATION', 'IT Engineering Escalation', 'Cross-functional engineering backlog for escalated IT support incidents.', 'INTERNAL', 'OPEN -> ASSIGNED -> IN_PROGRESS -> IN_REVIEW -> RESOLVED -> CLOSED');