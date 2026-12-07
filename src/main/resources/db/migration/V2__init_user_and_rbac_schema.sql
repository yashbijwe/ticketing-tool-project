CREATE TABLE users (
                       id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       organization_id     UUID         NOT NULL,
                       department_id       UUID,
                       email               VARCHAR(150) NOT NULL,
                       password_hash       VARCHAR(255),
                       full_name           VARCHAR(100) NOT NULL,
                       job_title           VARCHAR(100),
                       phone_number        VARCHAR(30),
                       sso_subject_id      VARCHAR(150),
                       status              VARCHAR(20)  NOT NULL DEFAULT 'INVITED',
                       status_reason       VARCHAR(300),
                       last_login_at       TIMESTAMPTZ,
                       created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                       updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                       CONSTRAINT fk_users_organization
                           FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
                       CONSTRAINT fk_users_department
                           FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE SET NULL,
                       CONSTRAINT uk_users_email
                           UNIQUE (email)
);

CREATE INDEX idx_users_org_id ON users (organization_id);
CREATE INDEX idx_users_org_status ON users (organization_id, status);
CREATE INDEX idx_users_department_id ON users (department_id);

ALTER TABLE departments
    ADD CONSTRAINT fk_departments_head_user
        FOREIGN KEY (head_user_id) REFERENCES users (id) ON DELETE SET NULL;

ALTER TABLE teams
    ADD CONSTRAINT fk_teams_lead_user
        FOREIGN KEY (lead_user_id) REFERENCES users (id) ON DELETE SET NULL;

CREATE TABLE user_invitations (
                                  id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                  organization_id     UUID         NOT NULL,
                                  email               VARCHAR(150) NOT NULL,
                                  full_name           VARCHAR(100) NOT NULL,
                                  job_title           VARCHAR(100),
                                  department_id       UUID,
                                  assigned_org_role   VARCHAR(30)  NOT NULL,
                                  invitation_token    VARCHAR(128) NOT NULL UNIQUE,
                                  status              VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
                                  expires_at          TIMESTAMPTZ  NOT NULL,
                                  accepted_at         TIMESTAMPTZ,
                                  invited_by          VARCHAR(150) NOT NULL,
                                  created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                  updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                  CONSTRAINT fk_user_invitations_organization
                                      FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
                                  CONSTRAINT fk_user_invitations_department
                                      FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE SET NULL
);

CREATE INDEX idx_user_invitations_org_email ON user_invitations (organization_id, email);
CREATE INDEX idx_user_invitations_status ON user_invitations (status);

CREATE TABLE permissions (
                             id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                             code                VARCHAR(80)  NOT NULL UNIQUE,
                             applicable_scope    VARCHAR(20)  NOT NULL,
                             category            VARCHAR(60)  NOT NULL,
                             label               VARCHAR(120) NOT NULL,
                             description         VARCHAR(300),
                             created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE roles (
                       id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       organization_id     UUID,
                       role_code           VARCHAR(40)  NOT NULL,
                       scope               VARCHAR(20)  NOT NULL,
                       display_name        VARCHAR(100) NOT NULL,
                       description         VARCHAR(500),
                       system_defined      BOOLEAN      NOT NULL DEFAULT TRUE,
                       created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                       updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                       CONSTRAINT fk_roles_organization
                           FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
                       CONSTRAINT uk_role_org_scope_code
                           UNIQUE NULLS NOT DISTINCT (organization_id, scope, role_code)
);

CREATE INDEX idx_roles_scope ON roles (scope);

CREATE TABLE role_permissions (
                                  id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                  role_id             UUID         NOT NULL,
                                  permission_id       UUID         NOT NULL,
                                  granted_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                  CONSTRAINT fk_role_permissions_role
                                      FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE,
                                  CONSTRAINT fk_role_permissions_permission
                                      FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE CASCADE,
                                  CONSTRAINT uk_role_permission_role_perm
                                      UNIQUE (role_id, permission_id)
);

CREATE TABLE user_org_roles (
                                id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                organization_id     UUID         NOT NULL,
                                user_id             UUID         NOT NULL,
                                role_id             UUID         NOT NULL,
                                assigned_by         VARCHAR(150) NOT NULL,
                                assigned_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                CONSTRAINT fk_user_org_roles_organization
                                    FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
                                CONSTRAINT fk_user_org_roles_user
                                    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
                                CONSTRAINT fk_user_org_roles_role
                                    FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT,
                                CONSTRAINT uk_user_org_role_org_user
                                    UNIQUE (organization_id, user_id)
);

CREATE TABLE team_members (
                              id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                              team_id             UUID         NOT NULL,
                              user_id             UUID         NOT NULL,
                              is_team_lead        BOOLEAN      NOT NULL DEFAULT FALSE,
                              joined_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                              CONSTRAINT fk_team_members_team
                                  FOREIGN KEY (team_id) REFERENCES teams (id) ON DELETE CASCADE,
                              CONSTRAINT fk_team_members_user
                                  FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
                              CONSTRAINT uk_team_member_team_user
                                  UNIQUE (team_id, user_id)
);

CREATE INDEX idx_team_members_user_id ON team_members (user_id);

INSERT INTO permissions (code, applicable_scope, category, label, description)
VALUES
    ('PLATFORM_MANAGE_DEFAULTS',  'PLATFORM',     'Platform Administration', 'Manage Platform Defaults',    'Configure global platform settings and defaults'),
    ('PLATFORM_MANAGE_TEMPLATES', 'PLATFORM',     'Platform Administration', 'Manage Project Templates',    'Create and edit global project templates'),
    ('PLATFORM_ONBOARD_ORG',      'PLATFORM',     'Platform Administration', 'Onboard Organization',        'Provision new tenant organizations'),
    ('PLATFORM_VIEW_AUDIT',       'PLATFORM',     'Platform Administration', 'View Platform Audit Logs',    'Inspect cross-tenant platform audit events'),
    ('ORG_EDIT_SETTINGS',         'ORGANIZATION', 'Organization Settings',   'Edit Organization Settings',  'Update organization profile and workspace policies'),
    ('ORG_MANAGE_USERS',          'ORGANIZATION', 'User Management',         'Manage Users & Invites',      'Invite, update, and activate/deactivate organization users'),
    ('ORG_MANAGE_TEAMS',          'ORGANIZATION', 'Organization Structure',  'Manage Departments & Teams',  'Create and manage departments, teams, and team leads'),
    ('ORG_MANAGE_ROLES',          'ORGANIZATION', 'Access Control',          'Manage Roles & Permissions',  'Assign organization roles and customize permissions'),
    ('ORG_VIEW_AUDIT_LOG',        'ORGANIZATION', 'Audit & Compliance',      'View Organization Audit Log', 'Inspect organization-level audit history'),
    ('ORG_CREATE_PROJECT',        'ORGANIZATION', 'Project Portfolio',       'Create Organization Projects','Create new projects and view all org projects'),
    ('PROJECT_VIEW',              'PROJECT',      'Project Access',          'View Project',                'View project board, backlog, and metrics'),
    ('PROJECT_EDIT_SETTINGS',     'PROJECT',      'Project Administration',  'Edit Project Settings',       'Modify project metadata, lead, archive, or restore'),
    ('PROJECT_MANAGE_MEMBERS',    'PROJECT',      'Project Administration',  'Manage Project Members',      'Add or remove members from a project'),
    ('PROJECT_ASSIGN_ROLES',      'PROJECT',      'Project Administration',  'Assign Project Roles',        'Change project-level member roles'),
    ('PROJECT_MANAGE_SPRINTS',    'PROJECT',      'Agile Execution',         'Manage Sprints',              'Create, start, and close sprints'),
    ('PROJECT_MANAGE_RELEASES',   'PROJECT',      'Agile Execution',         'Manage Releases',             'Create and publish project releases'),
    ('PROJECT_VIEW_REPORTS',      'PROJECT',      'Project Analytics',       'View Project Reports',        'Access project velocity and burn-down reports'),
    ('TICKET_VIEW',               'PROJECT',      'Ticket Operations',       'View Tickets',                'View tickets, comments, and attachments'),
    ('TICKET_CREATE',             'PROJECT',      'Ticket Operations',       'Create Tickets',              'Create new work items in accessible projects'),
    ('TICKET_EDIT',               'PROJECT',      'Ticket Operations',       'Edit Tickets',                'Modify ticket fields, priority, labels, and attachments'),
    ('TICKET_ASSIGN',             'PROJECT',      'Ticket Operations',       'Assign Tickets',              'Assign or unassign tickets to project members'),
    ('TICKET_CHANGE_STATUS',      'PROJECT',      'Ticket Workflow',         'Transition Ticket Status',    'Move tickets across workflow states'),
    ('TICKET_DELETE',             'PROJECT',      'Ticket Operations',       'Delete Tickets',              'Soft-delete tickets within a project'),
    ('TICKET_REVIEW',             'PROJECT',      'Ticket Quality',          'Review Tickets',              'Approve or request changes on tickets in review'),
    ('TICKET_QA_VERIFY',          'PROJECT',      'Ticket Quality',          'QA Verify Tickets',           'Verify resolved tickets for release readiness'),
    ('SUPPORT_SUBMIT_REQUEST',    'ORGANIZATION', 'IT Service Desk',         'Submit IT Support Request',   'Open new internal IT support requests'),
    ('SUPPORT_WORK_QUEUE',        'ORGANIZATION', 'IT Service Desk',         'Work IT Support Queue',       'View and triage all organization IT support requests'),
    ('SUPPORT_ASSIGN_AGENT',      'ORGANIZATION', 'IT Service Desk',         'Assign Support Agent',        'Assign IT support requests to support agents'),
    ('SUPPORT_ESCALATE',          'ORGANIZATION', 'IT Service Desk',         'Escalate to Project Ticket',  'Convert IT support requests into project tickets'),
    ('SUPPORT_ADD_INTERNAL_NOTE', 'ORGANIZATION', 'IT Service Desk',         'Post Internal Support Note',  'Add agent-only internal notes to support requests'),
    ('SUPPORT_RESOLVE_CLOSE',     'ORGANIZATION', 'IT Service Desk',         'Resolve & Close Support',     'Resolve and close IT support requests');

-- Seed system Organization Roles matching OrgRoleType.java exactly
INSERT INTO roles (organization_id, role_code, scope, display_name, description, system_defined)
VALUES
    (NULL, 'ORG_ADMIN',        'ORGANIZATION', 'Organization Administrator', 'Full administrative control over organization settings, users, projects, tickets, and IT support.', TRUE),
    (NULL, 'IT_SUPPORT_ADMIN', 'ORGANIZATION', 'IT Support Administrator',   'Oversees the IT service desk queue, agent assignments, escalations, and SLA resolutions.', TRUE),
    (NULL, 'IT_SUPPORT_AGENT', 'ORGANIZATION', 'IT Support Agent',           'Works the IT service desk queue, adds internal notes, resolves requests, and escalates issues.', TRUE),
    (NULL, 'PROJECT_MANAGER',  'ORGANIZATION', 'Project Manager',            'Creates and manages projects, sprints, releases, and team assignments.', TRUE),
    (NULL, 'TEAM_MEMBER',      'ORGANIZATION', 'Team Member',                'Standard member access to assigned projects, tickets, and submitting IT support requests.', TRUE);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.applicable_scope <> 'PLATFORM'
WHERE r.organization_id IS NULL AND r.role_code = 'ORG_ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
                                                                'ORG_VIEW_AUDIT_LOG', 'PROJECT_VIEW', 'TICKET_VIEW', 'TICKET_CREATE',
                                                                'SUPPORT_SUBMIT_REQUEST', 'SUPPORT_WORK_QUEUE', 'SUPPORT_ASSIGN_AGENT',
                                                                'SUPPORT_ESCALATE', 'SUPPORT_ADD_INTERNAL_NOTE', 'SUPPORT_RESOLVE_CLOSE'
    )
WHERE r.organization_id IS NULL AND r.role_code = 'IT_SUPPORT_ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
                                                                'PROJECT_VIEW', 'TICKET_VIEW', 'TICKET_CREATE',
                                                                'SUPPORT_SUBMIT_REQUEST', 'SUPPORT_WORK_QUEUE', 'SUPPORT_ASSIGN_AGENT',
                                                                'SUPPORT_ESCALATE', 'SUPPORT_ADD_INTERNAL_NOTE', 'SUPPORT_RESOLVE_CLOSE'
    )
WHERE r.organization_id IS NULL AND r.role_code = 'IT_SUPPORT_AGENT';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
                                                                'ORG_CREATE_PROJECT', 'PROJECT_VIEW', 'PROJECT_EDIT_SETTINGS', 'PROJECT_MANAGE_MEMBERS',
                                                                'PROJECT_ASSIGN_ROLES', 'PROJECT_MANAGE_SPRINTS', 'PROJECT_MANAGE_RELEASES', 'PROJECT_VIEW_REPORTS',
                                                                'TICKET_VIEW', 'TICKET_CREATE', 'TICKET_EDIT', 'TICKET_ASSIGN', 'TICKET_CHANGE_STATUS',
                                                                'TICKET_DELETE', 'TICKET_REVIEW', 'TICKET_QA_VERIFY', 'SUPPORT_SUBMIT_REQUEST'
    )
WHERE r.organization_id IS NULL AND r.role_code = 'PROJECT_MANAGER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
                                                                'PROJECT_VIEW', 'PROJECT_VIEW_REPORTS',
                                                                'TICKET_VIEW', 'TICKET_CREATE', 'TICKET_EDIT', 'TICKET_ASSIGN', 'TICKET_CHANGE_STATUS',
                                                                'SUPPORT_SUBMIT_REQUEST'
    )
WHERE r.organization_id IS NULL AND r.role_code = 'TEAM_MEMBER';