package com.sumpositive.ticket.entity;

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
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "ticket_watchers",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_ticket_watchers_ticket_user",
                columnNames = {"ticket_id", "user_id"}
        ),
        indexes = {
                @Index(name = "idx_ticket_watchers_ticket_id", columnList = "ticket_id"),
                @Index(name = "idx_ticket_watchers_user_id", columnList = "user_id")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketWatcher {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "watched_at", nullable = false, updatable = false)
    private Instant watchedAt;

    @PrePersist
    protected void onCreate() {
        if (this.watchedAt == null) {
            this.watchedAt = Instant.now();
        }
    }
}