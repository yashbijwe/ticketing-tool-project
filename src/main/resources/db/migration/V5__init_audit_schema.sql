CREATE TABLE audit_logs (
                            id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            organization_id     UUID         NOT NULL,
                            actor_user_id       UUID,
                            action              VARCHAR(60)  NOT NULL,
                            entity_type         VARCHAR(50)  NOT NULL,
                            entity_id           UUID         NOT NULL,
                            entity_key          VARCHAR(60),
                            summary             VARCHAR(500) NOT NULL,
                            old_values          JSONB,
                            new_values          JSONB,
                            ip_address          VARCHAR(45),
                            user_agent          VARCHAR(500),
                            created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                            CONSTRAINT fk_audit_logs_organization
                                FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
                            CONSTRAINT fk_audit_logs_actor
                                FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_audit_logs_org_created_at ON audit_logs (organization_id, created_at DESC);
CREATE INDEX idx_audit_logs_org_entity ON audit_logs (organization_id, entity_type, entity_id);
CREATE INDEX idx_audit_logs_org_actor ON audit_logs (organization_id, actor_user_id);
CREATE INDEX idx_audit_logs_org_action ON audit_logs (organization_id, action);