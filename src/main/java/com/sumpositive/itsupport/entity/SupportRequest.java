package com.sumpositive.itsupport.entity;

import com.sumpositive.common.enums.SupportStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.organization.entity.Department;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.ticket.entity.Ticket;
import com.sumpositive.user.entity.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "support_requests",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_support_requests_org_number",
                columnNames = {"organization_id", "request_number"}
        ),
        indexes = {
                @Index(name = "idx_support_requests_org_id", columnList = "organization_id"),
                @Index(name = "idx_support_requests_org_status", columnList = "organization_id, status"),
                @Index(name = "idx_support_requests_requester_id", columnList = "requester_user_id"),
                @Index(name = "idx_support_requests_agent_id", columnList = "assigned_agent_id"),
                @Index(name = "idx_support_requests_sla_due_at", columnList = "sla_due_at")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(name = "request_number", nullable = false, length = 30)
    private String requestNumber;

    @Column(name = "subject", nullable = false, length = 250)
    private String subject;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "category", nullable = false, length = 60)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    @Builder.Default
    private SupportStatus status = SupportStatus.OPEN;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    @Builder.Default
    private TicketPriority priority = TicketPriority.MEDIUM;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_user_id", nullable = false)
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_agent_id")
    private User assignedAgent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "affected_department_id")
    private Department affectedDepartment;

    @Column(name = "asset_tag", length = 80)
    private String assetTag;

    @Column(name = "sla_due_at")
    private Instant slaDueAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "linked_ticket_id")
    private Ticket linkedTicket;

    @Column(name = "resolution_notes", columnDefinition = "TEXT")
    private String resolutionNotes;

    @Column(name = "root_cause_category", length = 120)
    private String rootCauseCategory;

    @OneToMany(mappedBy = "supportRequest", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("createdAt ASC")
    @Builder.Default
    private List<SupportComment> comments = new ArrayList<>();

    @Column(name = "first_responded_at")
    private Instant firstRespondedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.requestNumber != null) {
            this.requestNumber = this.requestNumber.trim().toUpperCase();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public boolean isSlaBreached() {
        if (this.slaDueAt == null) {
            return false;
        }
        Instant comparisonPoint = (this.resolvedAt != null) ? this.resolvedAt : Instant.now();
        return comparisonPoint.isAfter(this.slaDueAt);
    }
}