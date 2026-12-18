package com.sumpositive.accesscontrol.repository;

import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.common.enums.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import com.sumpositive.accesscontrol.entity.Role;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserOrgRoleRepository extends JpaRepository<UserOrgRole, UUID> {

    @Query("""
            SELECT uor FROM UserOrgRole uor
            JOIN FETCH uor.role r
            LEFT JOIN FETCH r.rolePermissions rp
            LEFT JOIN FETCH rp.permission
            WHERE uor.organization.id = :orgId
              AND uor.user.id = :userId
            """)
    Optional<UserOrgRole> findByOrganizationIdAndUserIdWithPermissions(
            @Param("orgId") UUID orgId,
            @Param("userId") UUID userId);

    Optional<UserOrgRole> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    @Query("""
            SELECT uor FROM UserOrgRole uor
            JOIN FETCH uor.role
            WHERE uor.organization.id = :orgId
              AND uor.user.id IN :userIds
            """)
    List<UserOrgRole> findAllByOrganizationIdAndUserIdIn(
            @Param("orgId") UUID orgId,
            @Param("userIds") Collection<UUID> userIds);

    @Query("""
            SELECT COUNT(uor) FROM UserOrgRole uor
            WHERE uor.organization.id = :orgId
              AND uor.role.roleCode = :roleCode
              AND uor.user.status = :status
            """)
    long countByOrganizationIdAndRoleCodeAndUserStatus(
            @Param("orgId") UUID orgId,
            @Param("roleCode") String roleCode,
            @Param("status") UserStatus status);

    @Modifying
    @Query("UPDATE UserOrgRole u SET u.role = :local WHERE u.organization.id = :orgId AND u.role = :original")
    int replaceSharedRole(@Param("orgId") UUID orgId, @Param("original") Role original, @Param("local") Role local);

    void deleteByOrganizationIdAndUserId(UUID organizationId, UUID userId);
}