-- V4: Tickets, Collaboration (Comments, Attachments, Watchers), and IT Support Service Desk

CREATE TABLE tickets (
                         id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                         organization_id     UUID         NOT NULL,
                         project_id          UUID         NOT NULL,
                         parent_ticket_id    UUID,
                         ticket_key          VARCHAR(25)  NOT NULL,
                         sequence_number     BIGINT       NOT NULL,
                         type                VARCHAR(20)  NOT NULL DEFAULT 'TASK',
                         title               VARCHAR(250) NOT NULL,
                         description         TEXT,
                         status              VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
                         priority            VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
                         assignee_user_id    UUID,
                         reporter_user_id    UUID         NOT NULL,
                         story_points        INTEGER,
                         due_date            DATE,
                         resolved_at         TIMESTAMPTZ,
                         closed_at           TIMESTAMPTZ,
                         deleted             BOOLEAN      NOT NULL DEFAULT FALSE,
                         created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                         updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                         CONSTRAINT fk_tickets_organization
                             FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
                         CONSTRAINT fk_tickets_project
                             FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
                         CONSTRAINT fk_tickets_parent
                             FOREIGN KEY (parent_ticket_id) REFERENCES tickets (id) ON DELETE SET NULL,
                         CONSTRAINT fk_tickets_assignee
                             FOREIGN KEY (assignee_user_id) REFERENCES users (id) ON DELETE SET NULL,
                         CONSTRAINT fk_tickets_reporter
                             FOREIGN KEY (reporter_user_id) REFERENCES users (id) ON DELETE RESTRICT,
                         CONSTRAINT uk_tickets_org_key
                             UNIQUE (organization_id, ticket_key)
);

CREATE INDEX idx_tickets_org_id ON tickets (organization_id);
CREATE INDEX idx_tickets_org_project ON tickets (organization_id, project_id);
CREATE INDEX idx_tickets_project_status ON tickets (project_id, status);
CREATE INDEX idx_tickets_project_assignee ON tickets (project_id, assignee_user_id);
CREATE INDEX idx_tickets_status ON tickets (status);
CREATE INDEX idx_tickets_assignee_id ON tickets (assignee_user_id);
CREATE INDEX idx_tickets_reporter_id ON tickets (reporter_user_id);
CREATE INDEX idx_tickets_due_date ON tickets (due_date);
CREATE INDEX idx_tickets_updated_at ON tickets (updated_at DESC);

CREATE TABLE ticket_labels (
                               ticket_id           UUID         NOT NULL,
                               label               VARCHAR(40)  NOT NULL,
                               PRIMARY KEY (ticket_id, label),
                               CONSTRAINT fk_ticket_labels_ticket
                                   FOREIGN KEY (ticket_id) REFERENCES tickets (id) ON DELETE CASCADE
);

CREATE INDEX idx_ticket_labels_ticket_id ON ticket_labels (ticket_id);

CREATE TABLE ticket_comments (
                                 id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 ticket_id           UUID         NOT NULL,
                                 author_user_id      UUID         NOT NULL,
                                 body                TEXT         NOT NULL,
                                 internal_note       BOOLEAN      NOT NULL DEFAULT FALSE,
                                 edited              BOOLEAN      NOT NULL DEFAULT FALSE,
                                 created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                 updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                 CONSTRAINT fk_ticket_comments_ticket
                                     FOREIGN KEY (ticket_id) REFERENCES tickets (id) ON DELETE CASCADE,
                                 CONSTRAINT fk_ticket_comments_author
                                     FOREIGN KEY (author_user_id) REFERENCES users (id) ON DELETE RESTRICT
);

CREATE INDEX idx_ticket_comments_ticket_id ON ticket_comments (ticket_id, created_at ASC);
CREATE INDEX idx_ticket_comments_author_id ON ticket_comments (author_user_id);

CREATE TABLE ticket_attachments (
                                    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                    ticket_id               UUID          NOT NULL,
                                    uploaded_by_user_id     UUID          NOT NULL,
                                    file_name               VARCHAR(255)  NOT NULL,
                                    content_type            VARCHAR(120)  NOT NULL,
                                    file_size_bytes         BIGINT        NOT NULL,
                                    storage_key             VARCHAR(500)  NOT NULL,
                                    storage_url             VARCHAR(1000) NOT NULL,
                                    created_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
                                    CONSTRAINT fk_ticket_attachments_ticket
                                        FOREIGN KEY (ticket_id) REFERENCES tickets (id) ON DELETE CASCADE,
                                    CONSTRAINT fk_ticket_attachments_uploader
                                        FOREIGN KEY (uploaded_by_user_id) REFERENCES users (id) ON DELETE RESTRICT
);

CREATE INDEX idx_ticket_attachments_ticket_id ON ticket_attachments (ticket_id);
CREATE INDEX idx_ticket_attachments_uploaded_by ON ticket_attachments (uploaded_by_user_id);

CREATE TABLE ticket_watchers (
                                 id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 ticket_id           UUID         NOT NULL,
                                 user_id             UUID         NOT NULL,
                                 watched_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                 CONSTRAINT fk_ticket_watchers_ticket
                                     FOREIGN KEY (ticket_id) REFERENCES tickets (id) ON DELETE CASCADE,
                                 CONSTRAINT fk_ticket_watchers_user
                                     FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
                                 CONSTRAINT uk_ticket_watchers_ticket_user
                                     UNIQUE (ticket_id, user_id)
);

CREATE INDEX idx_ticket_watchers_ticket_id ON ticket_watchers (ticket_id);
CREATE INDEX idx_ticket_watchers_user_id ON ticket_watchers (user_id);

-- IT Support Service Desk
CREATE TABLE support_requests (
                                  id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                  organization_id         UUID         NOT NULL,
                                  request_number          VARCHAR(30)  NOT NULL,
                                  subject                 VARCHAR(250) NOT NULL,
                                  description             TEXT         NOT NULL,
                                  category                VARCHAR(60)  NOT NULL,
                                  status                  VARCHAR(25)  NOT NULL DEFAULT 'OPEN',
                                  priority                VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
                                  requester_user_id       UUID         NOT NULL,
                                  assigned_agent_id       UUID,
                                  affected_department_id  UUID,
                                  linked_ticket_id        UUID,
                                  asset_tag               VARCHAR(80),
                                  resolution_notes        TEXT,
                                  root_cause_category     VARCHAR(120),
                                  sla_due_at              TIMESTAMPTZ,
                                  first_responded_at      TIMESTAMPTZ,
                                  resolved_at             TIMESTAMPTZ,
                                  closed_at               TIMESTAMPTZ,
                                  created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                  updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                  CONSTRAINT fk_support_requests_organization
                                      FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
                                  CONSTRAINT fk_support_requests_requester
                                      FOREIGN KEY (requester_user_id) REFERENCES users (id) ON DELETE RESTRICT,
                                  CONSTRAINT fk_support_requests_agent
                                      FOREIGN KEY (assigned_agent_id) REFERENCES users (id) ON DELETE SET NULL,
                                  CONSTRAINT fk_support_requests_department
                                      FOREIGN KEY (affected_department_id) REFERENCES departments (id) ON DELETE SET NULL,
                                  CONSTRAINT fk_support_requests_linked_ticket
                                      FOREIGN KEY (linked_ticket_id) REFERENCES tickets (id) ON DELETE SET NULL,
                                  CONSTRAINT uk_support_requests_org_number
                                      UNIQUE (organization_id, request_number)
);

CREATE INDEX idx_support_requests_org_id ON support_requests (organization_id);
CREATE INDEX idx_support_requests_org_status ON support_requests (organization_id, status);
CREATE INDEX idx_support_requests_requester_id ON support_requests (requester_user_id);
CREATE INDEX idx_support_requests_agent_id ON support_requests (assigned_agent_id);
CREATE INDEX idx_support_requests_sla_due_at ON support_requests (sla_due_at);

CREATE TABLE support_comments (
                                  id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                  support_request_id  UUID         NOT NULL,
                                  author_user_id      UUID         NOT NULL,
                                  body                TEXT         NOT NULL,
                                  internal_note       BOOLEAN      NOT NULL DEFAULT FALSE,
                                  created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                  updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                  CONSTRAINT fk_support_comments_request
                                      FOREIGN KEY (support_request_id) REFERENCES support_requests (id) ON DELETE CASCADE,
                                  CONSTRAINT fk_support_comments_author
                                      FOREIGN KEY (author_user_id) REFERENCES users (id) ON DELETE RESTRICT
);

CREATE INDEX idx_support_comments_request_id ON support_comments (support_request_id, created_at ASC);
CREATE INDEX idx_support_comments_author_id ON support_comments (author_user_id);