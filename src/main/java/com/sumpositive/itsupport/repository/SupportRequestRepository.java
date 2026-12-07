package com.sumpositive.itsupport.repository;

import com.sumpositive.common.enums.SupportStatus;
import com.sumpositive.itsupport.entity.SupportRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupportRequestRepository extends JpaRepository<SupportRequest, UUID>, JpaSpecificationExecutor<SupportRequest> {

    Optional<SupportRequest> findByIdAndOrganizationId(UUID id, UUID organizationId);

    Optional<SupportRequest> findByOrganizationIdAndRequestNumberIgnoreCase(UUID organizationId, String requestNumber);

    @Query("""
            SELECT DISTINCT sr FROM SupportRequest sr
            LEFT JOIN FETCH sr.requester
            LEFT JOIN FETCH sr.assignedAgent
            LEFT JOIN FETCH sr.affectedDepartment
            LEFT JOIN FETCH sr.linkedTicket lt
            LEFT JOIN FETCH lt.project
            WHERE sr.id = :id
              AND sr.organization.id = :orgId
            """)
    Optional<SupportRequest> findByIdAndOrganizationIdWithDetails(
            @Param("id") UUID id,
            @Param("orgId") UUID orgId);

    long countByOrganizationId(UUID organizationId);

    long countByOrganizationIdAndStatus(UUID organizationId, SupportStatus status);

    long countByOrganizationIdAndAssignedAgentIsNullAndStatusIn(
            UUID organizationId,
            Collection<SupportStatus> activeStatuses);

    @Query("""
            SELECT COUNT(sr) FROM SupportRequest sr
            WHERE sr.organization.id = :orgId
              AND sr.slaDueAt IS NOT NULL
              AND sr.status IN :activeStatuses
              AND sr.slaDueAt < :now
            """)
    long countActiveSlaBreached(
            @Param("orgId") UUID orgId,
            @Param("activeStatuses") Collection<SupportStatus> activeStatuses,
            @Param("now") Instant now);

    @Query("""
            SELECT COUNT(sr) FROM SupportRequest sr
            WHERE sr.organization.id = :orgId
              AND sr.resolvedAt >= :startOfDay
            """)
    long countResolvedSince(
            @Param("orgId") UUID orgId,
            @Param("startOfDay") Instant startOfDay);

    @Query("""
            SELECT sr.category, COUNT(sr)
            FROM SupportRequest sr
            WHERE sr.organization.id = :orgId
            GROUP BY sr.category
            """)
    List<Object[]> countGroupedByCategory(@Param("orgId") UUID orgId);

    List<SupportRequest> findAllByOrganizationIdAndResolvedAtIsNotNull(UUID organizationId);
}