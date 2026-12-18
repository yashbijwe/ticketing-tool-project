package com.sumpositive.dashboard.repository;

import com.sumpositive.common.enums.SupportStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;
import com.sumpositive.itsupport.entity.SupportRequest;
import com.sumpositive.ticket.entity.Ticket;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class DashboardQueryRepository {

	private static final List<TicketStatus> NON_TERMINAL_TICKET_STATUSES = List.of(
            TicketStatus.OPEN,
            TicketStatus.IN_PROGRESS
    );

    private static final List<SupportStatus> ACTIVE_SUPPORT_STATUSES = List.of(
            SupportStatus.OPEN,
            SupportStatus.ASSIGNED,
            SupportStatus.IN_PROGRESS,
            SupportStatus.WAITING_FOR_USER,
            SupportStatus.ESCALATED
    );

    @PersistenceContext
    private EntityManager entityManager;

    public Map<TicketStatus, Long> countAssignedTicketsByStatus(UUID orgId, UUID userId) {
        List<Object[]> rows = entityManager.createQuery("""
                        SELECT t.status, COUNT(t)
                        FROM Ticket t
                        WHERE t.organization.id = :orgId
                          AND t.assignee.id = :userId
                          AND t.deleted = false
                        GROUP BY t.status
                        """, Object[].class)
                .setParameter("orgId", orgId)
                .setParameter("userId", userId)
                .getResultList();

        Map<TicketStatus, Long> result = new EnumMap<>(TicketStatus.class);
        for (Object[] row : rows) {
            result.put((TicketStatus) row[0], ((Number) row[1]).longValue());
        }
        return result;
    }

    public Map<TicketPriority, Long> countAssignedOpenTicketsByPriority(UUID orgId, UUID userId) {
        List<Object[]> rows = entityManager.createQuery("""
                        SELECT t.priority, COUNT(t)
                        FROM Ticket t
                        WHERE t.organization.id = :orgId
                          AND t.assignee.id = :userId
                          AND t.deleted = false
                          AND t.status IN :openStatuses
                        GROUP BY t.priority
                        """, Object[].class)
                .setParameter("orgId", orgId)
                .setParameter("userId", userId)
                .setParameter("openStatuses", NON_TERMINAL_TICKET_STATUSES)
                .getResultList();

        Map<TicketPriority, Long> result = new EnumMap<>(TicketPriority.class);
        for (Object[] row : rows) {
            result.put((TicketPriority) row[0], ((Number) row[1]).longValue());
        }
        return result;
    }

    public long countAssignedOverdueTickets(UUID orgId, UUID userId, LocalDate today) {
        return entityManager.createQuery("""
                        SELECT COUNT(t)
                        FROM Ticket t
                        WHERE t.organization.id = :orgId
                          AND t.assignee.id = :userId
                          AND t.deleted = false
                          AND t.dueDate < :today
                          AND t.status IN :openStatuses
                        """, Long.class)
                .setParameter("orgId", orgId)
                .setParameter("userId", userId)
                .setParameter("today", today)
                .setParameter("openStatuses", NON_TERMINAL_TICKET_STATUSES)
                .getSingleResult();
    }

    public long countAssignedTicketsDueBetween(UUID orgId, UUID userId, LocalDate startDate, LocalDate endDate) {
        return entityManager.createQuery("""
                        SELECT COUNT(t)
                        FROM Ticket t
                        WHERE t.organization.id = :orgId
                          AND t.assignee.id = :userId
                          AND t.deleted = false
                          AND t.dueDate BETWEEN :startDate AND :endDate
                          AND t.status IN :openStatuses
                        """, Long.class)
                .setParameter("orgId", orgId)
                .setParameter("userId", userId)
                .setParameter("startDate", startDate)
                .setParameter("endDate", endDate)
                .setParameter("openStatuses", NON_TERMINAL_TICKET_STATUSES)
                .getSingleResult();
    }

    public long countReportedOpenTickets(UUID orgId, UUID userId) {
        return entityManager.createQuery("""
                        SELECT COUNT(t)
                        FROM Ticket t
                        WHERE t.organization.id = :orgId
                          AND t.reporter.id = :userId
                          AND t.deleted = false
                          AND t.status IN :openStatuses
                        """, Long.class)
                .setParameter("orgId", orgId)
                .setParameter("userId", userId)
                .setParameter("openStatuses", NON_TERMINAL_TICKET_STATUSES)
                .getSingleResult();
    }

    public List<Ticket> findUserFocusTickets(UUID orgId, UUID userId, UUID projectId, int limit) {
        return entityManager.createQuery("""
                        SELECT t
                        FROM Ticket t
                        JOIN FETCH t.project p
                        WHERE t.organization.id = :orgId
                          AND t.assignee.id = :userId
                          AND t.project.id = :projectId
                          AND t.deleted = false
                          AND t.status IN :openStatuses
                        ORDER BY
                          CASE t.priority
                            WHEN com.sumpositive.common.enums.TicketPriority.CRITICAL THEN 1
                            WHEN com.sumpositive.common.enums.TicketPriority.HIGH THEN 2
                            WHEN com.sumpositive.common.enums.TicketPriority.MEDIUM THEN 3
                            ELSE 4
                          END ASC,
                          t.dueDate ASC NULLS LAST,
                          t.updatedAt DESC
                        """, Ticket.class)
                .setParameter("orgId", orgId)
                .setParameter("userId", userId)
                .setParameter("projectId", projectId)
                .setParameter("openStatuses", NON_TERMINAL_TICKET_STATUSES)
                .setMaxResults(limit)
                .getResultList();
    }

    public List<Ticket> findUserUpcomingDeadlines(UUID orgId, UUID userId, UUID projectId, LocalDate horizonDate, int limit) {
        return entityManager.createQuery("""
                        SELECT t
                        FROM Ticket t
                        JOIN FETCH t.project p
                        WHERE t.organization.id = :orgId
                          AND t.assignee.id = :userId
                          AND t.project.id = :projectId
                          AND t.deleted = false
                          AND t.dueDate IS NOT NULL
                          AND t.dueDate <= :horizonDate
                          AND t.status IN :openStatuses
                        ORDER BY t.dueDate ASC, t.updatedAt DESC
                        """, Ticket.class)
                .setParameter("orgId", orgId)
                .setParameter("userId", userId)
                .setParameter("projectId", projectId)
                .setParameter("horizonDate", horizonDate)
                .setParameter("openStatuses", NON_TERMINAL_TICKET_STATUSES)
                .setMaxResults(limit)
                .getResultList();
    }

    public List<Object[]> countOpenTicketsByProjectForUser(UUID orgId, UUID userId, Collection<UUID> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery("""
                        SELECT t.project.id, COUNT(t)
                        FROM Ticket t
                        WHERE t.organization.id = :orgId
                          AND t.assignee.id = :userId
                          AND t.project.id IN :projectIds
                          AND t.deleted = false
                          AND t.status IN :openStatuses
                        GROUP BY t.project.id
                        """, Object[].class)
                .setParameter("orgId", orgId)
                .setParameter("userId", userId)
                .setParameter("projectIds", projectIds)
                .setParameter("openStatuses", NON_TERMINAL_TICKET_STATUSES)
                .getResultList();
    }

    public List<Object[]> countTotalOpenTicketsByProjects(UUID orgId, Collection<UUID> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery("""
                        SELECT t.project.id, COUNT(t)
                        FROM Ticket t
                        WHERE t.organization.id = :orgId
                          AND t.project.id IN :projectIds
                          AND t.deleted = false
                          AND t.status IN :openStatuses
                        GROUP BY t.project.id
                        """, Object[].class)
                .setParameter("orgId", orgId)
                .setParameter("projectIds", projectIds)
                .setParameter("openStatuses", NON_TERMINAL_TICKET_STATUSES)
                .getResultList();
    }

    public List<SupportRequest> findUserOpenSupportRequests(UUID orgId, UUID userId, int limit) {
        return entityManager.createQuery("""
                        SELECT sr
                        FROM SupportRequest sr
                        WHERE sr.organization.id = :orgId
                          AND sr.requester.id = :userId
                          AND sr.status IN :activeStatuses
                        ORDER BY sr.createdAt DESC
                        """, SupportRequest.class)
                .setParameter("orgId", orgId)
                .setParameter("userId", userId)
                .setParameter("activeStatuses", ACTIVE_SUPPORT_STATUSES)
                .setMaxResults(limit)
                .getResultList();
    }

    public Map<TicketStatus, Long> countProjectTicketsByStatus(
            UUID projectId,
            Instant startInstant,
            Instant endInstant) {
        StringBuilder jpql = new StringBuilder("""
                SELECT t.status, COUNT(t)
                FROM Ticket t
                WHERE t.project.id = :projectId
                  AND t.deleted = false
                """);
        appendDateRange(jpql, startInstant, endInstant);
        jpql.append(" GROUP BY t.status");

        TypedQuery<Object[]> query = entityManager.createQuery(jpql.toString(), Object[].class)
                .setParameter("projectId", projectId);
        bindDateRange(query, startInstant, endInstant);

        Map<TicketStatus, Long> map = new EnumMap<>(TicketStatus.class);
        for (Object[] row : query.getResultList()) {
            map.put((TicketStatus) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }

    public Map<TicketPriority, Long> countProjectTicketsByPriority(
            UUID projectId,
            Instant startInstant,
            Instant endInstant) {
        StringBuilder jpql = new StringBuilder("""
                SELECT t.priority, COUNT(t)
                FROM Ticket t
                WHERE t.project.id = :projectId
                  AND t.deleted = false
                """);
        appendDateRange(jpql, startInstant, endInstant);
        jpql.append(" GROUP BY t.priority");

        TypedQuery<Object[]> query = entityManager.createQuery(jpql.toString(), Object[].class)
                .setParameter("projectId", projectId);
        bindDateRange(query, startInstant, endInstant);

        Map<TicketPriority, Long> map = new EnumMap<>(TicketPriority.class);
        for (Object[] row : query.getResultList()) {
            map.put((TicketPriority) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }

    public Map<TicketType, Long> countProjectTicketsByType(
            UUID projectId,
            Instant startInstant,
            Instant endInstant) {
        StringBuilder jpql = new StringBuilder("""
                SELECT t.type, COUNT(t)
                FROM Ticket t
                WHERE t.project.id = :projectId
                  AND t.deleted = false
                """);
        appendDateRange(jpql, startInstant, endInstant);
        jpql.append(" GROUP BY t.type");

        TypedQuery<Object[]> query = entityManager.createQuery(jpql.toString(), Object[].class)
                .setParameter("projectId", projectId);
        bindDateRange(query, startInstant, endInstant);

        Map<TicketType, Long> map = new EnumMap<>(TicketType.class);
        for (Object[] row : query.getResultList()) {
            map.put((TicketType) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }

    public long countProjectUnassignedTickets(UUID projectId) {
        return entityManager.createQuery("""
                        SELECT COUNT(t)
                        FROM Ticket t
                        WHERE t.project.id = :projectId
                          AND t.deleted = false
                          AND t.assignee IS NULL
                          AND t.status IN :openStatuses
                        """, Long.class)
                .setParameter("projectId", projectId)
                .setParameter("openStatuses", NON_TERMINAL_TICKET_STATUSES)
                .getSingleResult();
    }

    public long countProjectOverdueTickets(UUID projectId, LocalDate today) {
        return entityManager.createQuery("""
                        SELECT COUNT(t)
                        FROM Ticket t
                        WHERE t.project.id = :projectId
                          AND t.deleted = false
                          AND t.dueDate < :today
                          AND t.status IN :openStatuses
                        """, Long.class)
                .setParameter("projectId", projectId)
                .setParameter("today", today)
                .setParameter("openStatuses", NON_TERMINAL_TICKET_STATUSES)
                .getSingleResult();
    }

    public Object[] sumProjectStoryPoints(UUID projectId) {
        return entityManager.createQuery("""
                        SELECT
                          COALESCE(SUM(t.storyPoints), 0),
                          COALESCE(SUM(CASE WHEN t.status IN :doneStatuses THEN t.storyPoints ELSE 0 END), 0)
                        FROM Ticket t
                        WHERE t.project.id = :projectId
                          AND t.deleted = false
                        """, Object[].class)
                .setParameter("projectId", projectId)
                .setParameter("doneStatuses", List.of(TicketStatus.RESOLVED, TicketStatus.CLOSED))
                .getSingleResult();
    }

    public List<Object[]> aggregateProjectMemberWorkload(UUID projectId) {
        return entityManager.createQuery("""
                        SELECT
                          t.assignee.id,
                          SUM(CASE WHEN t.status = com.sumpositive.common.enums.TicketStatus.OPEN THEN 1 ELSE 0 END),
                          SUM(CASE WHEN t.status = com.sumpositive.common.enums.TicketStatus.IN_PROGRESS THEN 1 ELSE 0 END),
                          SUM(CASE WHEN t.status IN (com.sumpositive.common.enums.TicketStatus.RESOLVED,
                                                     com.sumpositive.common.enums.TicketStatus.CLOSED) THEN 1 ELSE 0 END),
                          COALESCE(SUM(t.storyPoints), 0)
                        FROM Ticket t
                        WHERE t.project.id = :projectId
                          AND t.deleted = false
                          AND t.assignee IS NOT NULL
                        GROUP BY t.assignee.id
                        """, Object[].class)
                .setParameter("projectId", projectId)
                .getResultList();
    }

    public List<Ticket> findRecentProjectTickets(UUID projectId, int limit) {
        return entityManager.createQuery("""
                        SELECT t
                        FROM Ticket t
                        LEFT JOIN FETCH t.assignee
                        WHERE t.project.id = :projectId
                          AND t.deleted = false
                        ORDER BY t.updatedAt DESC
                        """, Ticket.class)
                .setParameter("projectId", projectId)
                .setMaxResults(limit)
                .getResultList();
    }

    private void appendDateRange(StringBuilder jpql, Instant startInstant, Instant endInstant) {
        if (startInstant != null) {
            jpql.append(" AND t.createdAt >= :startInstant");
        }
        if (endInstant != null) {
            jpql.append(" AND t.createdAt <= :endInstant");
        }
    }

    private void bindDateRange(TypedQuery<?> query, Instant startInstant, Instant endInstant) {
        if (startInstant != null) {
            query.setParameter("startInstant", startInstant);
        }
        if (endInstant != null) {
            query.setParameter("endInstant", endInstant);
        }
    }
}