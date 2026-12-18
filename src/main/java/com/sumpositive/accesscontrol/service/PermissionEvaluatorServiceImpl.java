package com.sumpositive.accesscontrol.service;

import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.accesscontrol.repository.RoleRepository;
import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.RoleScope;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PermissionEvaluatorServiceImpl implements PermissionEvaluatorService {

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final RoleRepository roleRepository;
    private final UserOrgRoleRepository userOrgRoleRepository;
    private final ProjectMemberRepository projectMemberRepository;

    @Override
    public Set<String> resolveEffectivePermissions(UUID userId, UUID organizationId, UUID projectId) {
        if (userId == null || organizationId == null) {
            return Collections.emptySet();
        }

        Optional<User> userOpt = userRepository.findByIdAndOrganizationId(userId, organizationId);
        if (userOpt.isEmpty() || userOpt.get().getStatus() != UserStatus.ACTIVE) {
            return Collections.emptySet();
        }

        Set<String> effectivePermissions = new LinkedHashSet<>();

        // 1. Organization-scope permissions
        userOrgRoleRepository.findByOrganizationIdAndUserIdWithPermissions(organizationId, userId)
                .map(UserOrgRole::getRole)
                .ifPresent(role -> effectivePermissions.addAll(extractPermissionCodes(role)));

        // 2. Project-scope permissions (scoped strictly to the target project's org)
        if (projectId != null) {
            Optional<Project> projectOpt = projectRepository.findByIdAndOrganizationId(projectId, organizationId);
            if (projectOpt.isPresent()) {
                projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                        .map(ProjectMember::getProjectRole)
                        .ifPresent(projectRoleCode -> effectivePermissions.addAll(
                                loadProjectRolePermissions(organizationId, projectRoleCode)));
            }
        }

        return Collections.unmodifiableSet(effectivePermissions);
    }

    @Override
    public boolean hasOrganizationPermission(UUID userId, UUID organizationId, String permissionCode) {
        if (userId == null || organizationId == null || !StringUtils.hasText(permissionCode)) {
            return false;
        }

        Optional<User> userOpt = userRepository.findByIdAndOrganizationId(userId, organizationId);
        if (userOpt.isEmpty() || userOpt.get().getStatus() != UserStatus.ACTIVE) {
            return false;
        }

        Optional<UserOrgRole> orgRoleOpt = userOrgRoleRepository
                .findByOrganizationIdAndUserIdWithPermissions(organizationId, userId);
        if (orgRoleOpt.isEmpty()) {
            return false;
        }

        Role role = orgRoleOpt.get().getRole();
        String normalizedCode = permissionCode.trim().toUpperCase(Locale.ROOT);

        // ORG_ADMIN holds full organization-scoped privileges
        if (OrgRoleType.ORG_ADMIN.name().equalsIgnoreCase(role.getRoleCode())
                && !normalizedCode.startsWith("PLATFORM_")) {
            return true;
        }

        return extractPermissionCodes(role).contains(normalizedCode);
    }

    @Override
    public boolean hasProjectPermission(UUID userId, UUID projectId, String permissionCode) {
        if (userId == null || projectId == null || !StringUtils.hasText(permissionCode)) {
            return false;
        }

        Optional<Project> projectOpt = projectRepository.findById(projectId);
        if (projectOpt.isEmpty()) {
            return false;
        }

        UUID organizationId = projectOpt.get().getOrganization().getId();
        String normalizedCode = permissionCode.trim().toUpperCase(Locale.ROOT);

        Optional<UserOrgRole> organizationRole = userOrgRoleRepository
                .findByOrganizationIdAndUserIdWithPermissions(organizationId, userId);
        if (organizationRole.isEmpty()) {
            return false;
        }

        // Organization administrators retain their existing organization-wide project access.
        if (OrgRoleType.ORG_ADMIN.name().equalsIgnoreCase(organizationRole.get().getRole().getRoleCode())) {
            return hasOrganizationPermission(userId, organizationId, normalizedCode);
        }

        if (projectMemberRepository.findByProjectIdAndUserId(projectId, userId).isEmpty()) {
            return false;
        }
        return resolveEffectivePermissions(userId, organizationId, projectId).contains(normalizedCode);
    }

    @Override
    public boolean hasAssignedProjectPermission(UUID userId, UUID projectId, String permissionCode) {
        if (userId == null || projectId == null || !StringUtils.hasText(permissionCode)) {
            return false;
        }

        Optional<Project> projectOpt = projectRepository.findById(projectId);
        if (projectOpt.isEmpty()) {
            return false;
        }
        UUID organizationId = projectOpt.get().getOrganization().getId();
        Optional<User> userOpt = userRepository.findByIdAndOrganizationId(userId, organizationId);
        if (userOpt.isEmpty() || userOpt.get().getStatus() != UserStatus.ACTIVE) {
            return false;
        }

        Optional<ProjectMember> membership = projectMemberRepository.findByProjectIdAndUserId(projectId, userId);
        if (membership.isEmpty()) {
            return false;
        }

        String normalizedCode = permissionCode.trim().toUpperCase(Locale.ROOT);
        if (hasOrganizationPermission(userId, organizationId, normalizedCode)) {
            return true;
        }
        return loadProjectRolePermissions(organizationId, membership.get().getProjectRole()).contains(normalizedCode);
    }

    private Set<String> loadProjectRolePermissions(UUID organizationId, String projectRoleCode) {
        if (!StringUtils.hasText(projectRoleCode)) {
            return Collections.emptySet();
        }
        String normalizedCode = projectRoleCode.trim().toUpperCase(Locale.ROOT);
        return roleRepository.findByScopeAndRoleCodeAndOrganizationWithPermissions(
                        RoleScope.PROJECT, normalizedCode, organizationId)
                .map(this::extractPermissionCodes)
                .orElseGet(Collections::emptySet);
    }

    private Set<String> extractPermissionCodes(Role role) {
        if (role == null || role.getRolePermissions() == null) {
            return Collections.emptySet();
        }
        return role.getRolePermissions().stream()
                .map(rp -> rp.getPermission().getCode().toUpperCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
} 