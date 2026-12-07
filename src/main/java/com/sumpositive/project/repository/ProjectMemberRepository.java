package com.sumpositive.project.repository;

import com.sumpositive.common.enums.ProjectRoleType;
import com.sumpositive.project.entity.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, UUID> {

    @Query("""
            SELECT pm FROM ProjectMember pm
            JOIN FETCH pm.user u
            LEFT JOIN FETCH u.department
            WHERE pm.project.id = :projectId
            ORDER BY u.fullName ASC
            """)
    List<ProjectMember> findAllByProjectIdWithUserDetails(@Param("projectId") UUID projectId);

    Optional<ProjectMember> findByProjectIdAndUserId(UUID projectId, UUID userId);

    boolean existsByProjectIdAndUserId(UUID projectId, UUID userId);

    long countByProjectId(UUID projectId);

    long countByProjectIdAndProjectRole(UUID projectId, ProjectRoleType projectRole);

    List<ProjectMember> findAllByUserIdAndProjectOrganizationId(UUID userId, UUID organizationId);

    List<ProjectMember> findAllByUserIdAndProjectIdIn(UUID userId, Collection<UUID> projectIds);

    @Query("""
            SELECT pm.project.id, COUNT(pm)
            FROM ProjectMember pm
            WHERE pm.project.id IN :projectIds
            GROUP BY pm.project.id
            """)
    List<Object[]> countMembersByProjectIds(@Param("projectIds") Collection<UUID> projectIds);
    
    @Query("""
            SELECT pm FROM ProjectMember pm
            JOIN FETCH pm.project p
            JOIN FETCH p.organization
            WHERE pm.user.id = :userId
            """)
    List<ProjectMember> findAllByUserIdWithProject(@Param("userId") UUID userId);
    
    @Query("""
            SELECT pm FROM ProjectMember pm
            JOIN FETCH pm.user u
            WHERE pm.project.id = :projectId
            ORDER BY u.fullName ASC
            """)
    List<ProjectMember> findAllByProjectIdWithUser(@Param("projectId") UUID projectId);

    void deleteByProjectIdAndUserId(UUID projectId, UUID userId);
}