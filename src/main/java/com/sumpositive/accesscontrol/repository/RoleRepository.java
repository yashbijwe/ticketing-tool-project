package com.sumpositive.accesscontrol.repository;

import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.common.enums.RoleScope;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoleRepository extends JpaRepository<Role, UUID> {

    @Query("""
            SELECT DISTINCT r FROM Role r
            LEFT JOIN FETCH r.rolePermissions rp
            LEFT JOIN FETCH rp.permission
            WHERE r.scope = :scope
              AND (r.organization.id = :orgId OR (r.organization IS NULL AND NOT EXISTS (
                  SELECT localRole.id FROM Role localRole
                  WHERE localRole.organization.id = :orgId AND localRole.scope = r.scope
                    AND localRole.roleCode = r.roleCode
              )))
            ORDER BY r.displayName ASC
            """)
    List<Role> findAllByScopeAndOrganizationWithPermissions(
            @Param("scope") RoleScope scope,
            @Param("orgId") UUID orgId);

    @Query("""
            SELECT r FROM Role r
            LEFT JOIN FETCH r.rolePermissions rp
            LEFT JOIN FETCH rp.permission
            WHERE r.scope = :scope
              AND r.roleCode = :roleCode
              AND (r.organization.id = :orgId OR (r.organization IS NULL AND NOT EXISTS (
                  SELECT localRole.id FROM Role localRole
                  WHERE localRole.organization.id = :orgId AND localRole.scope = r.scope
                    AND localRole.roleCode = r.roleCode
              )))
            """)
    Optional<Role> findByScopeAndRoleCodeAndOrganizationWithPermissions(
            @Param("scope") RoleScope scope,
            @Param("roleCode") String roleCode,
            @Param("orgId") UUID orgId);

    Optional<Role> findByOrganizationIdAndScopeAndRoleCode(UUID organizationId, RoleScope scope, String roleCode);

    Optional<Role> findByOrganizationIsNullAndScopeAndRoleCode(RoleScope scope, String roleCode);
}