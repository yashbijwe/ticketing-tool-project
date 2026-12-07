package com.sumpositive.audit.entity;

import com.sumpositive.organization.entity.Organization;
import com.sumpositive.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Entity
@Immutable
@Table(
        name = "audit_logs",
        indexes = {
                @Index(name = "idx_audit_logs_org_created_at", columnList = "organization_id, created_at"),
                @Index(name = "idx_audit_logs_org_entity", columnList = "organization_id, entity_type, entity_id"),
                @Index(name = "idx_audit_logs_org_actor", columnList = "organization_id, actor_user_id"),
                @Index(name = "idx_audit_logs_org_action", columnList = "organization_id, action")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false, updatable = false)
    private Organization organization;

    @Column(name = "entity_type", nullable = false, updatable = false, length = 50)
    private String entityType;

    @Column(name = "entity_id", nullable = false, updatable = false)
    private UUID entityId;

    @Column(name = "entity_key", updatable = false, length = 60)
    private String entityKey;

    @Column(name = "action", nullable = false, updatable = false, length = 60)
    private String action;

    @Column(name = "summary", nullable = false, updatable = false, length = 500)
    private String summary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_user_id", updatable = false)
    private User actor;

    @Column(name = "ip_address", updatable = false, length = 45)
    private String ipAddress;

    @Column(name = "user_agent", updatable = false, length = 500)
    private String userAgent;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "old_values", updatable = false, columnDefinition = "jsonb")
    private Map<String, Object> oldValues;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_values", updatable = false, columnDefinition = "jsonb")
    private Map<String, Object> newValues;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.entityType != null) {
            this.entityType = this.entityType.trim().toUpperCase(Locale.ROOT);
        }
        if (this.action != null) {
            this.action = this.action.trim().toUpperCase(Locale.ROOT);
        }
    }
}