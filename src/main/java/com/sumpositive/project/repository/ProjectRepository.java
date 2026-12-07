package com.sumpositive.project.repository;

import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.project.entity.Project;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProjectRepository extends JpaRepository<Project, UUID>, JpaSpecificationExecutor<Project> {

    Optional<Project> findByIdAndOrganizationId(UUID id, UUID organizationId);

    Optional<Project> findByOrganizationIdAndProjectKeyIgnoreCase(UUID organizationId, String projectKey);

    boolean existsByIdAndOrganizationId(UUID id, UUID organizationId);

    boolean existsByOrganizationIdAndProjectKeyIgnoreCase(UUID organizationId, String projectKey);

    boolean existsByOrganizationIdAndNameIgnoreCase(UUID organizationId, String name);

    boolean existsByOrganizationIdAndNameIgnoreCaseAndIdNot(UUID organizationId, String name, UUID id);

    long countByOrganizationId(UUID organizationId);

    long countByOrganizationIdAndStatus(UUID organizationId, ProjectStatus status);

    List<Project> findAllByOrganizationIdAndStatusOrderByNameAsc(UUID organizationId, ProjectStatus status);

    @Query("""
            SELECT p FROM Project p
            LEFT JOIN FETCH p.department
            LEFT JOIN FETCH p.template
            LEFT JOIN FETCH p.leadUser
            LEFT JOIN FETCH p.members pm
            LEFT JOIN FETCH pm.user u
            LEFT JOIN FETCH u.department
            WHERE p.id = :id
              AND p.organization.id = :orgId
            """)
    Optional<Project> findByIdAndOrganizationIdWithDetails(@Param("id") UUID id, @Param("orgId") UUID orgId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Project p WHERE p.id = :id AND p.organization.id = :orgId")
    Optional<Project> findByIdAndOrganizationIdForUpdate(@Param("id") UUID id, @Param("orgId") UUID orgId);
}