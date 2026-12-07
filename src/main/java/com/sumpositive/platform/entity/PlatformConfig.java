package com.sumpositive.platform.entity;

import com.sumpositive.common.constants.AppConstants;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "platform_configs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "config_key", nullable = false, unique = true, length = 50)
    @Builder.Default
    private String configKey = "GLOBAL_DEFAULT";

    @Column(name = "default_ticket_prefix", nullable = false, length = 10)
    @Builder.Default
    private String defaultTicketPrefix = AppConstants.DEFAULT_TICKET_PREFIX;

    @Column(name = "default_support_prefix", nullable = false, length = 10)
    @Builder.Default
    private String defaultSupportPrefix = AppConstants.DEFAULT_SUPPORT_PREFIX;

    @Column(name = "default_max_attachment_mb", nullable = false)
    @Builder.Default
    private int defaultMaxAttachmentMb = AppConstants.DEFAULT_MAX_ATTACHMENT_MB;

    @Column(name = "default_support_sla_hours", nullable = false)
    @Builder.Default
    private int defaultSupportSlaHours = AppConstants.IT_SUPPORT_SLA_RESPONSE_HOURS;

    @Column(name = "default_timezone", nullable = false, length = 60)
    @Builder.Default
    private String defaultTimezone = AppConstants.DEFAULT_TIMEZONE;

    @Column(name = "updated_by", length = 150)
    private String updatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}