package com.sumpositive.organization.entity;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.enums.TicketPriority;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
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
@Table(name = "organization_settings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false, unique = true)
    private Organization organization;

    @Column(name = "timezone", nullable = false, length = 60)
    @Builder.Default
    private String timezone = AppConstants.DEFAULT_TIMEZONE;

    @Column(name = "date_format", nullable = false, length = 30)
    @Builder.Default
    private String dateFormat = AppConstants.DEFAULT_DATE_FORMAT;

    @Column(name = "ticket_prefix", nullable = false, length = 10)
    @Builder.Default
    private String ticketPrefix = AppConstants.DEFAULT_TICKET_PREFIX;

    @Column(name = "support_prefix", nullable = false, length = 10)
    @Builder.Default
    private String supportPrefix = AppConstants.DEFAULT_SUPPORT_PREFIX;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_priority", nullable = false, length = 20)
    @Builder.Default
    private TicketPriority defaultPriority = TicketPriority.MEDIUM;

    @Column(name = "max_attachment_mb", nullable = false)
    @Builder.Default
    private int maxAttachmentMb = AppConstants.DEFAULT_MAX_ATTACHMENT_MB;

    @Column(name = "reopen_resolved_on_reply", nullable = false)
    @Builder.Default
    private boolean reopenResolvedOnReply = true;

    @Column(name = "m365_sso_enabled", nullable = false)
    @Builder.Default
    private boolean m365SsoEnabled = true;

    @Column(name = "notify_on_ticket_assigned", nullable = false)
    @Builder.Default
    private boolean notifyOnTicketAssigned = true;

    @Column(name = "notify_on_status_changed", nullable = false)
    @Builder.Default
    private boolean notifyOnStatusChanged = true;

    @Column(name = "notify_on_comment_and_mention", nullable = false)
    @Builder.Default
    private boolean notifyOnCommentAndMention = true;

    @Column(name = "daily_summary_email_enabled", nullable = false)
    @Builder.Default
    private boolean dailySummaryEmailEnabled = false;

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