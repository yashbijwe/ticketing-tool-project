package com.sumpositive.audit.repository;

import com.sumpositive.audit.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID>, JpaSpecificationExecutor<AuditLog> {

    @Query("""
            SELECT a FROM AuditLog a
            LEFT JOIN FETCH a.actor
            WHERE a.id = :id
              AND a.organization.id = :orgId
            """)
    Optional<AuditLog> findByIdAndOrganizationIdWithActor(
            @Param("id") UUID id,
            @Param("orgId") UUID orgId);

    @Query("""
            SELECT a FROM AuditLog a
            LEFT JOIN FETCH a.actor
            WHERE a.organization.id = :orgId
              AND UPPER(a.entityType) = UPPER(:entityType)
              AND a.entityId = :entityId
            ORDER BY a.createdAt DESC
            """)
    List<AuditLog> findEntityHistoryWithActor(
            @Param("orgId") UUID orgId,
            @Param("entityType") String entityType,
            @Param("entityId") UUID entityId);
}