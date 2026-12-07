package com.sumpositive.ticket.repository;

import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.ticket.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, UUID>, JpaSpecificationExecutor<Ticket> {

    Optional<Ticket> findByIdAndOrganizationIdAndDeletedFalse(UUID id, UUID organizationId);

    Optional<Ticket> findByOrganizationIdAndTicketKeyIgnoreCaseAndDeletedFalse(UUID organizationId, String ticketKey);

    @Query("""
            SELECT DISTINCT t FROM Ticket t
            LEFT JOIN FETCH t.project p
            LEFT JOIN FETCH t.assignee
            LEFT JOIN FETCH t.reporter
            LEFT JOIN FETCH t.parentTicket
            LEFT JOIN FETCH t.labels
            WHERE t.id = :id
              AND t.organization.id = :orgId
              AND t.deleted = false
            """)
    Optional<Ticket> findByIdAndOrganizationIdWithDetails(
            @Param("id") UUID id,
            @Param("orgId") UUID orgId);

    @Query("""
            SELECT DISTINCT t FROM Ticket t
            LEFT JOIN FETCH t.project p
            LEFT JOIN FETCH t.assignee
            LEFT JOIN FETCH t.reporter
            LEFT JOIN FETCH t.parentTicket
            LEFT JOIN FETCH t.labels
            WHERE UPPER(t.ticketKey) = UPPER(:ticketKey)
              AND t.organization.id = :orgId
              AND t.deleted = false
            """)
    Optional<Ticket> findByTicketKeyAndOrganizationIdWithDetails(
            @Param("ticketKey") String ticketKey,
            @Param("orgId") UUID orgId);

    long countByProjectId(UUID projectId);

    long countByProjectIdAndDeletedFalse(UUID projectId);

    long countByProjectIdAndStatus(UUID projectId, TicketStatus status);

    long countByProjectIdAndStatusIn(UUID projectId, Collection<TicketStatus> statuses);

    long countByOrganizationIdAndDeletedFalse(UUID organizationId);

    long countByOrganizationIdAndStatusAndDeletedFalse(UUID organizationId, TicketStatus status);

    long countByOrganizationIdAndAssigneeIdAndStatusInAndDeletedFalse(
            UUID organizationId,
            UUID assigneeId,
            Collection<TicketStatus> statuses);

    @Query("""
            SELECT COUNT(t) FROM Ticket t
            WHERE t.organization.id = :orgId
              AND t.deleted = false
              AND t.dueDate < :today
              AND t.status NOT IN :terminalStatuses
            """)
    long countOverdueTickets(
            @Param("orgId") UUID orgId,
            @Param("today") LocalDate today,
            @Param("terminalStatuses") Collection<TicketStatus> terminalStatuses);

    @Query("""
            SELECT t.status, COUNT(t)
            FROM Ticket t
            WHERE t.project.id = :projectId
              AND t.deleted = false
            GROUP BY t.status
            """)
    List<Object[]> countGroupedByStatusForProject(@Param("projectId") UUID projectId);

    List<Ticket> findAllByProjectIdAndDeletedFalseOrderByCreatedAtDesc(UUID projectId);
}