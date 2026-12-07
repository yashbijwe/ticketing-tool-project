CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE platform_configs (
                                  id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                  config_key                  VARCHAR(50)  NOT NULL UNIQUE,
                                  default_timezone            VARCHAR(60)  NOT NULL DEFAULT 'Asia/Kolkata',
                                  default_ticket_prefix       VARCHAR(10)  NOT NULL DEFAULT 'TKT',
                                  default_support_prefix      VARCHAR(10)  NOT NULL DEFAULT 'REQ',
                                  default_max_attachment_mb   INTEGER      NOT NULL DEFAULT 25,
                                  default_support_sla_hours   INTEGER      NOT NULL DEFAULT 4,
                                  updated_by                  VARCHAR(150),
                                  created_at                  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                  updated_at                  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE project_templates (
                                   id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                   template_code       VARCHAR(50)  NOT NULL UNIQUE,
                                   name                VARCHAR(100) NOT NULL,
                                   description         VARCHAR(500),
                                   project_type        VARCHAR(40)  NOT NULL DEFAULT 'SOFTWARE_DEVELOPMENT',
                                   active              BOOLEAN      NOT NULL DEFAULT TRUE,
                                   created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                   updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE project_template_roles (
                                        template_id         UUID         NOT NULL,
                                        role_type           VARCHAR(40)  NOT NULL,
                                        sort_order          INTEGER      NOT NULL,
                                        PRIMARY KEY (template_id, sort_order),
                                        CONSTRAINT fk_template_roles_template
                                            FOREIGN KEY (template_id) REFERENCES project_templates (id) ON DELETE CASCADE
);

CREATE TABLE project_template_statuses (
                                           template_id         UUID         NOT NULL,
                                           ticket_status       VARCHAR(30)  NOT NULL,
                                           sort_order          INTEGER      NOT NULL,
                                           PRIMARY KEY (template_id, sort_order),
                                           CONSTRAINT fk_template_statuses_template
                                               FOREIGN KEY (template_id) REFERENCES project_templates (id) ON DELETE CASCADE
);

CREATE TABLE project_template_ticket_types (
                                               template_id         UUID         NOT NULL,
                                               ticket_type         VARCHAR(30)  NOT NULL,
                                               sort_order          INTEGER      NOT NULL,
                                               PRIMARY KEY (template_id, sort_order),
                                               CONSTRAINT fk_template_ticket_types_template
                                                   FOREIGN KEY (template_id) REFERENCES project_templates (id) ON DELETE CASCADE
);

CREATE TABLE organizations (
                               id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                               name                VARCHAR(120) NOT NULL,
                               primary_domain      VARCHAR(100) NOT NULL UNIQUE,
                               description         VARCHAR(500),
                               logo_url            VARCHAR(500),
                               active              BOOLEAN      NOT NULL DEFAULT TRUE,
                               created_by          VARCHAR(150) NOT NULL DEFAULT 'SYSTEM',
                               created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                               updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE organization_settings (
                                       id                              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                       organization_id                 UUID         NOT NULL UNIQUE,
                                       timezone                        VARCHAR(60)  NOT NULL DEFAULT 'Asia/Kolkata',
                                       date_format                     VARCHAR(30)  NOT NULL DEFAULT 'dd MMM yyyy',
                                       ticket_prefix                   VARCHAR(10)  NOT NULL DEFAULT 'TKT',
                                       support_prefix                  VARCHAR(10)  NOT NULL DEFAULT 'REQ',
                                       default_priority                VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
                                       max_attachment_mb               INTEGER      NOT NULL DEFAULT 25,
                                       reopen_resolved_on_reply        BOOLEAN      NOT NULL DEFAULT TRUE,
                                       m365_sso_enabled                BOOLEAN      NOT NULL DEFAULT TRUE,
                                       notify_on_ticket_assigned       BOOLEAN      NOT NULL DEFAULT TRUE,
                                       notify_on_status_changed        BOOLEAN      NOT NULL DEFAULT TRUE,
                                       notify_on_comment_and_mention   BOOLEAN      NOT NULL DEFAULT TRUE,
                                       daily_summary_email_enabled     BOOLEAN      NOT NULL DEFAULT FALSE,
                                       created_at                      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                       updated_at                      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                       CONSTRAINT fk_org_settings_organization
                                           FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE
);

CREATE TABLE departments (
                             id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                             organization_id     UUID         NOT NULL,
                             name                VARCHAR(100) NOT NULL,
                             description         VARCHAR(500),
                             head_user_id        UUID,
                             created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                             updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                             CONSTRAINT fk_departments_organization
                                 FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
                             CONSTRAINT uk_department_org_name
                                 UNIQUE (organization_id, name)
);

CREATE INDEX idx_departments_org_id ON departments (organization_id);

CREATE TABLE teams (
                       id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       organization_id     UUID         NOT NULL,
                       department_id       UUID,
                       name                VARCHAR(100) NOT NULL,
                       description         VARCHAR(500),
                       lead_user_id        UUID,
                       created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                       updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                       CONSTRAINT fk_teams_organization
                           FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
                       CONSTRAINT fk_teams_department
                           FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE SET NULL,
                       CONSTRAINT uk_team_org_name
                           UNIQUE (organization_id, name)
);

CREATE INDEX idx_teams_org_id ON teams (organization_id);
CREATE INDEX idx_teams_department_id ON teams (department_id);

INSERT INTO platform_configs (config_key, default_timezone, default_ticket_prefix, default_support_prefix, default_max_attachment_mb, default_support_sla_hours, updated_by)
VALUES ('GLOBAL_DEFAULT', 'Asia/Kolkata', 'TKT', 'REQ', 25, 4, 'SYSTEM');

INSERT INTO project_templates (template_code, name, description, project_type, active)
VALUES
    ('SOFTWARE_DEVELOPMENT', 'Software Development', 'Iterative sprint-based delivery with epics, stories, tasks, bugs, and QA verification.', 'SOFTWARE_DEVELOPMENT', TRUE),
    ('INTERNAL_OPERATIONS',  'Internal Operations',  'Continuous operational workflow for internal teams and IT escalations.', 'INTERNAL_OPERATIONS', TRUE),
    ('GENERAL',              'General Project',      'Lightweight task and milestone tracking for cross-functional initiatives.', 'GENERAL', TRUE);

INSERT INTO project_template_roles (template_id, role_type, sort_order)
SELECT t.id, r.role_type, r.sort_order
FROM project_templates t
         CROSS JOIN (VALUES
                         ('PROJECT_ADMIN', 0), ('PROJECT_MANAGER', 1), ('SCRUM_MASTER', 2), ('PRODUCT_OWNER', 3),
                         ('BUSINESS_ANALYST', 4), ('TECHNICAL_LEAD', 5), ('DEVELOPER', 6), ('QA_ENGINEER', 7),
                         ('DEVOPS_ENGINEER', 8), ('RELEASE_MANAGER', 9), ('UI_UX_DESIGNER', 10),
                         ('TECHNICAL_REVIEWER', 11), ('VIEWER', 12)
) AS r(role_type, sort_order)
WHERE t.template_code = 'SOFTWARE_DEVELOPMENT';

INSERT INTO project_template_statuses (template_id, ticket_status, sort_order)
SELECT t.id, s.ticket_status, s.sort_order
FROM project_templates t
         CROSS JOIN (VALUES
                         ('OPEN', 0), ('ASSIGNED', 1), ('IN_PROGRESS', 2), ('IN_REVIEW', 3), ('RESOLVED', 4), ('CLOSED', 5)
) AS s(ticket_status, sort_order);

INSERT INTO project_template_ticket_types (template_id, ticket_type, sort_order)
SELECT t.id, tt.ticket_type, tt.sort_order
FROM project_templates t
         CROSS JOIN (VALUES
                         ('EPIC', 0), ('STORY', 1), ('TASK', 2), ('SUBTASK', 3), ('BUG', 4), ('TECHNICAL_TASK', 5)
) AS tt(ticket_type, sort_order);