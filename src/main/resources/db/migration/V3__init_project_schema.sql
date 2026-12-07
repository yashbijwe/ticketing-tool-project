CREATE TABLE projects (
                          id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                          organization_id             UUID          NOT NULL,
                          department_id               UUID,
                          template_id                 UUID,
                          lead_user_id                UUID          NOT NULL,
                          name                        VARCHAR(120)  NOT NULL,
                          project_key                 VARCHAR(10)   NOT NULL,
                          description                 VARCHAR(1000),
                          status                      VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
                          default_priority            VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM',
                          ticket_sequence_counter     BIGINT        NOT NULL DEFAULT 0,
                          start_date                  DATE,
                          target_end_date             DATE,
                          created_by                  VARCHAR(150)  NOT NULL,
                          created_at                  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
                          updated_at                  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
                          CONSTRAINT fk_projects_organization
                              FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
                          CONSTRAINT fk_projects_department
                              FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE SET NULL,
                          CONSTRAINT fk_projects_template
                              FOREIGN KEY (template_id) REFERENCES project_templates (id) ON DELETE SET NULL,
                          CONSTRAINT fk_projects_lead_user
                              FOREIGN KEY (lead_user_id) REFERENCES users (id) ON DELETE RESTRICT,
                          CONSTRAINT uk_projects_org_key
                              UNIQUE (organization_id, project_key),
                          CONSTRAINT uk_projects_org_name
                              UNIQUE (organization_id, name)
);

CREATE INDEX idx_projects_org_id ON projects (organization_id);
CREATE INDEX idx_projects_org_status ON projects (organization_id, status);
CREATE INDEX idx_projects_department_id ON projects (department_id);
CREATE INDEX idx_projects_lead_user_id ON projects (lead_user_id);

CREATE TABLE project_members (
                                 id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 project_id          UUID         NOT NULL,
                                 user_id             UUID         NOT NULL,
                                 project_role        VARCHAR(30)  NOT NULL DEFAULT 'DEVELOPER',
                                 assigned_by         VARCHAR(150) NOT NULL,
                                 assigned_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                 updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                 CONSTRAINT fk_project_members_project
                                     FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
                                 CONSTRAINT fk_project_members_user
                                     FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
                                 CONSTRAINT uk_project_members_project_user
                                     UNIQUE (project_id, user_id)
);

CREATE INDEX idx_project_members_project_id ON project_members (project_id);
CREATE INDEX idx_project_members_user_id ON project_members (user_id);